package com.hibiscusmc.hmcclaims.claim;

import com.hibiscusmc.hmcclaims.util.ChunkUtil;
import com.hibiscusmc.hmcclaims.util.Logger;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import org.jetbrains.annotations.NotNull;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Moves claims between the unloaded index and the claim caches. Main thread only: the caches and
 * the unloaded index aren't touched anywhere else.
 */
@Singleton
public class ClaimLoader {

    private static final int MIN_ID_PREFIX_LENGTH = 8;

    @Inject
    private ClaimManager claimManager;

    @Inject
    private UnloadedClaims unloadedClaims;

    /**
     * Inflates the claims and their sub claims into the caches. A claim that fails to load stays indexed.
     */
    public void loadRawClaims(@NotNull Collection<RawClaim> raws) {
        for (RawClaim raw : List.copyOf(raws)) {
            if (claimManager.getClaim(raw.claimId()).isPresent()) {
                unindexClaim(raw);
                continue;
            }

            try {
                Claim claim = raw.inflate(null);

                claimManager.addClaimToCache(claim);

                for (Claim subClaim : claim.subClaims()) {
                    claimManager.addClaimToCache(subClaim);
                }
            } catch (RuntimeException ex) {
                Logger.error("Couldn't load claim " + raw.claimId(), ex);
                continue;
            }

            unindexClaim(raw);
        }
    }

    /**
     * Loads every unloaded claim of the owner and returns a copy of all their claims.
     */
    public @NotNull Set<Claim> loadPlayerClaims(@NotNull UUID owner) {
        Set<RawClaim> raws = unloadedClaims.players().get(owner);

        if (raws != null) {
            loadRawClaims(raws);
        }

        return Set.copyOf(claimManager.getPlayerClaims(owner));
    }

    /**
     * Finds a claim by its full id or an id prefix of at least 8 characters, loading it if needed.
     * Empty when no claim or more than one claim matches.
     */
    public @NotNull Optional<Claim> findClaim(@NotNull String idOrPrefix) {
        String prefix = idOrPrefix.toLowerCase(Locale.ROOT);

        if (prefix.length() < MIN_ID_PREFIX_LENGTH) {
            return Optional.empty();
        }

        Map<UUID, RawClaim> matches = new LinkedHashMap<>();

        for (UUID claimId : claimManager.claims().keySet()) {
            if (claimId.toString().startsWith(prefix)) {
                matches.put(claimId, null);
            }
        }

        for (Set<RawClaim> raws : unloadedClaims.players().values()) {
            for (RawClaim raw : raws) {
                if (raw.claimId().toString().startsWith(prefix)) {
                    matches.putIfAbsent(raw.claimId(), raw);
                }

                for (RawClaim subClaim : raw.subClaims()) {
                    if (subClaim.claimId().toString().startsWith(prefix)) {
                        matches.putIfAbsent(subClaim.claimId(), raw);
                    }
                }
            }
        }

        if (matches.size() != 1) {
            return Optional.empty();
        }

        Map.Entry<UUID, RawClaim> match = matches.entrySet().iterator().next();

        if (match.getValue() != null) {
            loadRawClaims(List.of(match.getValue()));
        }

        return claimManager.getClaim(match.getKey());
    }

    /**
     * Adds an unloaded main claim to the unloaded index.
     */
    public void indexUnloadedClaim(@NotNull RawClaim raw) {
        unloadedClaims.players().computeIfAbsent(raw.owner(), k -> ConcurrentHashMap.newKeySet())
                .add(raw);

        Long2ObjectMap<Set<RawClaim>> chunks = unloadedClaims.chunks().computeIfAbsent(raw.worldName(), k ->
                Long2ObjectMaps.synchronize(new Long2ObjectOpenHashMap<>())
        );

        for (int x = raw.minX() >> 4; x <= raw.maxX() >> 4; x++) {
            for (int z = raw.minZ() >> 4; z <= raw.maxZ() >> 4; z++) {
                chunks.computeIfAbsent(ChunkUtil.getChunkKey(x, z), k -> ConcurrentHashMap.newKeySet())
                        .add(raw);
            }
        }
    }

    private void unindexClaim(RawClaim raw) {
        UUID id = raw.claimId();

        Set<RawClaim> playerClaims = unloadedClaims.players().get(raw.owner());
        if (playerClaims != null) {
            playerClaims.removeIf(r -> r.claimId().equals(id));

            if (playerClaims.isEmpty()) {
                unloadedClaims.players().remove(raw.owner());
            }
        }

        Long2ObjectMap<Set<RawClaim>> chunks = unloadedClaims.chunks().get(raw.worldName());
        if (chunks == null) {
            return;
        }

        for (int x = raw.minX() >> 4; x <= raw.maxX() >> 4; x++) {
            for (int z = raw.minZ() >> 4; z <= raw.maxZ() >> 4; z++) {
                long key = ChunkUtil.getChunkKey(x, z);
                Set<RawClaim> chunkClaims = chunks.get(key);

                if (chunkClaims == null) {
                    continue;
                }

                chunkClaims.removeIf(r -> r.claimId().equals(id));

                if (chunkClaims.isEmpty()) {
                    chunks.remove(key);
                }
            }
        }
    }
}