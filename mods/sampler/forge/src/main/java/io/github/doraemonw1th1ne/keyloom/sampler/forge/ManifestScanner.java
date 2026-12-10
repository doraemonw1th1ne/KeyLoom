package io.github.doraemonw1th1ne.keyloom.sampler.forge;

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
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.SharedConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModInfo;

/**
 * Scans the runtime Forge ModList, ResourceManager en_us index, and KeyMapping array.
 */
public final class ManifestScanner {
    private static final int SCHEMA_VERSION = 1;

    private record ContextClassification(ConflictContextType context, String rawContext) {}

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
        String loader = detectLoader();
        String loaderVersion = ModList.get()
            .getModContainerById("neoforge")
            .map(c -> c.getModInfo().getVersion().toString())
            .orElseGet(() -> ModList.get()
                .getModContainerById("forge")
                .map(c -> c.getModInfo().getVersion().toString())
                .orElse("unknown"));

        return new ManifestRecord(
            SCHEMA_VERSION,
            samplerVersion,
            sessionId,
            playerId,
            Instant.now().toString(),
            mcVersion,
            loader,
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
                mapping.getKey().getName(),
                mapModifier(mapping.getKeyModifier())
            ));
        }

        int[] conflicts = ConflictCalculator.computeConflictCounts(descriptors);
        List<KeyMappingSnapshot> snapshots = new ArrayList<>(mappings.length);

        for (int i = 0; i < mappings.length; i++) {
            KeyMapping mapping = mappings[i];
            String id = mapping.getName();
            String category = mapping.getCategory();
            ContextClassification ctx = classifyContext(mapping.getKeyConflictContext());

            snapshots.add(new KeyMappingSnapshot(
                id,
                category,
                enUs.getTranslationOrNull(category),
                enUs.getTranslationOrNull(id),
                OwnerModResolver.resolve(id, category, enUs.getNamespaceOrNull(id), mods.keySet()),
                mapping.getDefaultKey().getName(),
                mapModifier(mapping.getDefaultKeyModifier()),
                mapping.getKey().getName(),
                mapModifier(mapping.getKeyModifier()),
                conflicts[i],
                ctx.context(),
                ctx.rawContext()
            ));
        }
        return snapshots;
    }

    public static Map<String, String> collectInstalledMods() {
        Map<String, String> mods = new TreeMap<>();
        for (IModInfo info : ModList.get().getMods()) {
            mods.put(info.getModId(), info.getVersion().toString());
        }
        return mods;
    }

    private static String detectLoader() {
        ModList modList = ModList.get();
        if (modList.isLoaded("neoforge")) {
            return "neoforge";
        }
        return modList.getModContainerById("forge")
            .map(c -> c.getModInfo().getDisplayName())
            .filter(name -> name != null && name.toLowerCase(Locale.ROOT).contains("neoforge"))
            .map(ignored -> "neoforge")
            .orElse("forge");
    }

    private static KeyModifierType mapModifier(KeyModifier modifier) {
        if (modifier == null) {
            return KeyModifierType.NONE;
        }
        return switch (modifier) {
            case SHIFT -> KeyModifierType.SHIFT;
            case CONTROL -> KeyModifierType.CONTROL;
            case ALT -> KeyModifierType.ALT;
            case NONE -> KeyModifierType.NONE;
        };
    }

    private static ContextClassification classifyContext(IKeyConflictContext ctx) {
        if (ctx == null) {
            return new ContextClassification(ConflictContextType.UNKNOWN, null);
        }
        if (ctx == KeyConflictContext.UNIVERSAL) {
            return new ContextClassification(ConflictContextType.UNIVERSAL, null);
        }
        if (ctx == KeyConflictContext.IN_GAME) {
            return new ContextClassification(ConflictContextType.IN_GAME, null);
        }
        if (ctx == KeyConflictContext.GUI) {
            return new ContextClassification(ConflictContextType.GUI, null);
        }
        if (ctx instanceof Enum<?> enumValue) {
            return new ContextClassification(
                ConflictContextType.CUSTOM,
                enumValue.getDeclaringClass().getName() + "#" + enumValue.name()
            );
        }
        return new ContextClassification(ConflictContextType.CUSTOM, ctx.getClass().getName());
    }
}
