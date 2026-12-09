package io.github.doraemonw1th1ne.keyloom.sampler.fabric;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import io.github.doraemonw1th1ne.keyloom.core.model.SliceRecord;
import io.github.doraemonw1th1ne.keyloom.sampler.fabric.SamplerRuntime.TopKeyStat;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Optional client command registration loaded only when fabric-command-api-v2 is available.
 */
public final class FabricClientCommands {
    private FabricClientCommands() {}

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(
                ClientCommandManager.literal("keyloom")
                    .then(ClientCommandManager.literal("status").executes(ctx -> {
                        String summary = SamplerRuntime.getInstance().getStatusSummary(Minecraft.getInstance());
                        ctx.getSource().sendFeedback(Component.literal(summary));
                        return 1;
                    }))
                    .then(ClientCommandManager.literal("open").executes(ctx -> {
                        Path dir = SamplerRuntime.getSessionsDir();
                        try {
                            Files.createDirectories(dir);
                            Util.getPlatform().openFile(dir.toFile());
                            ctx.getSource().sendFeedback(
                                Component.literal("Opened KeyLoom sessions directory: " + dir)
                            );
                            return 1;
                        } catch (Exception err) {
                            ctx.getSource().sendError(
                                Component.literal("Failed to open directory " + dir + ": " + err.getMessage())
                            );
                            return 0;
                        }
                    }))
                    .then(ClientCommandManager.literal("flush").executes(ctx -> {
                        SliceRecord flushed = SamplerRuntime.getInstance().flushSliceNow(Minecraft.getInstance());
                        if (flushed == null) {
                            ctx.getSource().sendFeedback(
                                Component.literal("KeyLoom: No active slice activity to flush.")
                            );
                        } else {
                            ctx.getSource().sendFeedback(
                                Component.literal(String.format(
                                    "KeyLoom: Flushed slice #%d (%d active keys, activeSec=%.1f, wallSec=%.1f).",
                                    flushed.idx(),
                                    flushed.keys().size(),
                                    flushed.activeSec(),
                                    flushed.wallSec()
                                ))
                            );
                        }
                        return 1;
                    }))
                    .then(ClientCommandManager.literal("top")
                        .executes(ctx -> showTopKeys(ctx.getSource(), 10))
                        .then(ClientCommandManager.argument("limit", IntegerArgumentType.integer(1, 50))
                            .executes(ctx -> showTopKeys(
                                ctx.getSource(),
                                IntegerArgumentType.getInteger(ctx, "limit")
                            ))))
            )
        );
    }

    private static int showTopKeys(FabricClientCommandSource source, int limit) {
        List<TopKeyStat> top = SamplerRuntime.getInstance().getTopKeys(Minecraft.getInstance(), limit);
        if (top.isEmpty()) {
            source.sendFeedback(
                Component.literal("KeyLoom: No KeyMapping triggers recorded in the current session yet.")
            );
            return 1;
        }
        StringBuilder sb = new StringBuilder("KeyLoom Top Keys (this session):\n");
        for (int i = 0; i < top.size(); i++) {
            TopKeyStat stat = top.get(i);
            sb.append(i + 1)
                .append(". ")
                .append(stat.id())
                .append(" = ")
                .append(stat.totalTriggers());
            if (i + 1 < top.size()) {
                sb.append('\n');
            }
        }
        source.sendFeedback(Component.literal(sb.toString()));
        return 1;
    }
}
