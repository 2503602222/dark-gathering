package io.github._2503602222.darkgathering.registry;

import io.github._2503602222.darkgathering.DarkGathering;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModRegistries {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, DarkGathering.ID);
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, DarkGathering.ID);

    private ModRegistries() {}

    public static void attach(IEventBus modBus) {
        io.github._2503602222.darkgathering.daisojo.Daisojo.attach(modBus);
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
    }
}

