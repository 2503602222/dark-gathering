package io.github._2503602222.darkgathering;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import software.bernie.geckolib.loading.FileLoader;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

@GameTestHolder(DarkGathering.ID)
@PrefixGameTestTemplate(false)
public final class AssetChecks {
    @GameTest(template = "platform", timeoutTicks = 100)
    public static void readAnimationResources(GameTestHelper test) {
        Path root = Path.of("../../src/main/resources").toAbsolutePath().normalize();
        try (var resources = new MultiPackResourceManager(PackType.CLIENT_RESOURCES,
                List.of(new PathPackResources("art", root, false)))) {
            for (String id : List.of("daisojo", "black_hand")) {
                var geo = FileLoader.loadModelFile(new ResourceLocation(DarkGathering.ID, "geo/" + id + ".geo.json"), resources);
                var clips = FileLoader.loadAnimationsFile(new ResourceLocation(DarkGathering.ID, "animations/" + id + ".animation.json"), resources);
                test.assertTrue(geo != null && clips != null, "Failed to parse " + id);
                var names = id.equals("daisojo") ? List.of("idle","chant","hurt") : List.of("extend","grip","retract");
                var field = java.util.Arrays.stream(clips.getClass().getDeclaredFields())
                    .filter(f -> Map.class.isAssignableFrom(f.getType()) && !java.lang.reflect.Modifier.isStatic(f.getModifiers()))
                    .findFirst().orElseThrow();
                field.setAccessible(true);
                var map = (Map<?,?>)field.get(clips);
                test.assertTrue(names.stream().allMatch(n -> map.get(n) != null), "Missing clips " + id);
                System.out.println("Verified GeckoLib resources " + id + " " + map.keySet());
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        test.succeed();
    }
}
