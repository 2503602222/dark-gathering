package io.github._2503602222.darkgathering;

import io.github._2503602222.darkgathering.registry.ModRegistries;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import software.bernie.geckolib.GeckoLib;

@Mod(DarkGathering.ID)
public final class DarkGathering {
    public static final String ID = "dark_gathering";

    public DarkGathering() {
        GeckoLib.initialize();
        ModRegistries.attach(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
