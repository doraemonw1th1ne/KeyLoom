package io.github.doraemonw1th1ne.keyloom.sampler.neoforge.mixin;

import io.github.doraemonw1th1ne.keyloom.sampler.neoforge.SamplerRuntime;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Options.class)
public abstract class OptionsMixin {
    @Inject(method = "save", at = @At("TAIL"))
    private void keyloom$onOptionsSave(CallbackInfo ci) {
        SamplerRuntime.getInstance().onKeyMappingsCommitted();
    }
}
