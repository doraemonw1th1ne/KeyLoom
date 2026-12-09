package io.github.doraemonw1th1ne.keyloom.sampler.forge;

import io.github.doraemonw1th1ne.keyloom.core.model.KeyMappingSnapshot;
import io.github.doraemonw1th1ne.keyloom.core.model.KeySliceMetrics;
import io.github.doraemonw1th1ne.keyloom.core.model.ManifestRecord;
import io.github.doraemonw1th1ne.keyloom.core.model.RebindRecord;
import io.github.doraemonw1th1ne.keyloom.core.model.SliceRecord;
import io.github.doraemonw1th1ne.keyloom.core.sampler.AsyncJsonlWriter;
import io.github.doraemonw1th1ne.keyloom.core.sampler.JsonlSerializer;
import io.github.doraemonw1th1ne.keyloom.core.sampler.LocalPlayerIdStore;
import io.github.doraemonw1th1ne.keyloom.core.sampler.RebindDiffer;
import io.github.doraemonw1th1ne.keyloom.sampler.forge.duck.KeyMappingStats;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * Coordinates client-side session lifecycle, active-play tick accounting, slice flushing,
 * and rebind diff tracking for Forge 1.20.1 KeyLoom: Sampler.
 */
public final class SamplerRuntime {
    private static final int TICKS_PER_SLICE = 2400; // 120 active gameplay seconds
    private static final double TICKS_PER_SECOND = 20.0;
    private static final DateTimeFormatter FILE_TS = DateTimeFormatter
        .ofPattern("yyyyMMdd-HHmmss")
        .withZone(ZoneOffset.UTC);

    private static final SamplerRuntime INSTANCE = new SamplerRuntime();

    private static volatile boolean samplingActive;
    private static volatile long activeTickCounter;

    private final RebindDiffer rebindDiffer = new RebindDiffer();
    private AsyncJsonlWriter writer;
    private Path currentSessionFile;
    private String currentSessionId;
    private Map<String, String> cachedMods = Map.of();
    private EnUsLanguageIndex cachedEnUs;
    private int sliceIdx;
    private int activeTicksInSlice;
    private long sliceWallStartMs;
    private int rebindCount;
    private int conflictCountAtStart;
    private boolean diffing;

    private SamplerRuntime() {
        Runtime.getRuntime().addShutdownHook(new Thread(this::shutdownSafely, "keyloom-shutdown"));
    }

    public static SamplerRuntime getInstance() {
        return INSTANCE;
    }

    public static boolean isSamplingActive() {
        return samplingActive;
    }

    public static long currentActiveTick() {
        return activeTickCounter;
    }

    public static boolean isGuiOpen() {
        return Minecraft.getInstance().screen != null;
    }

