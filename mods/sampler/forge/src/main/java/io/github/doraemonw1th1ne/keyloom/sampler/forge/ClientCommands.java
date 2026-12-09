package io.github.doraemonw1th1ne.keyloom.sampler.forge;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import io.github.doraemonw1th1ne.keyloom.core.model.SliceRecord;
import io.github.doraemonw1th1ne.keyloom.sampler.forge.SamplerRuntime.TopKeyStat;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Client-only /keyloom inspection and maintenance commands for Forge 1.20.1.
 */
public final class ClientCommands {
    private ClientCommands() {}

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("keyloom")
                .then(Commands.literal("status").executes(ctx -> {
                    String summary = SamplerRuntime.getInstance().getStatusSummary(Minecraft.getInstance());
                    ctx.getSource().sendSuccess(() -> Component.literal(summary), false);
                    return 1;
                }))
                .then(Commands.literal("open").executes(ctx -> {
                    Path dir = SamplerRuntime.getSessionsDir();
                    try {
                        Files.createDirectories(dir);
                        Util.getPlatform().openFile(dir.toFile());
                        ctx.getSource().sendSuccess(
                            () -> Component.literal("Opened KeyLoom sessions directory: " + dir),
                            false
                        );
                        return 1;
                    } catch (Exception err) {
                        ctx.getSource().sendFailure(
                            Component.literal("Failed to open directory " + dir + ": " + err.getMessage())
                        );
                        return 0;
                    }
                }))
                .then(Commands.literal("flush").executes(ctx -> {
                    SliceRecord flushed = SamplerRuntime.getInstance().flushSliceNow(Minecraft.getInstance());
                    if (flushed == null) {
                        ctx.getSource().sendSuccess(
                            () -> Component.literal("KeyLoom: No active slice activity to flush."),
                            false
                        );
                    } else {
                        ctx.getSource().sendSuccess(
                            () -> Component.literal(String.format(
                                "KeyLoom: Flushed slice #%d (%d active keys, activeSec=%.1f, wallSec=%.1f).",
                                flushed.idx(),
                                flushed.keys().size(),
                                flushed.activeSec(),
                                flushed.wallSec()
                            )),
                            false
                        );
                    }
                    return 1;
                }))
                .then(Commands.literal("top")
                    .executes(ctx -> showTopKeys(ctx.getSource(), 10))
                    .then(Commands.argument("limit", IntegerArgumentType.integer(1, 50))
                        .executes(ctx -> showTopKeys(
                            ctx.getSource(),
                            IntegerArgumentType.getInteger(ctx, "limit")
                        ))))
        );
    }

    private static int showTopKeys(CommandSourceStack source, int limit) {
        List<TopKeyStat> top = SamplerRuntime.getInstance().getTopKeys(Minecraft.getInstance(), limit);
        if (top.isEmpty()) {
            source.sendSuccess(
                () -> Component.literal("KeyLoom: No KeyMapping triggers recorded in the current session yet."),
                false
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
        source.sendSuccess(() -> Component.literal(sb.toString()), false);
        return 1;
    }
}
