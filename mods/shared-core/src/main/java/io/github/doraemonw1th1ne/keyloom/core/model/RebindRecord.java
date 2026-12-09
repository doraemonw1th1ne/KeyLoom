package io.github.doraemonw1th1ne.keyloom.core.model;

import java.util.List;
import java.util.Objects;

/**
 * Mid-session rebind delta record matching schema/rebind.schema.json.
 */
public record RebindRecord(
    int afterSliceIdx,
    String recordedAt,
    List<RebindChange> changes
) {
    public RebindRecord {
        if (afterSliceIdx < -1) {
            throw new IllegalArgumentException("afterSliceIdx must be >= -1");
        }
        if (recordedAt == null || recordedAt.isEmpty()) {
            throw new IllegalArgumentException("recordedAt must be non-empty");
        }
        Objects.requireNonNull(changes, "changes must not be null");
        if (changes.isEmpty()) {
            throw new IllegalArgumentException("changes must contain at least 1 item");
        }
        changes = List.copyOf(changes);
    }
}
