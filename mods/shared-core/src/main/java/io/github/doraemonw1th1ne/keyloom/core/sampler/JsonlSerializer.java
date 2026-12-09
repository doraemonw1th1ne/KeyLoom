package io.github.doraemonw1th1ne.keyloom.core.sampler;

import io.github.doraemonw1th1ne.keyloom.core.model.KeyMappingSnapshot;
import io.github.doraemonw1th1ne.keyloom.core.model.KeySliceMetrics;
import io.github.doraemonw1th1ne.keyloom.core.model.ManifestRecord;
import io.github.doraemonw1th1ne.keyloom.core.model.RebindChange;
import io.github.doraemonw1th1ne.keyloom.core.model.RebindRecord;
import io.github.doraemonw1th1ne.keyloom.core.model.SliceRecord;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Iterator;
import java.util.Map;

/**
 * Dependency-free RFC 8259 single-line JSON serializer conforming strictly to schema/*.schema.json.
 */
public final class JsonlSerializer {
    private JsonlSerializer() {}

    public static String toJson(ManifestRecord record) {
        StringBuilder sb = new StringBuilder(4096);
        sb.append('{');
        appendField(sb, "type", "manifest");
        sb.append(',');
        appendField(sb, "schema", record.schema());
        sb.append(',');
        appendField(sb, "samplerVersion", record.samplerVersion());
        sb.append(',');
        appendField(sb, "sessionId", record.sessionId());
        sb.append(',');
        appendField(sb, "playerId", record.playerId());
        sb.append(',');
        appendField(sb, "startedAt", record.startedAt());
        sb.append(',');
        appendField(sb, "mcVersion", record.mcVersion());
        sb.append(',');
        appendField(sb, "loader", record.loader());
        sb.append(',');
        appendField(sb, "loaderVersion", record.loaderVersion());
        sb.append(',');
        appendNullableField(sb, "packHint", record.packHint());
        sb.append(',');
        appendField(sb, "modCount", record.modCount());
        sb.append(',');
        appendKey(sb, "mods");
        appendStringMap(sb, record.mods());
        sb.append(',');
        appendKey(sb, "keyMappings");
        sb.append('[');
        for (int i = 0; i < record.keyMappings().size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            appendKeyMappingSnapshot(sb, record.keyMappings().get(i));
        }
        sb.append(']');
        sb.append('}');
        return sb.toString();
    }

    public static String toJson(SliceRecord record) {
        StringBuilder sb = new StringBuilder(1024);
        sb.append('{');
        appendField(sb, "type", "slice");
        sb.append(',');
        appendField(sb, "idx", record.idx());
        sb.append(',');
        appendNumberField(sb, "activeSec", record.activeSec());
        sb.append(',');
        appendNumberField(sb, "wallSec", record.wallSec());
        sb.append(',');
        appendField(sb, "endedAt", record.endedAt());
        sb.append(',');
        appendKey(sb, "keys");
        sb.append('{');
        Iterator<Map.Entry<String, KeySliceMetrics>> it = record.keys().entrySet().iterator();
        boolean first = true;
        while (it.hasNext()) {
            Map.Entry<String, KeySliceMetrics> entry = it.next();
            if (!first) {
                sb.append(',');
            }
            first = false;
            appendKey(sb, entry.getKey());
            appendKeySliceMetrics(sb, entry.getValue());
        }
        sb.append('}');
        sb.append('}');
        return sb.toString();
    }

    public static String toJson(RebindRecord record) {
        StringBuilder sb = new StringBuilder(512);
        sb.append('{');
        appendField(sb, "type", "rebind");
        sb.append(',');
        appendField(sb, "afterSliceIdx", record.afterSliceIdx());
        sb.append(',');
        appendField(sb, "recordedAt", record.recordedAt());
        sb.append(',');
        appendKey(sb, "changes");
        sb.append('[');
        for (int i = 0; i < record.changes().size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            RebindChange change = record.changes().get(i);
            sb.append('{');
            appendField(sb, "id", change.id());
            sb.append(',');
            appendField(sb, "boundKey", change.boundKey());
            sb.append(',');
            appendField(sb, "boundModifier", change.boundModifier().name());
            sb.append(',');
            appendField(sb, "conflictCount", change.conflictCount());
            sb.append('}');
        }
        sb.append(']');
        sb.append('}');
        return sb.toString();
    }

