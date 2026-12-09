package io.github.doraemonw1th1ne.keyloom.sampler.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client-only Fabric entrypoint for KeyLoom: Sampler (1.20.1 &amp; 1.21.1).
 * Works with zero required Fabric API modules; registers /keyloom commands if fabric-command-api-v2 is present.
 */
public final class KeyLoomSamplerFabricMod implements ClientModInitializer {
    public static final String MOD_ID = "keyloom_sampler";
    public static final Logger LOGGER = LoggerFactory.getLogger("KeyLoomSampler");

    @Override
    public void onInitializeClient() {
        SamplerRuntime.getInstance();
        if (FabricLoader.getInstance().isModLoaded("fabric-command-api-v2")) {
            FabricClientCommands.register();
            LOGGER.info("KeyLoom: Sampler initialized for Fabric (commands enabled via fabric-command-api-v2).");
        } else {
            LOGGER.info("KeyLoom: Sampler initialized for Fabric (standalone mode; no fabric-command-api-v2).");
        }
    }
}
