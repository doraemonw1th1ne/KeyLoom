package io.github.doraemonw1th1ne.keyloom.sampler.forge;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client-only Forge 1.20.1 entrypoint for KeyLoom: Sampler.
 */
@Mod(KeyLoomSamplerForgeMod.MOD_ID)
public final class KeyLoomSamplerForgeMod {
    public static final String MOD_ID = "keyloom_sampler";
    public static final Logger LOGGER = LoggerFactory.getLogger("KeyLoomSampler");

    public KeyLoomSamplerForgeMod() {
        ModLoadingContext.get().registerExtensionPoint(
            IExtensionPoint.DisplayTest.class,
            () -> new IExtensionPoint.DisplayTest(
                () -> NetworkConstants.IGNORESERVERONLY,
                (remoteVersion, isFromServer) -> true
            )
        );
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientSetup.register();
        }
    }

    private static final class ClientSetup {
        private static void register() {
            MinecraftForge.EVENT_BUS.register(SamplerRuntime.getInstance());
            MinecraftForge.EVENT_BUS.register(ClientCommands.class);
            LOGGER.info("KeyLoom: Sampler initialized for Forge / NeoForge 1.20.1 (read-only client instrumentation active).");
        }
    }
}
