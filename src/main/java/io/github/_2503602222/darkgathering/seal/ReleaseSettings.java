package io.github._2503602222.darkgathering.seal;

import io.github._2503602222.darkgathering.config.GraduateFile;
import com.google.gson.*;
import java.util.*;
import net.minecraft.resources.ResourceLocation;

public record ReleaseSettings(int releaseTicks,Map<String,Integer> overrides) {
    public static final GraduateFile<ReleaseSettings> FILE=new GraduateFile<>("release",new ReleaseSettings(40,Map.of()),ReleaseSettings::parse);
    public int duration(ResourceLocation id){return overrides.getOrDefault(id.toString(),releaseTicks);}
    static int ticks(JsonElement e){
        if(!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isNumber()) throw new IllegalArgumentException("Expected tick count");
        int i=e.getAsBigDecimal().intValueExact();
        if(i<4 || i>1200)throw new IllegalArgumentException("Expected 4..1200 ticks");
        return i;
    }
    static ReleaseSettings parse(JsonObject j){
        if(!Set.of("releaseTicks","overrides").containsAll(j.keySet()))throw new IllegalArgumentException("Unexpected setting");
        Map<String,Integer> m=new HashMap<>();
        if(j.has("overrides"))j.getAsJsonObject("overrides").entrySet().forEach(e->m.put(new ResourceLocation(e.getKey()).toString(),ticks(e.getValue())));
        return new ReleaseSettings(ticks(j.get("releaseTicks")),Map.copyOf(m));
    }
}
