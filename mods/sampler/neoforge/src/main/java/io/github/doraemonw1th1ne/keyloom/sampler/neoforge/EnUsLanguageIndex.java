package io.github.doraemonw1th1ne.keyloom.sampler.neoforge;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Read-only index of loaded assets/&lt;namespace&gt;/lang/en_us.json translations and source namespaces.
 * Intentionally avoids falling back to raw translation keys so missing entries stay null in manifests.
 */
public final class EnUsLanguageIndex {
    private final Map<String, String> translations;
    private final Map<String, String> keyNamespaces;

    private EnUsLanguageIndex(Map<String, String> translations, Map<String, String> keyNamespaces) {
        this.translations = translations;
        this.keyNamespaces = keyNamespaces;
    }

    public static EnUsLanguageIndex load(ResourceManager resourceManager) {
        Map<String, String> translations = new HashMap<>(2048);
        Map<String, String> namespaces = new HashMap<>(2048);

        for (String namespace : resourceManager.getNamespaces()) {
            ResourceLocation location = ResourceLocation.fromNamespaceAndPath(namespace, "lang/en_us.json");
            List<Resource> stack = resourceManager.getResourceStack(location);
            for (Resource resource : stack) {
                try (Reader reader = resource.openAsReader()) {
                    JsonElement parsed = JsonParser.parseReader(reader);
                    if (!parsed.isJsonObject()) {
                        continue;
                    }
                    JsonObject obj = parsed.getAsJsonObject();
                    for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
                        if (entry.getValue().isJsonPrimitive() && entry.getValue().getAsJsonPrimitive().isString()) {
                            translations.put(entry.getKey(), entry.getValue().getAsString());
                            namespaces.put(entry.getKey(), namespace);
                        }
                    }
                } catch (Exception ignored) {
                    // Malformed third-party lang file must never abort manifest scanning.
                }
            }
        }
        return new EnUsLanguageIndex(translations, namespaces);
    }

    public String getTranslationOrNull(String key) {
        if (key == null || key.isEmpty()) {
            return null;
        }
        return translations.get(key);
    }

    public String getNamespaceOrNull(String key) {
        if (key == null || key.isEmpty()) {
            return null;
        }
        return keyNamespaces.get(key);
    }
}