    public static String currentMainHandModId() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return null;
        }
        ItemStack held = mc.player.getMainHandItem();
        if (held.isEmpty()) {
            return null;
        }
        return BuiltInRegistries.ITEM.getKey(held.getItem()).getNamespace();
    }

    public static Path getSessionsDir() {
        return FMLPaths.GAMEDIR.get().resolve("keyloom").resolve("sessions");
    }

    @SubscribeEvent
    public void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        startSession(Minecraft.getInstance());
    }

    @SubscribeEvent
    public void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        endSession(Minecraft.getInstance());
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !samplingActive) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused() || !mc.isWindowActive()) {
            return;
        }
        activeTickCounter++;
        activeTicksInSlice++;
        for (KeyMapping mapping : mc.options.keyMappings) {
            ((KeyMappingStats) mapping).keyloom$onActiveHoldTick(activeTickCounter);
        }
        if (activeTicksInSlice >= TICKS_PER_SLICE) {
            flushSliceNow(mc);
        }
    }

    public synchronized void startSession(Minecraft mc) {
        endSession(mc);

        String samplerVersion = ModList.get()
            .getModContainerById(KeyLoomSamplerForgeMod.MOD_ID)
            .map(c -> c.getModInfo().getVersion().toString())
            .orElse("0.1.0");
        String sessionId = UUID.randomUUID().toString();
        Path keyloomDir = FMLPaths.GAMEDIR.get().resolve("keyloom");
        String playerId = LocalPlayerIdStore.loadOrCreate(keyloomDir.resolve("player_id.txt"));

        for (KeyMapping mapping : mc.options.keyMappings) {
            ((KeyMappingStats) mapping).keyloom$resetAllStats();
        }

        EnUsLanguageIndex enUs = EnUsLanguageIndex.load(mc.getResourceManager());
        ManifestRecord manifest = ManifestScanner.scan(mc, samplerVersion, sessionId, playerId, enUs);

        this.cachedMods = manifest.mods();
        this.cachedEnUs = enUs;
        this.rebindDiffer.initialize(manifest.keyMappings());
        this.conflictCountAtStart = (int) manifest.keyMappings().stream()
            .filter(k -> k.conflictCount() > 0)
            .count();

        String filename = "session-" + FILE_TS.format(Instant.now()) + "-" + sessionId.substring(0, 8) + ".jsonl";
        Path sessionPath = getSessionsDir().resolve(filename);
        try {
            this.writer = new AsyncJsonlWriter(sessionPath);
            this.writer.enqueue(JsonlSerializer.toJson(manifest));
            this.currentSessionFile = sessionPath;
            this.currentSessionId = sessionId;
            this.sliceIdx = 0;
            this.activeTicksInSlice = 0;
            this.sliceWallStartMs = System.currentTimeMillis();
            this.rebindCount = 0;
            activeTickCounter = 0L;
            samplingActive = true;
            KeyLoomSamplerForgeMod.LOGGER.info(
                "KeyLoom: Sampler started session {} ({} KeyMappings, writing to {})",
                sessionId,
                manifest.keyMappings().size(),
                sessionPath
            );
        } catch (Exception err) {
            KeyLoomSamplerForgeMod.LOGGER.error("KeyLoom: Sampler failed to open session file {}", sessionPath, err);
            this.writer = null;
            this.currentSessionFile = null;
            this.currentSessionId = null;
            samplingActive = false;
        }
    }

    public synchronized SliceRecord flushSliceNow(Minecraft mc) {
        if (!samplingActive || writer == null) {
            return null;
        }
        Map<String, KeySliceMetrics> keys = new LinkedHashMap<>();
        for (KeyMapping mapping : mc.options.keyMappings) {
            KeySliceMetrics metrics = ((KeyMappingStats) mapping).keyloom$drainSliceMetrics();
            if (metrics != null && metrics.isNonZero()) {
                keys.put(mapping.getName(), metrics);
            }
        }
        if (keys.isEmpty() && activeTicksInSlice == 0) {
            return null;
        }

        long nowMs = System.currentTimeMillis();
        double activeSec = activeTicksInSlice / TICKS_PER_SECOND;
        double wallSec = Math.max(0.0, (nowMs - sliceWallStartMs) / 1000.0);
        SliceRecord record = new SliceRecord(sliceIdx, activeSec, wallSec, Instant.now().toString(), keys);

        writer.enqueue(JsonlSerializer.toJson(record));
        sliceIdx++;
        activeTicksInSlice = 0;
        sliceWallStartMs = nowMs;
        return record;
    }

    public synchronized void onKeyMappingsCommitted() {
        if (!samplingActive || writer == null || diffing) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.options == null) {
            return;
        }
        diffing = true;
        try {
            if (cachedEnUs == null) {
                cachedEnUs = EnUsLanguageIndex.load(mc.getResourceManager());
            }
            if (cachedMods.isEmpty()) {
                cachedMods = ManifestScanner.collectInstalledMods();
            }
            List<KeyMappingSnapshot> current = ManifestScanner.scanKeyMappings(mc, cachedMods, cachedEnUs);
            Optional<RebindRecord> rebind = rebindDiffer.diffAndUpdate(
                current,
                sliceIdx - 1,
                Instant.now().toString()
            );
            if (rebind.isPresent()) {
                writer.enqueue(JsonlSerializer.toJson(rebind.get()));
                rebindCount++;
            }
        } finally {
            diffing = false;
        }
    }

    public synchronized void endSession(Minecraft mc) {
        if (!samplingActive && writer == null) {
            return;
        }
        try {
            if (samplingActive && mc != null && mc.options != null) {
                flushSliceNow(mc);
            }
        } finally {
            samplingActive = false;
            if (writer != null) {
                writer.close();
                writer = null;
            }
            currentSessionId = null;
        }
    }

    private void shutdownSafely() {
        samplingActive = false;
        AsyncJsonlWriter w = this.writer;
        if (w != null) {
            this.writer = null;
            w.close();
        }
    }

    public record TopKeyStat(String id, int totalTriggers) {}

    public synchronized List<TopKeyStat> getTopKeys(Minecraft mc, int limit) {
        List<TopKeyStat> all = new ArrayList<>();
        if (mc.options != null) {
            for (KeyMapping mapping : mc.options.keyMappings) {
                int total = ((KeyMappingStats) mapping).keyloom$getSessionTotalTriggers();
                if (total > 0) {
                    all.add(new TopKeyStat(mapping.getName(), total));
                }
            }
        }
        all.sort(Comparator.comparingInt(TopKeyStat::totalTriggers).reversed()
            .thenComparing(TopKeyStat::id));
        if (all.size() > limit) {
            return all.subList(0, limit);
        }
        return all;
    }

    public synchronized String getStatusSummary(Minecraft mc) {
        if (!samplingActive) {
            return "KeyLoom Sampler: IDLE (not in an active world session). Sessions dir: " + getSessionsDir();
        }
        int totalKeys = mc.options != null ? mc.options.keyMappings.length : 0;
        double currentSliceActive = activeTicksInSlice / TICKS_PER_SECOND;
        double totalActive = activeTickCounter / TICKS_PER_SECOND;
        return String.format(
            "KeyLoom Sampler: ACTIVE | session=%s | keys=%d (conflicting@join=%d) | slicesWritten=%d | currentSliceActive=%.1fs/%ds | totalActive=%.1fs | rebinds=%d | file=%s",
            currentSessionId,
            totalKeys,
            conflictCountAtStart,
            sliceIdx,
            currentSliceActive,
            TICKS_PER_SLICE / 20,
            totalActive,
            rebindCount,
            currentSessionFile
        );
    }
}
