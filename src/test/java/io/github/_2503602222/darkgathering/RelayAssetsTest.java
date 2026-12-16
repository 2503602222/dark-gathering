package io.github._2503602222.darkgathering;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Check exported files without adding development assets to the production classpath. */
class RelayAssetsTest {
    private static final Path ROOT = Path.of("src/devTest/resources/assets/dark_gathering_dev");

    private static JsonObject read(Path path) throws IOException {
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }

    @Test void modelAndTextureMatchSource() throws IOException {
        var source = read(Path.of("dev-assets/blockbench/relay.bbmodel"));
        assertEquals("geckolib_model", source.getAsJsonObject("meta").get("model_format").getAsString());
        var model = read(ROOT.resolve("geo/relay.geo.json")).getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        var texture = ROOT.resolve("textures/entity/relay.png");
        var embedded = source.getAsJsonArray("textures").get(0).getAsJsonObject().get("source").getAsString();
        assertArrayEquals(Base64.getDecoder().decode(embedded.split(",", 2)[1]), Files.readAllBytes(texture));
        var image = ImageIO.read(texture.toFile());
        var description = model.getAsJsonObject("description");
        assertEquals(image.getWidth(), description.get("texture_width").getAsInt());
        assertEquals(image.getHeight(), description.get("texture_height").getAsInt());
        Set<String> bones = new HashSet<>();
        int cubes = 0;
        for (var node : model.getAsJsonArray("bones")) {
            var bone = node.getAsJsonObject();
            String name = bone.get("name").getAsString();
            if (!name.equals("root")) {
                String expected = name.endsWith("_leg") || name.equals("body") ? "root" : "body";
                assertEquals(expected, bone.get("parent").getAsString(), name);
            }
            assertTrue(bones.add(name));
            if (bone.has("cubes")) cubes += bone.getAsJsonArray("cubes").size();
        }
        assertEquals(Set.of("root", "body", "head", "left_arm", "right_arm", "left_leg", "right_leg"), bones);
        assertEquals(source.getAsJsonArray("elements").size(), cubes);
        assertTrue(cubes > 0);
    }

    @Test void animationWindowsAreComplete() throws IOException {
        var clips = read(ROOT.resolve("animations/relay.animation.json")).getAsJsonObject("animations");
        var durations = Map.of("idle", 3, "walk", 1, "signal", 3);
        assertEquals(durations.keySet(), clips.keySet());
        for (var name : durations.keySet()) {
            var clip = clips.getAsJsonObject(name);
            assertEquals(!name.equals("signal"), clip.has("loop") && clip.get("loop").getAsBoolean());
            assertEquals(durations.get(name).doubleValue(), clip.get("animation_length").getAsDouble());
            var tracks = clip.getAsJsonObject("bones");
            assertTrue(tracks.keySet().containsAll(Set.of("left_arm", "right_arm", "head")));
            for (var bone : tracks.entrySet()) {
                for (var channel : bone.getValue().getAsJsonObject().entrySet()) {
                    var times = channel.getValue().getAsJsonObject().keySet();
                    assertTrue(times.contains("0.0"));
                    assertTrue(times.contains(durations.get(name) + ".0"));
                }
            }
        }
    }
}
