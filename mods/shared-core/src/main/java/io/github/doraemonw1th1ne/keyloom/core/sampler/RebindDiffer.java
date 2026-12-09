package io.github.doraemonw1th1ne.keyloom.core.sampler;

import io.github.doraemonw1th1ne.keyloom.core.model.KeyMappingSnapshot;
import io.github.doraemonw1th1ne.keyloom.core.model.KeyModifierType;
import io.github.doraemonw1th1ne.keyloom.core.model.RebindChange;
import io.github.doraemonw1th1ne.keyloom.core.model.RebindRecord;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Tracks KeyMapping binding snapshots and emits incremental RebindRecord diffs on commit hooks.
 */
public final class RebindDiffer {
    private record BindingState(String boundKey, KeyModifierType boundModifier, int conflictCount) {}

    private final Map<String, BindingState> baseline = new LinkedHashMap<>();

    public synchronized void initialize(List<KeyMappingSnapshot> initialMappings) {
        baseline.clear();
        for (KeyMappingSnapshot snap : initialMappings) {
            baseline.put(snap.id(), new BindingState(snap.boundKey(), snap.boundModifier(), snap.conflictCount()));
        }
    }

    /**
     * Compares current mappings against baseline, updating baseline and returning a RebindRecord
     * only when at least one binding key, modifier, or conflictCount changed.
     */
    public synchronized Optional<RebindRecord> diffAndUpdate(
        List<KeyMappingSnapshot> currentMappings,
        int afterSliceIdx,
        String recordedAt
    ) {
        List<RebindChange> changes = new ArrayList<>();
        for (KeyMappingSnapshot snap : currentMappings) {
            BindingState next = new BindingState(snap.boundKey(), snap.boundModifier(), snap.conflictCount());
            BindingState prev = baseline.get(snap.id());
            if (!next.equals(prev)) {
                changes.add(new RebindChange(snap.id(), snap.boundKey(), snap.boundModifier(), snap.conflictCount()));
                baseline.put(snap.id(), next);
            }
        }
        if (changes.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new RebindRecord(afterSliceIdx, recordedAt, changes));
    }
}
