package io.github.doraemonw1th1ne.keyloom.core.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Periodic local time-slice record matching schema/slice.schema.json.
 */
public record SliceRecord(
    int idx,
    double activeSec,
    double wallSec,
    String endedAt,
    Map<String, KeySliceMetrics> keys
) {
    public SliceRecord {
        if (idx < 0) {
            throw new IllegalArgumentException("idx must be >= 0");
        }
        if (!Double.isFinite(activeSec) || activeSec < 0.0) {
            throw new IllegalArgumentException("activeSec must be finite and >= 0");
        }
        if (!Double.isFinite(wallSec) || wallSec < 0.0) {
            throw new IllegalArgumentException("wallSec must be finite and >= 0");
        }
        if (endedAt == null || endedAt.isEmpty()) {
            throw new IllegalArgumentException("endedAt must be non-empty");
        }
        Objects.requireNonNull(keys, "keys must not be null");
        keys = Collections.unmodifiableMap(new LinkedHashMap<>(keys));
    }
}
