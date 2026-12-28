package com.hibiscusmc.hmcclaims.storage.repository.sql;

import com.hibiscusmc.hmcclaims.claim.AllowedNeighbour;
import com.hibiscusmc.hmcclaims.config.Settings;
import com.hibiscusmc.hmcclaims.storage.impl.HikariStorage;
import com.hibiscusmc.hmcclaims.storage.repository.NeighbourRepository;
import com.hibiscusmc.hmcclaims.util.ByteUtil;
import com.hibiscusmc.hmcclaims.util.Logger;
import org.jetbrains.annotations.NotNull;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

/**
 * A SQL-based implementation of the {@link NeighbourRepository} using JDBC.
 */
public class SQLNeighbourRepository implements NeighbourRepository {

    private final HikariStorage storage;
    private final ExecutorService executor;

    private final String getAllowedNeighboursQuery;
    private final String saveAllowedNeighbourQuery;
    private final String deleteAllowedNeighbourQuery;

    public SQLNeighbourRepository(Settings.Storage settings, HikariStorage storage, ExecutorService executor) {
        this.storage = storage;
        this.executor = executor;

        String prefix = settings.prefix();

        this.getAllowedNeighboursQuery = "SELECT * FROM " + prefix + "allowed_neighbours;";
        this.saveAllowedNeighbourQuery = "INSERT INTO " + prefix + "allowed_neighbours (owner, player, player_name) " +
                "VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE " +
                "player_name = VALUES(player_name);";
        this.deleteAllowedNeighbourQuery = "DELETE FROM " + prefix + "allowed_neighbours WHERE owner = ? AND player = ?;";
    }

    @Override
    public @NotNull CompletableFuture<@NotNull List<AllowedNeighbour>> getAllowedNeighbours() {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection con = storage.getConnection();
                 PreparedStatement ps = con.prepareStatement(this.getAllowedNeighboursQuery);
                 ResultSet rs = ps.executeQuery()) {
                List<AllowedNeighbour> neighbours = new ArrayList<>();

                while (rs.next()) {
                    neighbours.add(new AllowedNeighbour(
                            ByteUtil.bytesToUUID(rs.getBytes("owner")),
                            ByteUtil.bytesToUUID(rs.getBytes("player")),
                            rs.getString("player_name")
                    ));
                }

                return neighbours;
            } catch (SQLException e) {
                throw new RuntimeException("Failed to load allowed neighbours", e);
            }
        }, executor);
    }

    @Override
    public @NotNull CompletableFuture<Void> saveAllowedNeighbour(@NotNull AllowedNeighbour neighbour) {
        return logFailedWrite(CompletableFuture.runAsync(() -> {
            try (Connection con = storage.getConnection();
                 PreparedStatement ps = con.prepareStatement(this.saveAllowedNeighbourQuery)) {
                ps.setBytes(1, ByteUtil.UUIDtoBytes(neighbour.owner()));
                ps.setBytes(2, ByteUtil.UUIDtoBytes(neighbour.playerId()));
                ps.setString(3, neighbour.playerName());

                ps.executeUpdate();
            } catch (SQLException e) {
                throw new RuntimeException("Failed to save allowed neighbour " + neighbour.playerId() + " of " + neighbour.owner(), e);
            }
        }, executor));
    }

    @Override
    public @NotNull CompletableFuture<Void> deleteAllowedNeighbour(@NotNull UUID owner, @NotNull UUID playerId) {
        return logFailedWrite(CompletableFuture.runAsync(() -> {
            try (Connection con = storage.getConnection();
                 PreparedStatement ps = con.prepareStatement(this.deleteAllowedNeighbourQuery)) {
                ps.setBytes(1, ByteUtil.UUIDtoBytes(owner));
                ps.setBytes(2, ByteUtil.UUIDtoBytes(playerId));

                ps.executeUpdate();
            } catch (SQLException e) {
                throw new RuntimeException("Failed to delete allowed neighbour " + playerId + " of " + owner, e);
            }
        }, executor));
    }

    private static CompletableFuture<Void> logFailedWrite(CompletableFuture<Void> future) {
        return future.whenComplete((ignored, ex) -> {
            if (ex != null) {
                Logger.error("A database write failed.", ex);
            }
        });
    }
}