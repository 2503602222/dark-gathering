package io.github._2503602222.darkgathering.seal;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import net.minecraft.resources.ResourceLocation;
import static org.junit.jupiter.api.Assertions.*;

class ReleaseSettingsTest {
    @Test void override(){
        var r=ReleaseSettings.parse(JsonParser.parseString("{\"releaseTicks\":40,\"overrides\":{\"dark_gathering:daisojo\":60}}").getAsJsonObject());
        assertEquals(60,r.duration(new ResourceLocation("dark_gathering:daisojo")));
        assertEquals(40,r.duration(new ResourceLocation("dark_gathering:other")));
    }
    @Test void invalid(){
        for(String s:new String[]{"0","1201","4.1","true","-40"})
            assertThrows(RuntimeException.class,()->ReleaseSettings.parse(JsonParser.parseString("{\"releaseTicks\":"+s+"}").getAsJsonObject()));
    }
}
