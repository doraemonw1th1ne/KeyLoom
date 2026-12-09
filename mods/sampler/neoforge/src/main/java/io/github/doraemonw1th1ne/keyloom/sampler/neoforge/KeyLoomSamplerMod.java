package io.github.doraemonw1th1ne.keyloom.sampler.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client-only NeoForge 1.21.1 entrypoint for KeyLoom: Sampler.
 */
@Mod(value = KeyLoomSamplerMod.MOD_ID, dist = Dist.CLIENT)
public final class KeyLoomSamplerMod {
    public static final String MOD_ID = "keyloom_sampler";
    public static final Logger LOGGER = LoggerFactory.getLogger("KeyLoomSampler");

    public KeyLoomSamplerMod() {
        NeoForge.EVENT_BUS.register(SamplerRuntime.getInstance());
        NeoForge.EVENT_BUS.register(ClientCommands.class);
        LOGGER.info("KeyLoom: Sampler initialized (read-only client instrumentation active).");
    }
}
