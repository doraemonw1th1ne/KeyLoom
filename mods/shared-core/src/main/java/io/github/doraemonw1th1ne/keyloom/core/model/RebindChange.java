package io.github.doraemonw1th1ne.keyloom.core.model;

import java.util.Objects;

/**
 * Single binding diff item matching schema/rebind.schema.json changes[] entries.
 */
public record RebindChange(
    String id,
    String boundKey,
    KeyModifierType boundModifier,
    int conflictCount
) {
    public RebindChange {
        if (id == null || id.isEmpty()) {
            throw new IllegalArgumentException("id must be non-empty");
        }
        Objects.requireNonNull(boundKey, "boundKey must not be null");
        Objects.requireNonNull(boundModifier, "boundModifier must not be null");
        if (conflictCount < 0) {
            throw new IllegalArgumentException("conflictCount must be >= 0");
        }
    }
}
