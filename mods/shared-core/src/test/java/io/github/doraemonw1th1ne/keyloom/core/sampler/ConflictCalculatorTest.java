package io.github.doraemonw1th1ne.keyloom.core.sampler;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import io.github.doraemonw1th1ne.keyloom.core.model.KeyModifierType;
import io.github.doraemonw1th1ne.keyloom.core.sampler.ConflictCalculator.BindingDescriptor;
import java.util.List;
import org.junit.jupiter.api.Test;

final class ConflictCalculatorTest {
    @Test
    void distinguishesModifiersExcludesUnboundAndExcludesBareF3DebugKeys() {
        List<BindingDescriptor> entries = List.of(
            new BindingDescriptor("key.tacz.reload.desc", "key.keyboard.r", KeyModifierType.NONE),
            new BindingDescriptor("key.jei.showRecipe", "key.keyboard.r", KeyModifierType.NONE),
            new BindingDescriptor("key.jei.bookmark", "key.keyboard.r", KeyModifierType.CONTROL),
            new BindingDescriptor("key.debug.clear_chat", "key.keyboard.d", KeyModifierType.NONE),
            new BindingDescriptor("key.right", "key.keyboard.d", KeyModifierType.NONE),
            new BindingDescriptor("key.entityculling.toggle", "key.keyboard.unknown", KeyModifierType.NONE),
            new BindingDescriptor("iris.keybind.wireframe", "key.keyboard.unknown", KeyModifierType.NONE)
        );

        int[] conflicts = ConflictCalculator.computeConflictCounts(entries);
        assertArrayEquals(new int[] {1, 1, 0, 0, 0, 0, 0}, conflicts);
    }
}
