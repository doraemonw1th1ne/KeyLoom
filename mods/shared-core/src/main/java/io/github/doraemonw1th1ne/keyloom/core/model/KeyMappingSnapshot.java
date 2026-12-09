package io.github.doraemonw1th1ne.keyloom.core.model;

import java.util.Objects;

/**
 * Snapshot of a single registered KeyMapping matching schema/manifest.schema.json items.
 */
public record KeyMappingSnapshot(
    String id,
    String category,
    String enCategory,
    String enName,
    String ownerModId,
    String defaultKey,
    KeyModifierType defaultModifier,
    String boundKey,
    KeyModifierType boundModifier,
    int conflictCount,
    ConflictContextType context,
    String rawContext
) {
    public KeyMappingSnapshot {
        if (id == null || id.isEmpty()) {
            throw new IllegalArgumentException("KeyMapping id must be non-empty");
        }
        Objects.requireNonNull(category, "category must not be null");
        Objects.requireNonNull(defaultKey, "defaultKey must not be null");
        Objects.requireNonNull(defaultModifier, "defaultModifier must not be null");
        Objects.requireNonNull(boundKey, "boundKey must not be null");
        Objects.requireNonNull(boundModifier, "boundModifier must not be null");
        if (conflictCount < 0) {
            throw new IllegalArgumentException("conflictCount must be >= 0");
        }
        Objects.requireNonNull(context, "context must not be null");
        if (rawContext != null && rawContext.isEmpty()) {
            throw new IllegalArgumentException("rawContext must be null or non-empty");
        }
    }
}
