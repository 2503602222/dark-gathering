package io.github._2503602222.darkgathering.daisojo;

import java.util.function.BooleanSupplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Scope the suppression to the synchronous grasp hit. Never overwrite a target's velocity. */
@Mod.EventBusSubscriber(modid="dark_gathering")
public final class GraspImpulse {
    private static final ThreadLocal<LivingEntity> TARGET = new ThreadLocal<>();

    static boolean withoutKnockback(LivingEntity victim, BooleanSupplier hit) {
        var previous = TARGET.get();
        TARGET.set(victim);
        try {
            return hit.getAsBoolean();
        } finally {
            if (previous == null) TARGET.remove();
            else TARGET.set(previous);
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void onKnockback(LivingKnockBackEvent event) {
        if (event.getEntity() == TARGET.get()) event.setCanceled(true);
    }
}
