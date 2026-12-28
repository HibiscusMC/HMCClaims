package com.hibiscusmc.hmcclaims.storage.impl;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.hibiscusmc.hmcclaims.config.Settings;
import com.hibiscusmc.hmcclaims.storage.Storage;
import com.hibiscusmc.hmcclaims.storage.repository.ClaimRepository;
import com.hibiscusmc.hmcclaims.storage.repository.NeighbourRepository;
import com.hibiscusmc.hmcclaims.storage.repository.UserRepository;
import com.hibiscusmc.hmcclaims.storage.repository.sql.SQLClaimRepository;
import com.hibiscusmc.hmcclaims.storage.repository.sql.SQLNeighbourRepository;
import com.hibiscusmc.hmcclaims.storage.repository.sql.SQLUserRepository;
import com.hibiscusmc.hmcclaims.util.Logger;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * An abstract SQL-based storage implementation using the HikariCP connection pool.
 */
public abstract class HikariStorage implements Storage {

    private static final long CLOSE_TIMEOUT_SECONDS = 30;

    /**
     * Dedicated thread pool for executing database operations off the main server thread.
     * Created on {@link #initialize(Settings.Storage)} and drained on {@link #close()}.
     */
    private ExecutorService executor;

    private HikariDataSource dataSource;

    @Setter
    private UserRepository users;
    @Setter
    private ClaimRepository claims;
    @Setter
    private NeighbourRepository neighbours;

    /**
     * Returns the driver-specific DataSource class name.
     *
     * @return The fully qualified class name (e.g., "org.mariadb.jdbc.MariaDbDataSource").
     */
    protected abstract String dataSourceClassName();

    /**
     * Performs implementation-specific table setup and migrations.
     * <p>
     * This is called at the end of {@link #initialize(Settings.Storage)} after
     * the data source has been established.
     *
     * @param storage The storage configuration.
     */
    protected abstract void setup(@NotNull Settings.Storage storage);

    /**
     * Configures the JDBC connection URL and credentials on the pool.
     * <p>
     * Defaults to a MariaDB-style {@code jdbc:mariadb://host:port/database} connection
     * string built from {@link Settings.Storage#remote()}. Subclasses backed by a
     * different driver (e.g. an embedded database) should override this to supply
     * their own connection details instead.
     *
     * @param config  The Hikari config being built.
     * @param storage The storage configuration.
     */
    protected void configureConnection(@NotNull HikariConfig config, @NotNull Settings.Storage storage) {
        Settings.Storage.Remote remote = storage.remote();

        config.addDataSourceProperty("url", remote.uri().isEmpty() ? String.format(
                "jdbc:mariadb://%s:%d/%s",
                remote.address(),
                remote.port(),
                storage.database()
        ) : remote.uri());
        config.addDataSourceProperty("user", remote.username());
        config.addDataSourceProperty("password", remote.password());
    }

    /**
     * Allows subclasses to inject additional driver-specific properties into the pool.
     *
     * @param properties The property set to modify.
     */
    protected void setProperties(@NotNull Properties properties) {
    }

    /**
     * Borrows a connection from the Hikari connection pool.
     *
     * @return A valid {@link Connection}.
     * @throws SQLException if the pool is uninitialized or no connections are available.
     */
    public Connection getConnection() throws SQLException {
        if (dataSource == null) {
            throw new SQLException("DataSource not initialized.");
        }

        Connection connection = dataSource.getConnection();
        if (connection == null) {
            throw new SQLException("Connection not initialized.");
        }

        return connection;
    }

    @Override
    public void initialize(@NotNull Settings.Storage storage) {
        HikariConfig config = new HikariConfig();
        config.setPoolName("hmcclaims-storage");

        config.setDataSourceClassName(dataSourceClassName());

        this.configureConnection(config, storage);

        config.setConnectionTimeout(TimeUnit.SECONDS.toMillis(5));
        config.setMaxLifetime(TimeUnit.MINUTES.toMillis(30));
        config.setMaximumPoolSize(10);
        config.setKeepaliveTime(0);
        config.setMinimumIdle(10);

        this.setProperties(config.getDataSourceProperties());

        this.dataSource = new HikariDataSource(config);

        this.setup(storage);

        this.executor = Executors.newFixedThreadPool(10, new ThreadFactoryBuilder()
                .setNameFormat("hmcclaims-hikari-%d")
                .setDaemon(true)
                .build());

        this.users = new SQLUserRepository(storage, this, executor);
        this.claims = new SQLClaimRepository(storage, this, executor);
        this.neighbours = new SQLNeighbourRepository(storage, this, executor);
    }

    @Override
    public void close() {
        if (executor != null) {
            executor.shutdown();

            try {
                if (!executor.awaitTermination(CLOSE_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                    Logger.warning("Pending database writes didn't finish within {}s; closing the connection pool anyway.", CLOSE_TIMEOUT_SECONDS);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        if (dataSource == null) {
            return;
        }

        dataSource.close();
    }

    @NotNull
    @Override
    public UserRepository users() {
        return users;
    }

    @NotNull
    @Override
    public ClaimRepository claims() {
        return claims;
    }

    @NotNull
    @Override
    public NeighbourRepository neighbours() {
        return neighbours;
    }

    /**
     * Retrieves a SQL schema file from the plugin resources.
     *
     * @param database The name of the database file (without .sql extension).
     * @return The input stream for the resource, or {@code null} if not found.
     */
    protected InputStream getSchemaResource(String database) {
        return getClass().getClassLoader().getResourceAsStream("schemas/" + database + ".sql");
    }

    /**
     * Loads a schema resource, splits it into individual statements, substitutes the
     * table prefix, and executes each statement in turn.
     * <p>
     * Shared by implementations so the "split on ; and run" boilerplate isn't
     * duplicated in every {@link #setup(Settings.Storage)} override.
     *
     * @param storage    The storage configuration (used for the table prefix).
     * @param schemaName The schema resource name (without .sql extension).
     */
    protected void executeSchemaScript(@NotNull Settings.Storage storage, @NotNull String schemaName) {
        String schema;

        try (InputStream rawSchema = getSchemaResource(schemaName)) {
            if (rawSchema == null) {
                throw new IllegalStateException("Schema not found for database " + schemaName);
            }

            schema = new String(rawSchema.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }

        try (Connection connection = getConnection()) {
            for (String rawStatement : schema.split(";")) {
                String statement = rawStatement.trim()
                        .replaceAll("\\s+", " ")
                        .replace("{prefix}", storage.prefix());

                if (statement.isEmpty()) {
                    continue;
                }

                try (PreparedStatement preparedStatement = connection.prepareStatement(statement)) {
                    preparedStatement.executeUpdate();
                }
            }
        } catch (SQLException exception) {
            throw new RuntimeException(exception);
        }
    }
}