package io.github._2503602222.darkgathering.daisojo;

import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;

final class Targets {
    private static final TagKey<EntityType<?>> BOSS=TagKey.create(Registries.ENTITY_TYPE,Daisojo.id("bosses"));
    static boolean boss(LivingEntity e, Rules rules) {
        return e.getType().is(BOSS) || (!rules.extraBossIds().isEmpty() &&
            rules.extraBossIds().contains(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString()));
    }
    static boolean valid(Daisojo caster, LivingEntity e) {
        return e!=caster && e.isAlive() && !e.isRemoved() && !e.isSpectator() && !e.isInvulnerable()
            && !(e instanceof ArmorStand) && e.isAttackable()
            && (!(e instanceof Player p) || !p.getAbilities().invulnerable && !p.isCreative());
    }
    static boolean within(Daisojo caster, LivingEntity e, double radius, double vertical) {
        double x=e.getX()-caster.getX(), z=e.getZ()-caster.getZ();
        return x*x+z*z<=radius*radius && Math.abs(e.getY()-caster.getY())<=vertical;
    }
}
