package io.github.doraemonw1th1ne.keyloom.core.sampler;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Resolves nullable KeyMapping ownerModId using loaded en_us namespaces, vanilla signatures,
 * and fallback lexical token matching against installed loader mod IDs.
 */
public final class OwnerModResolver {
    private static final Pattern TOKEN_SPLIT = Pattern.compile("[.:_/\\-\\s]+");

    private static final Set<String> VANILLA_CATEGORIES = Set.of(
        "key.categories.movement",
        "key.categories.misc",
        "key.categories.multiplayer",
        "key.categories.gameplay",
        "key.categories.ui",
        "key.categories.inventory",
        "key.categories.creative"
    );

    private static final Set<String> VANILLA_KEY_IDS = Set.of(
        "key.attack",
        "key.use",
        "key.forward",
        "key.back",
        "key.left",
        "key.right",
        "key.jump",
        "key.sneak",
        "key.sprint",
        "key.drop",
        "key.inventory",
        "key.chat",
        "key.playerlist",
        "key.pickItem",
        "key.command",
        "key.socialInteractions",
        "key.screenshot",
        "key.togglePerspective",
        "key.smoothCamera",
        "key.fullscreen",
        "key.spectatorOutlines",
        "key.swapOffhand",
        "key.saveToolbarActivator",
        "key.loadToolbarActivator",
        "key.advancements"
    );

    private static final Set<String> STOP_TOKENS = Set.of(
        "key",
        "keys",
        "gui",
        "bind",
        "keybind",
        "keybinds",
        "category",
        "categories",
        "desc",
        "toggle",
        "hotkey"
    );

    private OwnerModResolver() {}

    /**
     * Resolves the owning modId, returning null when ownership cannot be determined reliably.
     */
    public static String resolve(
        String id,
        String category,
        String enUsNamespace,
        Set<String> installedModIds
    ) {
        if (enUsNamespace != null && !enUsNamespace.isEmpty() && installedModIds.contains(enUsNamespace)) {
            return enUsNamespace;
        }
        if (isVanillaKey(id, category)) {
            return "minecraft";
        }
        if (installedModIds.isEmpty()) {
            return null;
        }

        Map<String, String> normalizedMods = new HashMap<>(installedModIds.size() * 2);
        for (String modId : installedModIds) {
            if (modId != null && !modId.isEmpty()) {
                normalizedMods.put(modId.toLowerCase(Locale.ROOT), modId);
            }
        }

        String fromId = findBestTokenMatch(id, normalizedMods);
        if (fromId != null) {
            return fromId;
        }
        return findBestTokenMatch(category, normalizedMods);
    }

    private static boolean isVanillaKey(String id, String category) {
        if (category != null && VANILLA_CATEGORIES.contains(category)) {
            return true;
        }
        if (id == null) {
            return false;
        }
        return id.startsWith("key.hotbar.")
            || id.startsWith("key.debug.")
            || VANILLA_KEY_IDS.contains(id);
    }

    private static String findBestTokenMatch(String raw, Map<String, String> normalizedMods) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        String bestMatch = null;
        int bestLen = 0;
        for (String token : TOKEN_SPLIT.split(raw.toLowerCase(Locale.ROOT))) {
            if (token.isEmpty() || STOP_TOKENS.contains(token)) {
                continue;
            }
            String matched = normalizedMods.get(token);
            if (matched != null && token.length() > bestLen) {
                bestMatch = matched;
                bestLen = token.length();
            }
        }
        return bestMatch;
    }
}
