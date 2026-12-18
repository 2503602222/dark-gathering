package io.github._2503602222.darkgathering.devtest.client;

import io.github._2503602222.darkgathering.daisojo.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Opt-in Xvfb smoke check, excluded from the production jar. Only runs on a fresh CI runner. */
@Mod.EventBusSubscriber(modid="dark_gathering_dev",value=Dist.CLIENT)
public final class BattlePreview {
    private static boolean opening,spawned,idle,chant,hand,hurt,survival;
    private static int time;
    @SubscribeEvent public static void check(TickEvent.ClientTickEvent e) {
        if (!"1".equals(System.getenv("DG_CI_PREVIEW")) || !"true".equals(System.getenv("GITHUB_ACTIONS"))
                || e.phase!=TickEvent.Phase.END) return;
        Minecraft mc=Minecraft.getInstance();
        if (!opening && mc.screen instanceof TitleScreen && mc.getOverlay()==null) {
            opening=true;
            mc.options.hideGui=true;
            mc.createWorldOpenFlows().createFreshLevel("DG-preview-"+System.currentTimeMillis(),
                new LevelSettings("DG preview",GameType.CREATIVE,false,Difficulty.NORMAL,true,new GameRules(),
                    WorldDataConfiguration.DEFAULT),new WorldOptions(71234L,false,false),WorldPresets::createNormalWorldDimensions);
            return;
        }
        var server=mc.getSingleplayerServer();
        if (!opening || server==null || mc.level==null || mc.player==null || mc.screen!=null) return;
        if (!spawned) {
            spawned=true;
            server.execute(() -> {
                var level=server.overworld();
                var player=server.getPlayerList().getPlayers().get(0);
                var pos=new net.minecraft.core.BlockPos(player.getBlockX(),230,player.getBlockZ());
                for (int i=-9;i<=9;i++) for (int j=-4;j<=13;j++)
                    level.setBlockAndUpdate(pos.offset(i,-1,j),Blocks.SMOOTH_STONE.defaultBlockState());
                player.connection.teleport(pos.getX()+.5,230,pos.getZ()+.5,0,4);
                server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(2),
                    "summon dark_gathering:daisojo ~ ~ ~5 {Rotation:[180f,0f]}");
                var monk=level.getEntitiesOfClass(Daisojo.class,player.getBoundingBox().inflate(8)).get(0);
                monk.moveTo(pos.getX()+.5,230,pos.getZ()+5.5,180,0);
                monk.setYBodyRot(180);
                monk.setYHeadRot(180);

            });
            return;
        }
        time++;
        var box=mc.player.getBoundingBox().inflate(20);
        var list=mc.level.getEntitiesOfClass(Daisojo.class,box);
        if (!list.isEmpty()) {
            var monk=list.get(0);
            String pose=monk.currentAction().map(a -> a.action().getPath()).orElse("idle");
            boolean seen=!mc.level.getEntitiesOfClass(BlackHand.class,box).isEmpty();
            if (!idle && time>=45 && pose.equals("idle")) {
                idle=true;
                capture(mc,"idle");
                double x=monk.getX(), z=monk.getZ();
                server.execute(() -> {
                    var l=server.overworld();
                    var cow=EntityType.COW.create(l);
                    cow.setNoAi(true);
                    cow.moveTo(x+2.6,230,z,110,0);
                    l.addFreshEntity(cow);
                });
            } else if (idle && pose.equals("chant") && seen && !chant) {
                chant=true;
                time=0;
            } else if (chant && seen && !hand && time>=21) {
                hand=true;
                capture(mc,"chant_hand");
                int id=monk.getId();
                server.execute(() -> {
                    var l=server.overworld();
                    var m=l.getEntity(id);
                    if (m!=null) m.hurt(l.damageSources().magic(),1);
                });
            } else if (hand && !hurt && pose.equals("hurt")) {
                if (time<24) return;
                hurt=true;
                capture(mc,"hurt");
                time=0;
            } else if (!survival && hurt && time>45 && pose.equals("idle") && !seen) {
                survival=true;
                server.execute(() -> {
                    var p=server.getPlayerList().getPlayers().get(0);
                    p.setGameMode(GameType.SURVIVAL);
                    server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(2),"dg reload");
                });
            } else if (survival && mc.player.getHealth()<=10 && pose.equals("chant")) {
                System.out.println("DG_PREVIEW_OK idle chant hand hurt cleanup survival summoner HP="+mc.player.getHealth());
                mc.stop();
            }
        }
        if (time>900) mc.stop();
    }
    private static void capture(Minecraft mc,String name) {
        System.out.println("DG capture "+name);
        Screenshot.grab(mc.gameDirectory,name+".png",mc.getMainRenderTarget(),message -> {});
    }
}
