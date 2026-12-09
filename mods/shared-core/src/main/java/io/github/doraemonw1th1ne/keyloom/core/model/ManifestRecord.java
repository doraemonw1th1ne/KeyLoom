package io.github.doraemonw1th1ne.keyloom.core.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Session manifest record emitted upon world join matching schema/manifest.schema.json.
 */
public record ManifestRecord(
    int schema,
    String samplerVersion,
    String sessionId,
    String playerId,
    String startedAt,
    String mcVersion,
    String loader,
    String loaderVersion,
    String packHint,
    int modCount,
    Map<String, String> mods,
    List<KeyMappingSnapshot> keyMappings
) {
    public ManifestRecord {
        if (schema < 1) {
            throw new IllegalArgumentException("schema version must be >= 1");
        }
        requireNonEmpty(samplerVersion, "samplerVersion");
        requireNonEmpty(sessionId, "sessionId");
        requireNonEmpty(playerId, "playerId");
        requireNonEmpty(startedAt, "startedAt");
        requireNonEmpty(mcVersion, "mcVersion");
        requireNonEmpty(loader, "loader");
        requireNonEmpty(loaderVersion, "loaderVersion");
        if (modCount < 0) {
            throw new IllegalArgumentException("modCount must be >= 0");
        }
        Objects.requireNonNull(mods, "mods must not be null");
        Objects.requireNonNull(keyMappings, "keyMappings must not be null");
        mods = Collections.unmodifiableMap(new LinkedHashMap<>(mods));
        keyMappings = List.copyOf(keyMappings);
    }

    private static void requireNonEmpty(String value, String field) {
        if (value == null || value.isEmpty()) {
            throw new IllegalArgumentException(field + " must be non-empty");
        }
    }
}
