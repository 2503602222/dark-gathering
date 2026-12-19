package io.github._2503602222.darkgathering.daisojo;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Shared geometry for dropped, carried and placed vessels. Dimensions in sixteenths. */
final class BearRenderer extends EntityRenderer<Doll> {
    static final ResourceLocation CLOTH=new ResourceLocation("minecraft","textures/block/white_wool.png");
    static final ResourceLocation IRON=new ResourceLocation("minecraft","textures/block/iron_block.png");
    private static final ModelPart UNIT;
    static {
        MeshDefinition mesh=new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("cube",CubeListBuilder.create().texOffs(0,0).addBox(-4,-4,-4,8,8,8),PartPose.ZERO);
        UNIT=LayerDefinition.create(mesh,32,16).bakeRoot().getChild("cube");
    }
    BearRenderer(EntityRendererProvider.Context ctx){super(ctx);shadowRadius=.27f;}
    @Override public ResourceLocation getTextureLocation(Doll doll){return CLOTH;}
    @Override public void render(Doll doll,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180-yaw));
        pose.translate(0,.32,0);
        pose.scale(-.066f,.066f,-.066f);
        new Draw(pose,buffers,light).bear(doll.state());
        pose.popPose();
    }
    static final class Extension implements IClientItemExtensions {
        private BlockEntityWithoutLevelRenderer renderer;
        @Override public BlockEntityWithoutLevelRenderer getCustomRenderer(){
            Minecraft mc=Minecraft.getInstance();
            if(renderer==null) renderer=new BlockEntityWithoutLevelRenderer(mc.getBlockEntityRenderDispatcher(),mc.getEntityModels()){
                @Override public void renderByItem(ItemStack stack,ItemDisplayContext ctx,PoseStack p,MultiBufferSource buf,int light,int overlay){
                    p.pushPose();
                    p.translate(.5,.5,.5);
                    float scale=stack.is(Vessels.BEAR.get())?.062f:.047f;
                    p.scale(scale,scale,scale);
                    Draw d=new Draw(p,buf,light);
                    var tag=stack.getTag();
                    if(!stack.is(Vessels.EMPTY.get()))d.bear(tag==null?0:tag.getInt("Stage"));
                    if(!stack.is(Vessels.BEAR.get())){
                        float age=tag!=null && tag.contains("Lid") && mc.level!=null?mc.level.getGameTime()-tag.getLong("Lid")+mc.getFrameTime():30;
                        float t=net.minecraft.util.Mth.clamp(age/12,0,1);
                        d.cage(stack.is(Vessels.EMPTY.get())?t:1-t);
                    }
                    p.popPose();
                }
            };
            return renderer;
        }
    }
    private record Draw(PoseStack p,MultiBufferSource buf,int light) {
        void box(double x,double y,double z,double w,double h,double depth,int rgb){
            p.pushPose();
            p.translate(x,y,z);
            p.scale((float)w*2,(float)h*2,(float)depth*2);
            UNIT.render(p,buf.getBuffer((rgb&0x2000000)!=0?RenderType.eyes(CLOTH):RenderType.entityCutout((rgb&0x1000000)!=0?IRON:CLOTH)),
                (rgb&0x2000000)!=0?LightTexture.FULL_BRIGHT:light,OverlayTexture.NO_OVERLAY,
                (rgb>>16&255)/255f,(rgb>>8&255)/255f,(rgb&255)/255f,1);
            p.popPose();
        }
        void cord(float angle,double y,double z,int color,double width){
            p.pushPose();p.translate(0,y,z);p.mulPose(Axis.ZP.rotationDegrees(angle));
            box(0,0,0,width,.52,.48,color);
            for(int i=-6;i<=6;i+=2)box(i,.07,.06,.43,.55,.51,0xd4b88a);
            p.popPose();
        }
        void bear(int stage){
            int fur=0xae8068;
            box(0,-.45,0,11,8,8,fur);
            box(0,3.6,0,9,1,7,0xc4997b);
            box(0,-4.5,0,9,1,7,0x885849);
            for(int i:new int[]{-1,1}){
                box(i*5,3.9,0,3,3,2.8,fur);
                box(i*5,3.9,1.44,1.9,1.9,.25,0x76443e);
                box(i*5.65,-.45,0,1,6,6,fur);
                box(i*2.72,.65,4.03,2.1,2.1,.33,0x614341);
                box(i*2.72,.65,4.28,1.65,1.65,.38,stage==1?0x2fff4db:0x17131e);
                if(stage==0)box(i*2.72-.36,1.05,4.51,.36,.36,.1,0xfff4dc);
                box(i*3.85,-1.5,4.1,1.75,.82,.25,0xbc6864);
                for(int n=0;n<4;n++)box(i*4.7,2.7-n*.79,4.05,.52,.15,.12,0x523238);
            }
            box(0,-1.25,4.35,4.35,2.65,1.3,0xf5dfba);
            box(0,-.46,5.08,1,.6,.35,0x281d25);
            box(0,-1.14,5.04,.16,.94,.2,0x68413a);
            if(stage==0){
                cord(16,-2.34,5.25,0xf3dfb3,12.5);
                cord(-16,-2.34,5.66,0xf3dfb3,12.5);
                box(0,-2.4,5.95,1.3,1.15,.82,0xc89763);
                for(int i:new int[]{-1,1}){
                    box(i*6.16,-1.1,0,.45,.64,10.6,0xf0d4a2);
                    box(i*.45,-3.9,5.92,.4,2.6,.38,0xf0d4a2);
                }
                box(0,-1.1,-5.22,12.6,.64,.46,0xf0d4a2);
            }
        }
        void cage(float open){
            int steel=0x1555361,edge=0x1a9a6a0;
            box(0,-6.5,0,16,1.45,16,steel);
            box(0,-5.8,0,15.7,.3,15.7,edge);
            for(int i:new int[]{-1,1}){
                for(int a=-7;a<=7;a+=2){
                    box(a,0,i*7,.42,12,.42,steel);
                    box(i*7,0,a,.42,12,.42,steel);
                }
                for(int a:new int[]{-4,5}){
                    box(0,a,i*7,15,.55,.72,edge);
                    box(i*7,a,0,.72,.55,15,edge);
                }
                cord(i*12,-2,i*7.55,0xa07953,15.2);
                box(i*7.5,-2.1,0,.5,.6,15,0xd9b377);
            }
            box(0,4.4,7.56,2,2.25,.75,0xac793f);
            box(0,4.42,8,.56,1,.2,0x312633);
            p.pushPose();p.translate(0,6,-7.4);
            p.mulPose(Axis.XP.rotationDegrees(-105*open));
            box(0,.38,7.4,15.7,1,15.7,steel);
            for(int i=-6;i<=6;i+=3)box(i,1,7.4,.56,.42,15,edge);
            box(0,1.3,7.4,15.8,.42,1.5,0xd9b377);
            p.popPose();
        }
    }
}
