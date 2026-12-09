package io.github.doraemonw1th1ne.keyloom.core.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Per-key activity metrics aggregated over one time slice, matching schema/slice.schema.json.
 */
public record KeySliceMetrics(
    int taps,
    int holds,
    int holdTicks,
    int maxBurst10s,
    int inGame,
    int gui,
    Map<String, Integer> handMods
) {
    public KeySliceMetrics {
        requireNonNegative(taps, "taps");
        requireNonNegative(holds, "holds");
        requireNonNegative(holdTicks, "holdTicks");
        requireNonNegative(maxBurst10s, "maxBurst10s");
        requireNonNegative(inGame, "inGame");
        requireNonNegative(gui, "gui");
        Objects.requireNonNull(handMods, "handMods must not be null");
        LinkedHashMap<String, Integer> copy = new LinkedHashMap<>(handMods.size());
        for (Map.Entry<String, Integer> entry : handMods.entrySet()) {
            Integer count = entry.getValue();
            if (entry.getKey() == null || count == null || count < 0) {
                throw new IllegalArgumentException("handMods entries must have non-null keys and counts >= 0");
            }
            copy.put(entry.getKey(), count);
        }
        handMods = Collections.unmodifiableMap(copy);
    }

    public boolean isNonZero() {
        return taps > 0 || holds > 0 || holdTicks > 0 || maxBurst10s > 0 || inGame > 0 || gui > 0;
    }

    private static void requireNonNegative(int value, String field) {
        if (value < 0) {
            throw new IllegalArgumentException(field + " must be >= 0");
        }
    }
}