    private static void appendKeyMappingSnapshot(StringBuilder sb, KeyMappingSnapshot snap) {
        sb.append('{');
        appendField(sb, "id", snap.id());
        sb.append(',');
        appendField(sb, "category", snap.category());
        sb.append(',');
        appendNullableField(sb, "enCategory", snap.enCategory());
        sb.append(',');
        appendNullableField(sb, "enName", snap.enName());
        sb.append(',');
        appendNullableField(sb, "ownerModId", snap.ownerModId());
        sb.append(',');
        appendField(sb, "defaultKey", snap.defaultKey());
        sb.append(',');
        appendField(sb, "defaultModifier", snap.defaultModifier().name());
        sb.append(',');
        appendField(sb, "boundKey", snap.boundKey());
        sb.append(',');
        appendField(sb, "boundModifier", snap.boundModifier().name());
        sb.append(',');
        appendField(sb, "conflictCount", snap.conflictCount());
        sb.append(',');
        appendField(sb, "context", snap.context().name());
        sb.append(',');
        appendNullableField(sb, "rawContext", snap.rawContext());
        sb.append('}');
    }

    private static void appendKeySliceMetrics(StringBuilder sb, KeySliceMetrics metrics) {
        sb.append('{');
        appendField(sb, "taps", metrics.taps());
        sb.append(',');
        appendField(sb, "holds", metrics.holds());
        sb.append(',');
        appendField(sb, "holdTicks", metrics.holdTicks());
        sb.append(',');
        appendField(sb, "maxBurst10s", metrics.maxBurst10s());
        sb.append(',');
        appendField(sb, "inGame", metrics.inGame());
        sb.append(',');
        appendField(sb, "gui", metrics.gui());
        sb.append(',');
        appendKey(sb, "handMods");
        appendIntMap(sb, metrics.handMods());
        sb.append('}');
    }

    private static void appendStringMap(StringBuilder sb, Map<String, String> map) {
        sb.append('{');
        boolean first = true;
        for (Map.Entry<String, String> entry : map.entrySet()) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            appendKey(sb, entry.getKey());
            appendString(sb, entry.getValue());
        }
        sb.append('}');
    }

    private static void appendIntMap(StringBuilder sb, Map<String, Integer> map) {
        sb.append('{');
        boolean first = true;
        for (Map.Entry<String, Integer> entry : map.entrySet()) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            appendKey(sb, entry.getKey());
            sb.append(entry.getValue().intValue());
        }
        sb.append('}');
    }

    private static void appendKey(StringBuilder sb, String key) {
        appendString(sb, key);
        sb.append(':');
    }

    private static void appendField(StringBuilder sb, String key, String value) {
        appendKey(sb, key);
        appendString(sb, value);
    }

    private static void appendNullableField(StringBuilder sb, String key, String value) {
        appendKey(sb, key);
        if (value == null) {
            sb.append("null");
        } else {
            appendString(sb, value);
        }
    }

    private static void appendField(StringBuilder sb, String key, int value) {
        appendKey(sb, key);
        sb.append(value);
    }

    private static void appendNumberField(StringBuilder sb, String key, double value) {
        appendKey(sb, key);
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("JSON number must be finite: " + value);
        }
        BigDecimal rounded = BigDecimal.valueOf(value)
            .setScale(3, RoundingMode.HALF_UP)
            .stripTrailingZeros();
        if (rounded.compareTo(BigDecimal.ZERO) == 0) {
            sb.append('0');
        } else {
            sb.append(rounded.toPlainString());
        }
    }

    static void appendString(StringBuilder sb, String value) {
        sb.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
    }
}
