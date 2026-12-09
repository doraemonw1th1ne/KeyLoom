package io.github.doraemonw1th1ne.keyloom.sampler.fabric;

import io.github.doraemonw1th1ne.keyloom.core.model.ConflictContextType;
import io.github.doraemonw1th1ne.keyloom.core.model.KeyMappingSnapshot;
import io.github.doraemonw1th1ne.keyloom.core.model.KeyModifierType;
import io.github.doraemonw1th1ne.keyloom.core.model.ManifestRecord;
import io.github.doraemonw1th1ne.keyloom.core.sampler.ConflictCalculator;
import io.github.doraemonw1th1ne.keyloom.core.sampler.ConflictCalculator.BindingDescriptor;
import io.github.doraemonw1th1ne.keyloom.core.sampler.OwnerModResolver;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.SharedConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Scans FabricLoader runtime mods, ResourceManager en_us index, and vanilla KeyMapping array.
 */
public final class ManifestScanner {
    private static final int SCHEMA_VERSION = 1;

    private ManifestScanner() {}

    public static ManifestRecord scan(
        Minecraft mc,
        String samplerVersion,
        String sessionId,
        String playerId,
        EnUsLanguageIndex enUs
    ) {
        Map<String, String> mods = collectInstalledMods();
        List<KeyMappingSnapshot> snapshots = scanKeyMappings(mc, mods, enUs);

        String mcVersion = SharedConstants.getCurrentVersion().getName();
        String loaderVersion = FabricLoader.getInstance()
            .getModContainer("fabricloader")
            .map(c -> c.getMetadata().getVersion().getFriendlyString())
            .orElse("unknown");

        return new ManifestRecord(
            SCHEMA_VERSION,
            samplerVersion,
            sessionId,
            playerId,
            Instant.now().toString(),
            mcVersion,
            "fabric",
            loaderVersion,
            null,
            mods.size(),
            mods,
            snapshots
        );
    }

    public static List<KeyMappingSnapshot> scanKeyMappings(
        Minecraft mc,
        Map<String, String> mods,
        EnUsLanguageIndex enUs
    ) {
        KeyMapping[] mappings = mc.options.keyMappings;
        List<BindingDescriptor> descriptors = new ArrayList<>(mappings.length);
        for (KeyMapping mapping : mappings) {
            descriptors.add(new BindingDescriptor(
                mapping.getName(),
                mapping.saveString(),
                KeyModifierType.NONE
            ));
        }

        int[] conflicts = ConflictCalculator.computeConflictCounts(descriptors);
        List<KeyMappingSnapshot> snapshots = new ArrayList<>(mappings.length);

        for (int i = 0; i < mappings.length; i++) {
            KeyMapping mapping = mappings[i];
            String id = mapping.getName();
            String category = mapping.getCategory();

            snapshots.add(new KeyMappingSnapshot(
                id,
                category,
                enUs.getTranslationOrNull(category),
                enUs.getTranslationOrNull(id),
                OwnerModResolver.resolve(id, category, enUs.getNamespaceOrNull(id), mods.keySet()),
                mapping.getDefaultKey().getName(),
                KeyModifierType.NONE,
                mapping.saveString(),
                KeyModifierType.NONE,
                conflicts[i],
                ConflictContextType.UNIVERSAL,
                null
            ));
        }
        return snapshots;
    }

    public static Map<String, String> collectInstalledMods() {
        Map<String, String> mods = new TreeMap<>();
        for (ModContainer container : FabricLoader.getInstance().getAllMods()) {
            mods.put(
                container.getMetadata().getId(),
                container.getMetadata().getVersion().getFriendlyString()
            );
        }
        return mods;
    }
}
