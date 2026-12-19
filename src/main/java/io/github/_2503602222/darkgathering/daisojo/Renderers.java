package io.github._2503602222.darkgathering.daisojo;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@Mod.EventBusSubscriber(modid="dark_gathering",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class Renderers {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Vessels.DOLL.get(),BearRenderer::new);
        event.registerEntityRenderer(Daisojo.TYPE.get(), ctx -> new GeoEntityRenderer<Daisojo>(ctx,new Model<>("daisojo")){
            @Override public net.minecraft.client.renderer.RenderType getRenderType(Daisojo d,ResourceLocation tex,
                    net.minecraft.client.renderer.MultiBufferSource b,float partial){
                return net.minecraft.client.renderer.RenderType.entityTranslucent(tex);
            }
            @Override public software.bernie.geckolib.core.object.Color getRenderColor(Daisojo d,float partial,int light){
                float a=d.presence(partial);
                return software.bernie.geckolib.core.object.Color.ofRGBA(255,255,255,(int)(255*a));
            }
        });
        event.registerEntityRenderer(Daisojo.HAND.get(), ctx -> new GeoEntityRenderer<BlackHand>(ctx,new Model<>("black_hand")));
    }
    private static final class Model<T extends Entity & GeoEntity> extends GeoModel<T> {
        final ResourceLocation geo,texture,animation;
        Model(String key) {
            geo=Daisojo.id("geo/"+key+".geo.json");
            texture=Daisojo.id("textures/entity/"+key+".png");
            String motion=key.equals("black_hand") ? "black_hand_strike" : key;
            animation=Daisojo.id("animations/"+motion+".animation.json");
        }
        @Override public ResourceLocation getModelResource(T e) { return geo; }
        @Override public ResourceLocation getTextureResource(T e) { return texture; }
        @Override public ResourceLocation getAnimationResource(T e) { return animation; }
    }
}
