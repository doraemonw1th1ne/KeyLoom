package io.github.doraemonw1th1ne.keyloom.sampler.neoforge.mixin;

import io.github.doraemonw1th1ne.keyloom.core.model.KeySliceMetrics;
import io.github.doraemonw1th1ne.keyloom.core.sampler.BurstWindowTracker;
import io.github.doraemonw1th1ne.keyloom.sampler.neoforge.SamplerRuntime;
import io.github.doraemonw1th1ne.keyloom.sampler.neoforge.duck.KeyMappingStats;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin implements KeyMappingStats {
    @Unique
    private static final int KEYLOOM_HOLD_THRESHOLD_TICKS = 4;

    @Unique
    private int keyloom$taps;
    @Unique
    private int keyloom$holds;
    @Unique
    private int keyloom$holdTicks;
    @Unique
    private int keyloom$inGame;
    @Unique
    private int keyloom$gui;
    @Unique
    private int keyloom$sessionTotalTriggers;

    @Unique
    private boolean keyloom$pressActive;
    @Unique
    private int keyloom$pressHoldTicks;
    @Unique
    private boolean keyloom$consumedThisPress;
    @Unique
    private boolean keyloom$holdCountedThisPress;
    @Unique
    private boolean keyloom$pressInGui;
    @Unique
    private String keyloom$pressHandMod;
    @Unique
    private long keyloom$lastMatchTick = Long.MIN_VALUE;

    @Unique
    private final BurstWindowTracker keyloom$burst = new BurstWindowTracker();
    @Unique
    private Map<String, Integer> keyloom$handMods;

    @Inject(method = "consumeClick", at = @At("RETURN"))
    private void keyloom$onConsumeClick(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && SamplerRuntime.isSamplingActive()) {
            keyloom$onConsumeClickTrue(
                SamplerRuntime.currentActiveTick(),
                SamplerRuntime.isGuiOpen(),
                SamplerRuntime.currentMainHandModId()
            );
        }
    }

    @Inject(method = "setDown", at = @At("HEAD"))
    private void keyloom$onSetDownHook(boolean value, CallbackInfo ci) {
        if (SamplerRuntime.isSamplingActive()) {
            keyloom$onSetDown(
                value,
                SamplerRuntime.currentActiveTick(),
                SamplerRuntime.isGuiOpen(),
                SamplerRuntime.currentMainHandModId()
            );
        }
    }

    @Inject(method = "matches", at = @At("RETURN"))
    private void keyloom$onMatches(int keysym, int scancode, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && SamplerRuntime.isSamplingActive() && SamplerRuntime.isGuiOpen()) {
            keyloom$onMatchesTrue(
                SamplerRuntime.currentActiveTick(),
                true,
                SamplerRuntime.currentMainHandModId()
            );
        }
    }

    @Inject(method = "matchesMouse", at = @At("RETURN"))
    private void keyloom$onMatchesMouse(int button, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && SamplerRuntime.isSamplingActive() && SamplerRuntime.isGuiOpen()) {
            keyloom$onMatchesTrue(
                SamplerRuntime.currentActiveTick(),
                true,
                SamplerRuntime.currentMainHandModId()
            );
        }
    }

    @Inject(method = "resetMapping", at = @At("TAIL"))
    private static void keyloom$onResetMapping(CallbackInfo ci) {
        SamplerRuntime.getInstance().onKeyMappingsCommitted();
    }

    @Override
    public void keyloom$onConsumeClickTrue(long activeTick, boolean inGui, String handModId) {
        keyloom$consumedThisPress = true;
        keyloom$taps++;
        keyloom$recordTriggerContext(activeTick, inGui, handModId);
    }

    @Override
    public void keyloom$onSetDown(boolean newDown, long activeTick, boolean inGui, String handModId) {
        boolean wasDown = ((KeyMapping) (Object) this).isDown();
        if (!wasDown && newDown) {
            keyloom$pressActive = true;
            keyloom$pressHoldTicks = 0;
            keyloom$consumedThisPress = false;
            keyloom$holdCountedThisPress = false;
            keyloom$pressInGui = inGui;
            keyloom$pressHandMod = handModId;
        } else if (wasDown && !newDown) {
            if (keyloom$pressActive && !keyloom$consumedThisPress && !keyloom$holdCountedThisPress) {
                keyloom$taps++;
                keyloom$recordTriggerContext(activeTick, keyloom$pressInGui, keyloom$pressHandMod);
            }
            keyloom$clearPressState();
        } else if (!newDown && keyloom$pressActive) {
            keyloom$clearPressState();
        }
    }

    @Override
    public void keyloom$onActiveHoldTick(long activeTick) {
        if (!keyloom$pressActive) {
            return;
        }
        keyloom$pressHoldTicks++;
        if (!keyloom$consumedThisPress && keyloom$pressHoldTicks >= KEYLOOM_HOLD_THRESHOLD_TICKS) {
            if (!keyloom$holdCountedThisPress) {
                keyloom$holdCountedThisPress = true;
                keyloom$holds++;
                keyloom$holdTicks += keyloom$pressHoldTicks;
                keyloom$recordTriggerContext(activeTick, keyloom$pressInGui, keyloom$pressHandMod);
            } else {
                keyloom$holdTicks++;
            }
        }
    }

    @Override
    public void keyloom$onMatchesTrue(long activeTick, boolean inGui, String handModId) {
        if (!inGui || keyloom$pressActive || activeTick == keyloom$lastMatchTick) {
            return;
        }
        keyloom$lastMatchTick = activeTick;
        keyloom$taps++;
        keyloom$recordTriggerContext(activeTick, true, handModId);
    }

    @Override
    public KeySliceMetrics keyloom$drainSliceMetrics() {
        int burst = keyloom$burst.getMaxBurst10s();
        if (keyloom$taps == 0 && keyloom$holds == 0 && keyloom$holdTicks == 0
            && keyloom$inGame == 0 && keyloom$gui == 0 && burst == 0) {
            return null;
        }
        Map<String, Integer> handModsCopy = (keyloom$handMods == null || keyloom$handMods.isEmpty())
            ? Collections.emptyMap()
            : new HashMap<>(keyloom$handMods);
        KeySliceMetrics metrics = new KeySliceMetrics(
            keyloom$taps,
            keyloom$holds,
            keyloom$holdTicks,
            burst,
            keyloom$inGame,
            keyloom$gui,
            handModsCopy
        );
        keyloom$taps = 0;
        keyloom$holds = 0;
        keyloom$holdTicks = 0;
        keyloom$inGame = 0;
        keyloom$gui = 0;
        keyloom$burst.reset();
        if (keyloom$handMods != null) {
            keyloom$handMods.clear();
        }
        return metrics;
    }

    @Override
    public void keyloom$resetAllStats() {
        keyloom$taps = 0;
        keyloom$holds = 0;
        keyloom$holdTicks = 0;
        keyloom$inGame = 0;
        keyloom$gui = 0;
        keyloom$sessionTotalTriggers = 0;
        keyloom$lastMatchTick = Long.MIN_VALUE;
        keyloom$clearPressState();
        keyloom$burst.reset();
        if (keyloom$handMods != null) {
            keyloom$handMods.clear();
        }
    }

    @Override
    public int keyloom$getSessionTotalTriggers() {
        return keyloom$sessionTotalTriggers;
    }

    @Unique
    private void keyloom$recordTriggerContext(long activeTick, boolean inGui, String handModId) {
        keyloom$sessionTotalTriggers++;
        if (inGui) {
            keyloom$gui++;
        } else {
            keyloom$inGame++;
        }
        keyloom$burst.recordEvent(activeTick);
        if (handModId != null && !handModId.isEmpty()) {
            if (keyloom$handMods == null) {
                keyloom$handMods = new HashMap<>(4);
            }
            keyloom$handMods.merge(handModId, 1, Integer::sum);
        }
    }

    @Unique
    private void keyloom$clearPressState() {
        keyloom$pressActive = false;
        keyloom$pressHoldTicks = 0;
        keyloom$consumedThisPress = false;
        keyloom$holdCountedThisPress = false;
        keyloom$pressInGui = false;
        keyloom$pressHandMod = null;
    }
}
