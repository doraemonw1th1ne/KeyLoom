package io.github.doraemonw1th1ne.keyloom.core.sampler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Set;
import org.junit.jupiter.api.Test;

final class OwnerModResolverTest {
    @Test
    void resolvesEnUsNamespaceVanillaKeysLexicalTokensAndNullFallback() {
        Set<String> installed = Set.of("minecraft", "alexscaves", "xaerominimap", "tacz", "create");

        assertEquals(
            "alexscaves",
            OwnerModResolver.resolve("key.special_ability", "key.categories.alexscaves", "alexscaves", installed)
        );
        assertEquals(
            "minecraft",
            OwnerModResolver.resolve("key.inventory", "key.categories.inventory", null, installed)
        );
        assertEquals(
            "tacz",
            OwnerModResolver.resolve("key.tacz.reload.desc", "key.categories.tacz", null, installed)
        );
        assertNull(
            OwnerModResolver.resolve("gui.xaero_enlarge_map", "key.categories.xaero_minimap", null, installed)
        );
    }
}
