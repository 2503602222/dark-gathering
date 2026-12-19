package io.github._2503602222.darkgathering.daisojo;

import io.github._2503602222.darkgathering.seal.Bindings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="dark_gathering")
public final class VesselDrops {
    @SubscribeEvent public static void drop(EntityJoinLevelEvent e){
        if(!(e.getLevel() instanceof ServerLevel l) || !(e.getEntity() instanceof ItemEntity item)
           || !(item.getItem().is(Vessels.BEAR.get()) || item.getItem().is(Vessels.FULL.get())))return;
        var bond=Bindings.of(l).find(Vessels.ref(item.getItem()));
        if(bond!=null)bond.dropped(item.getUUID());
    }
}
