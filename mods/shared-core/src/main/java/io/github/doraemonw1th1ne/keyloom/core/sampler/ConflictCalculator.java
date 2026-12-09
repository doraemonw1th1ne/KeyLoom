package io.github.doraemonw1th1ne.keyloom.core.sampler;

import io.github.doraemonw1th1ne.keyloom.core.model.KeyModifierType;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Computes physical (boundKey, boundModifier) conflict counts matching KeyLoom empirical rules:
 * unbound keys and bare MC 1.21.9+/26.x F3 debug chords (key.debug.*) never count as conflicts.
 */
public final class ConflictCalculator {
    public static final String UNKNOWN_KEY = "key.keyboard.unknown";
    private static final String DEBUG_KEY_PREFIX = "key.debug.";

    private ConflictCalculator() {}

    public record BindingDescriptor(String id, String boundKey, KeyModifierType boundModifier) {}

    private record BindingTuple(String boundKey, KeyModifierType boundModifier) {}

    public static boolean isUnbound(String boundKey) {
        return boundKey == null || boundKey.isEmpty() || UNKNOWN_KEY.equals(boundKey);
    }

    public static boolean isExcludedDebugChord(String id, KeyModifierType boundModifier) {
        return id != null && id.startsWith(DEBUG_KEY_PREFIX) && boundModifier == KeyModifierType.NONE;
    }

    /**
     * Returns an array of conflict counts aligned by index with the input binding descriptors.
     */
    public static int[] computeConflictCounts(List<BindingDescriptor> entries) {
        int size = entries.size();
        int[] result = new int[size];
        Map<BindingTuple, Integer> counts = new HashMap<>(size * 2);

        for (BindingDescriptor entry : entries) {
            if (isUnbound(entry.boundKey()) || isExcludedDebugChord(entry.id(), entry.boundModifier())) {
                continue;
            }
            BindingTuple tuple = new BindingTuple(entry.boundKey(), entry.boundModifier());
            counts.merge(tuple, 1, Integer::sum);
        }

        for (int i = 0; i < size; i++) {
            BindingDescriptor entry = entries.get(i);
            if (isUnbound(entry.boundKey()) || isExcludedDebugChord(entry.id(), entry.boundModifier())) {
                result[i] = 0;
            } else {
                BindingTuple tuple = new BindingTuple(entry.boundKey(), entry.boundModifier());
                result[i] = Math.max(0, counts.getOrDefault(tuple, 0) - 1);
            }
        }
        return result;
    }
}
