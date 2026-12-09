package io.github.doraemonw1th1ne.keyloom.core.sampler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.doraemonw1th1ne.keyloom.core.model.ConflictContextType;
import io.github.doraemonw1th1ne.keyloom.core.model.KeyMappingSnapshot;
import io.github.doraemonw1th1ne.keyloom.core.model.KeyModifierType;
import io.github.doraemonw1th1ne.keyloom.core.model.RebindRecord;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

final class RebindDifferTest {
    @Test
    void emitsDeltaOnlyWhenBindingOrConflictCountChanges() {
        KeyMappingSnapshot a1 = snap("key.tacz.reload", "key.keyboard.r", KeyModifierType.NONE, 1);
        KeyMappingSnapshot b1 = snap("iris.keybind.reload", "key.keyboard.r", KeyModifierType.NONE, 1);

        RebindDiffer differ = new RebindDiffer();
        differ.initialize(List.of(a1, b1));

        assertTrue(differ.diffAndUpdate(List.of(a1, b1), 0, "2026-12-09T10:00:00Z").isEmpty());

        KeyMappingSnapshot a2 = snap("key.tacz.reload", "key.keyboard.g", KeyModifierType.NONE, 0);
        KeyMappingSnapshot b2 = snap("iris.keybind.reload", "key.keyboard.r", KeyModifierType.NONE, 0);

        Optional<RebindRecord> rebind = differ.diffAndUpdate(List.of(a2, b2), 0, "2026-12-09T10:01:00Z");
        assertTrue(rebind.isPresent());
        assertEquals(2, rebind.get().changes().size());
        assertEquals("key.keyboard.g", rebind.get().changes().get(0).boundKey());
        assertEquals(0, rebind.get().changes().get(0).conflictCount());
        assertEquals(0, rebind.get().changes().get(1).conflictCount());
    }

    private static KeyMappingSnapshot snap(String id, String key, KeyModifierType mod, int conflicts) {
        return new KeyMappingSnapshot(
            id,
            "key.categories.misc",
            "Miscellaneous",
            id,
            null,
            key,
            KeyModifierType.NONE,
            key,
            mod,
            conflicts,
            ConflictContextType.UNIVERSAL,
            null
        );
    }
}
