package io.github._2503602222.darkgathering.config;

import com.google.gson.JsonObject;
import java.util.Set;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Shared base attributes. Each graduate supplies its own defaults and optional JSON overrides. */
public record GraduateStats(double maxHealth, double armor, double armorToughness,
                            double knockbackResistance, double movementSpeed, double followRange) {
    private static final Set<String> KEYS = Set.of("maxHealth", "armor", "armorToughness",
        "knockbackResistance", "movementSpeed", "followRange");

    public GraduateStats withOverrides(JsonObject root) {
        if (!root.has("attributes")) return this;
        if (!root.get("attributes").isJsonObject())
            throw new IllegalArgumentException("attributes must be an object");
        var obj = root.getAsJsonObject("attributes");
        for (String field : obj.keySet()) {
            if (!KEYS.contains(field)) throw new IllegalArgumentException("Unexpected attributes." + field);
        }
        return new GraduateStats(
            read(obj,"maxHealth",maxHealth,1,1024),
            read(obj,"armor",armor,0,30),
            read(obj,"armorToughness",armorToughness,0,20),
            read(obj,"knockbackResistance",knockbackResistance,0,1),
            read(obj,"movementSpeed",movementSpeed,0,1024),
            read(obj,"followRange",followRange,0,2048));
    }

    private static double read(JsonObject obj,String key,double fallback,double min,double max) {
        var e = obj.get(key);
        if (e == null) return fallback;
        if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isNumber())
            throw new IllegalArgumentException("attributes." + key + " must be numeric");
        double value = e.getAsDouble();
        if (!Double.isFinite(value) || value < min || value > max)
            throw new IllegalArgumentException("attributes." + key + " outside [" + min + ", " + max + "]");
        return value;
    }

    private static void set(LivingEntity entity, Attribute key, double value) {
        var attr = entity.getAttribute(key);
        if (attr != null && attr.getBaseValue() != value) attr.setBaseValue(value);
    }

    /** Preserve equipment/effect modifiers. A repeated reload with unchanged max HP never writes HP. */
    public void apply(LivingEntity entity, boolean fresh) {
        if (entity.level().isClientSide) return;
        float before = entity.getMaxHealth();
        float health = entity.getHealth();
        set(entity, Attributes.MAX_HEALTH, maxHealth);
        set(entity, Attributes.ARMOR, armor);
        set(entity, Attributes.ARMOR_TOUGHNESS, armorToughness);
        set(entity, Attributes.KNOCKBACK_RESISTANCE, knockbackResistance);
        set(entity, Attributes.MOVEMENT_SPEED, movementSpeed);
        set(entity, Attributes.FOLLOW_RANGE, followRange);
        float after = entity.getMaxHealth();
        if (fresh) entity.setHealth(after);
        else if (before != after && health > 0 && before > 0) {
            double scaled = Math.min(1.0, (double) health / before) * after;
            float rounded = (float) scaled;
            // Round toward zero on ratio changes, so alternating two configs cannot heal via rounding.
            if (rounded > scaled) rounded = Math.nextDown(rounded);
            entity.setHealth(Math.max(Float.MIN_VALUE, rounded));
        }
    }

    /** Only called on successful reload from the server thread. Never force-load chunks. */
    public int refresh(MinecraftServer server, Class<? extends LivingEntity> type) {
        int changed = 0;
        for (var level : server.getAllLevels()) {
            for (var e : level.getAllEntities()) {
                if (type.isInstance(e) && e.isAlive()) {
                    apply(type.cast(e), false);
                    changed++;
                }
            }
        }
        return changed;
    }
}
