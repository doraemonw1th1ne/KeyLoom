package io.github.doraemonw1th1ne.keyloom.core.sampler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.doraemonw1th1ne.keyloom.core.model.ConflictContextType;
import io.github.doraemonw1th1ne.keyloom.core.model.KeyMappingSnapshot;
import io.github.doraemonw1th1ne.keyloom.core.model.KeyModifierType;
import io.github.doraemonw1th1ne.keyloom.core.model.KeySliceMetrics;
import io.github.doraemonw1th1ne.keyloom.core.model.ManifestRecord;
import io.github.doraemonw1th1ne.keyloom.core.model.RebindChange;
import io.github.doraemonw1th1ne.keyloom.core.model.RebindRecord;
import io.github.doraemonw1th1ne.keyloom.core.model.SliceRecord;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class JsonlSerializerAndWriterTest {
    @TempDir
    Path tempDir;

    @Test
    void writesValidSingleLineJsonlConformingToV1Contracts() throws Exception {
        Map<String, String> mods = new LinkedHashMap<>();
        mods.put("minecraft", "1.21.1");
        mods.put("tacz", "1.1.4");
        mods.put("jei", "19.69.0.457");

        List<KeyMappingSnapshot> mappings = List.of(
            new KeyMappingSnapshot(
                "key.tacz.reload.desc",
                "key.categories.tacz",
                "TaCZ",
                "Reload",
                "tacz",
                "key.keyboard.r",
                KeyModifierType.NONE,
                "key.keyboard.r",
                KeyModifierType.NONE,
                0,
                ConflictContextType.IN_GAME,
                null
            ),
            new KeyMappingSnapshot(
                "Reload Menu | CTRL + ALT + \"Quote\" \\ Test",
                "key.categories.custom",
                null,
                null,
                null,
                "scancode.115",
                KeyModifierType.CONTROL,
                "scancode.115",
                KeyModifierType.ALT,
                1,
                ConflictContextType.CUSTOM,
                "mezz.jei.common.input.JeiConflictContext$1"
            )
        );

        ManifestRecord manifest = new ManifestRecord(
            1,
            "0.1.0-SNAPSHOT",
            "00000000-0000-4000-8000-000000000099",
            "local-test-player",
            "2026-12-09T15:55:00Z",
            "1.21.1",
            "neoforge",
            "21.1.215",
            null,
            mods.size(),
            mods,
            mappings
        );

        Map<String, KeySliceMetrics> sliceKeys = new LinkedHashMap<>();
        sliceKeys.put(
            "key.tacz.reload.desc",
            new KeySliceMetrics(8, 1, 12, 4, 9, 0, Map.of("tacz", 9))
        );
        SliceRecord slice = new SliceRecord(0, 120.0, 127.456, "2026-12-09T15:57:07Z", sliceKeys);

        RebindRecord rebind = new RebindRecord(
            0,
            "2026-12-09T15:57:30Z",
            List.of(new RebindChange("key.tacz.reload.desc", "key.keyboard.g", KeyModifierType.NONE, 0))
        );

        Path contractOutput = Path.of("build/test-output/generated-session.jsonl");
        Files.deleteIfExists(contractOutput);
        writeSession(contractOutput, manifest, slice, rebind);

        Path tempOutput = tempDir.resolve("temp-session.jsonl");
        writeSession(tempOutput, manifest, slice, rebind);

        List<String> lines = Files.readAllLines(contractOutput, StandardCharsets.UTF_8);
        assertEquals(3, lines.size());
        assertTrue(lines.get(0).contains("\"type\":\"manifest\""));
        assertTrue(lines.get(0).contains("\"packHint\":null"));
        assertTrue(lines.get(0).contains("\\\"Quote\\\" \\\\ Test"));
        assertTrue(lines.get(1).contains("\"type\":\"slice\""));
        assertTrue(lines.get(1).contains("\"wallSec\":127.456"));
        assertTrue(lines.get(2).contains("\"type\":\"rebind\""));

        List<String> tempLines = Files.readAllLines(tempOutput, StandardCharsets.UTF_8);
        assertEquals(lines, tempLines);
    }

    private static void writeSession(
        Path path,
        ManifestRecord manifest,
        SliceRecord slice,
        RebindRecord rebind
    ) throws Exception {
        try (AsyncJsonlWriter writer = new AsyncJsonlWriter(path)) {
            assertTrue(writer.enqueue(JsonlSerializer.toJson(manifest)));
            assertTrue(writer.enqueue(JsonlSerializer.toJson(slice)));
            assertTrue(writer.enqueue(JsonlSerializer.toJson(rebind)));
            writer.close();
            assertNull(writer.getLastError());
        }
    }
}
