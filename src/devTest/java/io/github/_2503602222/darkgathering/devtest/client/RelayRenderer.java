package io.github._2503602222.darkgathering.devtest.client;

import io.github._2503602222.darkgathering.devtest.DarkGatheringDev;
import io.github._2503602222.darkgathering.devtest.entity.Relay;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@Mod.EventBusSubscriber(modid = DarkGatheringDev.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class RelayRenderer extends GeoEntityRenderer<Relay> {
    private RelayRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = 0.48f;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(DarkGatheringDev.RELAY.get(), RelayRenderer::new);
    }

    private static final class Model extends GeoModel<Relay> {
        private static final ResourceLocation GEO = asset("geo/relay.geo.json");
        private static final ResourceLocation SKIN = asset("textures/entity/relay.png");
        private static final ResourceLocation MOTION = asset("animations/relay.animation.json");

        private static ResourceLocation asset(String path) {
            return new ResourceLocation(DarkGatheringDev.ID, path);
        }

        @Override public ResourceLocation getModelResource(Relay relay) { return GEO; }
        @Override public ResourceLocation getTextureResource(Relay relay) { return SKIN; }
        @Override public ResourceLocation getAnimationResource(Relay relay) { return MOTION; }
    }
}
