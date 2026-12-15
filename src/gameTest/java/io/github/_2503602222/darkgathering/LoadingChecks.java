package io.github._2503602222.darkgathering;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import software.bernie.geckolib.GeckoLib;

@GameTestHolder(DarkGathering.ID)
@PrefixGameTestTemplate(false)
public final class LoadingChecks {
    @GameTest(template = "platform")
    public static void loadsOnServer(GameTestHelper test) {
        test.assertTrue(ModList.get().isLoaded(DarkGathering.ID), "Mod not loaded");
        test.assertTrue(ModList.get().isLoaded(GeckoLib.MOD_ID), "GeckoLib not loaded");
        test.assertTrue(GeckoLib.hasInitialized, "GeckoLib was not initialized");
        test.succeed();
    }
}
