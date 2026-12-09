package io.github.doraemonw1th1ne.keyloom.sampler.fabric.mixin;

import io.github.doraemonw1th1ne.keyloom.sampler.fabric.SamplerRuntime;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void keyloom$onClientTick(CallbackInfo ci) {
        SamplerRuntime.getInstance().onClientTick((Minecraft) (Object) this);
    }
}
