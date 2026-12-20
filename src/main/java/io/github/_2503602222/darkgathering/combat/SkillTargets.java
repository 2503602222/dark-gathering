package io.github._2503602222.darkgathering.combat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Additional filter applied after normal target eligibility, both at cast and at hit. */
public record SkillTargets(boolean affectsPlayers) {
    public static final SkillTargets DEFAULT=new SkillTargets(true);
    public static final SkillTargets EXCLUDE_PLAYERS=new SkillTargets(false);
    public boolean allows(LivingEntity target){return affectsPlayers || !(target instanceof Player);}
}
