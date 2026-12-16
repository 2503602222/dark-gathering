package io.github._2503602222.darkgathering.devtest;

import io.github._2503602222.darkgathering.devtest.entity.Relay;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(DarkGatheringDev.ID)
public final class DarkGatheringDev {
    public static final String ID = "dark_gathering_dev";
    private static final DeferredRegister<EntityType<?>> TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    public static final RegistryObject<EntityType<Relay>> RELAY = TYPES.register("relay",
            () -> EntityType.Builder.of(Relay::new, MobCategory.MISC)
                    .sized(1, 2).clientTrackingRange(6).updateInterval(2).build(ID + ":relay"));

    public DarkGatheringDev() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        TYPES.register(bus);
        bus.addListener((EntityAttributeCreationEvent event) -> event.put(RELAY.get(),
                Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.22).build()));
        MinecraftForge.EVENT_BUS.addListener(RelayCommands::register);
    }
}
