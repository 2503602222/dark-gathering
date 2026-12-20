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
    private static boolean opening,spawned;
    private static int time,clock;
    private static volatile int stage;
    private static volatile boolean recitalHit;
    // Observe the lethal hit before mitigation, then keep this test client alive for cleanup.
    @SubscribeEvent public static void hit(net.minecraftforge.event.entity.living.LivingHurtEvent e){
        if(!spawned || !(e.getEntity() instanceof net.minecraft.server.level.ServerPlayer) ||
            !(e.getSource().getEntity() instanceof Daisojo))return;
        require(!e.getSource().getMsgId().endsWith("grasp"),"player targeted by grasp");
        if(e.getSource().getMsgId().endsWith("recital")){
            require(e.getAmount()>=e.getEntity().getHealth(),"nonlethal chant");
            e.setCanceled(true);
            recitalHit=true;
        }
    }
    private static java.util.UUID spirit, deployment;
    private static final net.minecraft.world.InteractionHand HAND=net.minecraft.world.InteractionHand.MAIN_HAND;
    private static void require(boolean ok,String error){
        if(!ok)throw new IllegalStateException("DG verification failed: "+error);
    }
    private static void use(net.minecraft.server.level.ServerPlayer p){
        var stack=p.getMainHandItem();
        p.gameMode.useItem(p,p.serverLevel(),stack,HAND);
    }
    private static void cage(net.minecraft.server.level.ServerPlayer p){
        var inv=p.getInventory();
        int i=inv.findSlotMatchingItem(new net.minecraft.world.item.ItemStack(Vessels.EMPTY.get()));
        for(int j=0;j<36;j++)if(inv.getItem(j).is(Vessels.EMPTY.get()))i=j;
        require(i>=0,"missing cage");
        var s=inv.getItem(i);
        inv.setItem(i,p.getMainHandItem());
        p.setItemInHand(HAND,s);
    }
    @SubscribeEvent public static void check(TickEvent.ClientTickEvent e) {
        if (!"1".equals(System.getenv("DG_CI_PREVIEW")) || !"true".equals(System.getenv("GITHUB_ACTIONS"))
                || e.phase!=TickEvent.Phase.END) return;
        Minecraft mc=Minecraft.getInstance();
        if(++clock%200==0)System.out.println("DG client tick "+clock+" screen="+mc.screen+" stage="+stage);
        if (!opening && mc.screen instanceof TitleScreen && mc.getOverlay()==null) {
            opening=true;
            mc.options.hideGui=false;
            mc.options.pauseOnLostFocus=false;
            mc.createWorldOpenFlows().createFreshLevel("DG-preview-"+System.currentTimeMillis(),
                new LevelSettings("DG preview",GameType.CREATIVE,false,Difficulty.NORMAL,true,new GameRules(),
                    WorldDataConfiguration.DEFAULT),new WorldOptions(71234L,false,false),WorldPresets::createNormalWorldDimensions);
            return;
        }
        var server=mc.getSingleplayerServer();
        if(stage==12 && mc.screen instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen gui){
            var inv=mc.player.getInventory();
            if(++time==8){
                var slots=gui.getMenu().slots;
                var cage=slots.stream().filter(s->s.container==inv && s.getItem().is(Vessels.EMPTY.get())).findFirst().orElseThrow();
                var bear=slots.stream().filter(s->s.container==inv && s.getItem().is(Vessels.BEAR.get())).findFirst().orElseThrow();
                gui.mouseClicked(gui.getGuiLeft()+cage.x+5,gui.getGuiTop()+cage.y+5,0);
                gui.mouseReleased(gui.getGuiLeft()+cage.x+5,gui.getGuiTop()+cage.y+5,0);
                require(gui.getMenu().getCarried().is(Vessels.EMPTY.get()),"creative pickup");
                require(CreativeClicks.handle(gui,bear),"creative dispatch");
            }
            if(time>26){
                require(gui.getMenu().getCarried().isEmpty() && mc.player.getMainHandItem().is(Vessels.FULL.get()),"creative sync");
                mc.player.closeContainer();
                stage=13;time=0;
            }
            return;
        }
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
                player.getInventory().clearContent();
                server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(2),"dg kit");
                require(player.getMainHandItem().is(Vessels.FULL.get()),"kit");
                stage=1;
            });
            return;
        }
        if(stage==6 || stage==8 || stage==11 || stage==14 || stage==17){
            boolean hold=mc.player.getMainHandItem().is(Vessels.BEAR.get()) &&
                mc.level.getEntitiesOfClass(Daisojo.class,mc.player.getBoundingBox().inflate(16)).stream().allMatch(Daisojo::projecting);
            mc.options.keyUse.setDown(hold);
        }
        time++;
        if(time>1500){mc.stop();return;}
        if(stage<=0 || time<(stage==5?10:25))return;
        var box=mc.player.getBoundingBox().inflate(16);
        var bodies=mc.level.getEntitiesOfClass(Daisojo.class,box);
        var dolls=mc.level.getEntitiesOfClass(Doll.class,box);
        if(stage==1) capture(mc,"sealed");
        if(stage==2){
            if(dolls.isEmpty())return;
            capture(mc,"bear");
        }
        if(stage==3){
            if(bodies.isEmpty())return;
            capture(mc,"release");
        }
        if(stage==4){
            if(bodies.isEmpty() || bodies.get(0).projecting())return;
            capture(mc,"active");
        }
        if(stage==5){
            if(time==10)capture(mc,"return");
            if(!bodies.isEmpty() || !dolls.isEmpty())return;
        }
        if(stage==6 && time==25)capture(mc,"held");
        if(stage==6 && (bodies.isEmpty() || bodies.get(0).projecting()))return;
        if(stage==7 && !bodies.isEmpty())return;
        if(stage==8 && (bodies.isEmpty() || bodies.get(0).projecting()))return;
        if(stage==9 && !bodies.isEmpty())return;
        if(stage==11){
            if(bodies.isEmpty() || bodies.get(0).projecting())return;
            time=0;stage=12;
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            return;
        }
        if(stage==14 && (bodies.isEmpty() || bodies.get(0).projecting()))return;
        if(stage==15 && !bodies.isEmpty())return;
        if(stage==17 && (bodies.isEmpty() || bodies.get(0).projecting()))return;
        if((stage==18 || stage==20) && time<45)return;
        if(stage==20 && !recitalHit)return;
        if(stage==21){
            if(!bodies.isEmpty())return;
            System.out.println("DG_PREVIEW_OK ground release cage extraction held defeat redeploy inventory return right-click creative-sync air drop-active pickup-active rethrow defeat traded-seal grasp-mob-only lethal-player-chant");
            mc.stop();return;
        }

        int step=stage;
        stage=0;time=0;
        server.execute(()->{
            var p=server.getPlayerList().getPlayers().get(0);
            var l=p.serverLevel();
            var area=p.getBoundingBox().inflate(16);
            System.out.println("DG step "+step);
            if(step==1){
                use(p);
                require(p.getMainHandItem().is(Vessels.BEAR.get()),"extract");
                var doll=Vessels.place(l,p,HAND,p.position().add(0,0,2.55));
                require(doll!=null,"place");
                p.connection.teleport(p.getX(),230,p.getZ(),0,18);
            }else if(step==2){
                var doll=l.getEntitiesOfClass(Doll.class,area).get(0);
                doll.interact(p,HAND);
                doll.interact(p,HAND);
                var list=l.getEntitiesOfClass(Daisojo.class,area);
                require(list.size()==1 && list.get(0).isInvulnerable() && list.get(0).projecting(),"double release");
                spirit=list.get(0).identity().spiritId();
                p.connection.teleport(p.getX(),230,p.getZ(),0,11);
            }else if(step==4){
                cage(p);
                l.getEntitiesOfClass(Doll.class,area).get(0).interact(p,HAND);
                require(p.getMainHandItem().is(Vessels.FULL.get()),"ground seal");
            }else if(step==5 || step==7){
                if(step==5)use(p);
                require(p.getMainHandItem().is(Vessels.BEAR.get()),"held release");
            }else if(step==6 || step==8){
                var d=l.getEntitiesOfClass(Daisojo.class,area).get(0);
                require(!d.isInvulnerable() && d.identity().spiritId().equals(spirit),"identity");
                if(step==6)d.hurt(l.damageSources().genericKill(),Float.MAX_VALUE);
                else {
                    p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,p.getMainHandItem());
                    p.setItemInHand(HAND,net.minecraft.world.item.ItemStack.EMPTY);
                    cage(p);
                    var other=net.minecraftforge.common.util.FakePlayerFactory.get(l,
                        new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"CarrierTwo"));
                    other.setPos(p.position());
                    var off=net.minecraft.world.InteractionHand.OFF_HAND;
                    other.setItemInHand(HAND,p.getMainHandItem());
                    other.setItemInHand(off,p.getOffhandItem());
                    p.setItemInHand(HAND,net.minecraft.world.item.ItemStack.EMPTY);
                    p.setItemInHand(off,net.minecraft.world.item.ItemStack.EMPTY);
                    var full=other.getMainHandItem().use(l,other,HAND).getObject();
                    require(full.is(Vessels.FULL.get()) && other.getOffhandItem().isEmpty(),"second player recovery");
                    other.setItemInHand(HAND,net.minecraft.world.item.ItemStack.EMPTY);
                    p.setItemInHand(HAND,full);
                }
            }
            if(step==9){
                use(p);
                var inv=p.getInventory();
                int empty=-1;
                for(int j=0;j<36;j++)if(inv.getItem(j).is(Vessels.EMPTY.get()))empty=j;
                require(empty>=0,"empty cage after second return");
                var menu=p.inventoryMenu;
                menu.clicked(empty<9?36+empty:empty,0,net.minecraft.world.inventory.ClickType.PICKUP,p);
                menu.clicked(36+inv.selected,1,net.minecraft.world.inventory.ClickType.PICKUP,p);
                require(menu.getCarried().isEmpty() && p.getMainHandItem().is(Vessels.FULL.get()) && inv.getItem(empty).isEmpty(),"cursor duplication");
            }
            if(step==10 || step==13){
                require(p.getMainHandItem().is(Vessels.FULL.get()),"creative cage server");
                use(p);
            }
            if(step==14){
                cage(p);
                use(p);
                require(p.getMainHandItem().is(Vessels.FULL.get()),"single hand recovery");
            }
            if(step==16)use(p);
            if(step==17){
                deployment=l.getEntitiesOfClass(Daisojo.class,area).get(0).getUUID();
                p.setGameMode(GameType.SURVIVAL);
                p.setInvulnerable(false);
                p.setHealth(20);
                ((Daisojo)l.getEntity(deployment)).hurt(l.damageSources().playerAttack(p),1);
                require(p.drop(false),"toss");
                var cow=EntityType.COW.create(l);
                cow.setNoAi(true);
                cow.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);
                cow.setHealth(100);
                cow.setPos(p.position().add(4,0,3));
                l.addFreshEntity(cow);
            }
            if(step>=18 && step<=20){
                var list=l.getEntitiesOfClass(Daisojo.class,area);
                require(list.size()==1 && list.get(0).getUUID().equals(deployment),"toss replaced or recalled body");
                var d=list.get(0);
                require(!d.isInvulnerable() && d.identity().spiritId().equals(spirit),"inactive after toss");
                if(step==19){
                    require(p.getMainHandItem().is(Vessels.BEAR.get()) && p.drop(false),"repeat toss");
                }else{
                    var drops=l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,area,
                        item->item.getItem().is(Vessels.BEAR.get()));
                    require(drops.size()==1,"doll missing");
                    if(step==18){
                        require(p.getHealth()==20,"black hand struck attacking player");
                        var cow=l.getEntitiesOfClass(net.minecraft.world.entity.animal.Cow.class,area).get(0);
                        require(cow.getHealth()<100,"black hand missed non-player");
                        cow.discard();
                        p.getFoodData().setFoodLevel(12);
                        p.setHealth(8);
                        require(d.currentAction().isPresent(),"no combat while dropped");
                        var drop=drops.get(0);
                        drop.setNoPickUpDelay();
                        drop.playerTouch(p);
                    }else d.hurt(l.damageSources().genericKill(),Float.MAX_VALUE);
                }
            }
            stage=step+1;
        });
    }
    private static void capture(Minecraft mc,String name) {
        System.out.println("DG capture "+name);
        Screenshot.grab(mc.gameDirectory,name+".png",mc.getMainRenderTarget(),message -> {});
    }
}
