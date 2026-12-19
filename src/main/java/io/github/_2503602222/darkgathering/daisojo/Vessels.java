package io.github._2503602222.darkgathering.daisojo;

import io.github._2503602222.darkgathering.registry.ModRegistries;
import io.github._2503602222.darkgathering.seal.*;
import io.github._2503602222.darkgathering.spirit.HoldingKey;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.registries.RegistryObject;
import static io.github._2503602222.darkgathering.seal.Bindings.Form.*;

public final class Vessels extends Item {
    public static final RegistryObject<Item> BEAR=ModRegistries.ITEMS.register("bear_doll",Vessels::new);
    public static final RegistryObject<Item> EMPTY=ModRegistries.ITEMS.register("empty_cage",Vessels::new);
    public static final RegistryObject<Item> FULL=ModRegistries.ITEMS.register("sealed_cage",Vessels::new);
    public static final RegistryObject<EntityType<Doll>> DOLL=ModRegistries.ENTITIES.register("bear_anchor",
        ()->EntityType.Builder.<Doll>of(Doll::new,MobCategory.MISC).sized(.65f,.64f).fireImmune().noSummon().build("dark_gathering:bear_anchor"));
    static void register(){CreativeSeal.register();}
    private Vessels(){super(new Properties().stacksTo(1).fireResistant());}
    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer){
        consumer.accept(new BearRenderer.Extension());
    }
    static ItemStack stack(Item item,Bindings.Entry e,long now){
        ItemStack s=new ItemStack(item);
        if(e!=null)s.getOrCreateTag().put("Bond",e.ref().toTag());
        if(now>=0)s.getOrCreateTag().putLong("Lid",now);
        return s;
    }
    static SealReference ref(ItemStack s){
        return s.getCount()==1 && s.hasTag()?SealReference.read(s.getTag().getCompound("Bond")).orElse(null):null;
    }
    static boolean owns(Player p,Bindings.Entry e){
        return e!=null && e.key.equals(new HoldingKey(p.getUUID(),Daisojo.id("daisojo"))) && !p.isSpectator() && p.isAlive();
    }
    static int kit(ServerPlayer p,boolean replace){
        Bindings b=Bindings.of(p.serverLevel());
        var key=new HoldingKey(p.getUUID(),Daisojo.id("daisojo"));
        var e=b.get(key);
        if(p.getInventory().getFreeSlot()<0 || (e!=null && (!replace || e.body()!=null))){
            msg(p,"需要空位，且不能重复领取或回收出战中的个体。");return 0;
        }
        if(e==null)e=b.issue(key);
        else b.move(e,CAGE,null);
        p.getInventory().add(stack(FULL.get(),e,-1));
        return 1;
    }
    static void msg(Player p,String message){p.displayClientMessage(Component.literal(message),true);}
    @Override public int getUseDuration(ItemStack s){return 72000;}
    @Override public UseAnim getUseAnimation(ItemStack s){return UseAnim.NONE;}
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player p,InteractionHand h){
        ItemStack s=p.getItemInHand(h);
        if(level instanceof ServerLevel l){
            var b=Bindings.of(l);
            var e=b.find(ref(s));
            if(s.is(EMPTY.get())){
                var other=p.getItemInHand(h==InteractionHand.MAIN_HAND?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND);
                ItemStack out=combine(p,other,s);
                if(out.isEmpty()){
                    // A single owner can have only one active bear. Never consume a resting doll implicitly.
                    var inv=p.getInventory();
                    for(int i=0;i<inv.getContainerSize();i++){
                        var candidate=inv.getItem(i);
                        if(!candidate.is(BEAR.get()))continue;
                        var bond=b.find(ref(candidate));
                        if(!owns(p,bond) || bond.body()==null)continue;
                        out=combine(p,candidate,s);
                        if(!out.isEmpty())break;
                    }
                }
                if(out.isEmpty()){
                    msg(p,"没有可回收的玩偶。请将出战玩偶留在背包内，并在僧正 32 格内使用空笼。");
                    return InteractionResultHolder.fail(s);
                }
                return InteractionResultHolder.consume(out);
            }
            if(!owns(p,e)){msg(p,"玩偶凭据失效或不属于你。");return InteractionResultHolder.fail(s);}
            if(s.is(FULL.get()) && e.form()==CAGE && p.getInventory().getFreeSlot()>=0){
                b.move(e,HAND,null);
                p.getInventory().add(stack(EMPTY.get(),null,l.getGameTime()));
                return InteractionResultHolder.consume(stack(BEAR.get(),e,-1));
            }
            if(s.is(BEAR.get()) && e.form()==HAND && e.body()==null && Projection.start(l,p,e,null)){
                s.getOrCreateTag().put("Bond",e.ref().toTag());
                s.getOrCreateTag().putInt("Stage",1);
                p.startUsingItem(h);
                return InteractionResultHolder.consume(s);
            }
            msg(p,"请检查背包空位、前方空间和玩偶状态。");
            return InteractionResultHolder.fail(s);
        }
        if(s.is(BEAR.get()) && s.hasTag() && s.getTag().getInt("Stage")==0)p.startUsingItem(h);
        return InteractionResultHolder.success(s);
    }
    @Override public void onUseTick(Level level,LivingEntity user,ItemStack stack,int remaining){
        if(level instanceof ServerLevel l && user instanceof Player player){
            var e=Bindings.of(l).find(ref(stack));
            if(!owns(player,e) || e.body()==null || !(l.getEntity(e.body()) instanceof Daisojo d) || !d.projecting())
                player.stopUsingItem();
        }
    }
    @Override public void inventoryTick(ItemStack s,Level level,Entity holder,int slot,boolean selected){
        if(level instanceof ServerLevel l && s.is(BEAR.get()) && s.hasTag()){
            var e=Bindings.of(l).find(ref(s));
            int stage=e==null || e.body()==null?0:l.getEntity(e.body()) instanceof Daisojo d && d.projecting()?1:2;
            if(stage!=s.getTag().getInt("Stage"))s.getTag().putInt("Stage",stage);
        }
    }
    @Override public InteractionResult useOn(UseOnContext ctx){
        Player p=ctx.getPlayer();
        if(p==null || this!=BEAR.get() || !p.isShiftKeyDown())return InteractionResult.PASS;
        if(ctx.getLevel() instanceof ServerLevel l){
            var pos=ctx.getClickedPos().relative(ctx.getClickedFace());
            if(!p.mayUseItemAt(pos,ctx.getClickedFace(),ctx.getItemInHand()))return InteractionResult.FAIL;
            return place(l,p,ctx.getHand(),Vec3.atBottomCenterOf(pos))==null?InteractionResult.FAIL:InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
    }
    public static Doll place(ServerLevel l,Player p,InteractionHand h,Vec3 pos){
        var s=p.getItemInHand(h);
        var b=Bindings.of(l);
        var e=b.find(ref(s));
        if(!s.is(BEAR.get()) || !owns(p,e) || e.form()!=HAND || e.body()!=null || p.level()!=l || p.distanceToSqr(pos)>36)return null;
        Doll doll=DOLL.get().create(l);
        doll.moveTo(pos.x,pos.y,pos.z,p.getYRot()+180,0);
        if(!l.noCollision(doll) || !l.getEntities(doll,doll.getBoundingBox()).isEmpty() ||
            !l.getWorldBorder().isWithinBounds(doll.getBoundingBox()) || !l.addFreshEntity(doll))return null;
        b.move(e,GROUND,doll.getUUID());
        doll.ref=e.ref();
        p.setItemInHand(h,ItemStack.EMPTY);
        return doll;
    }
    static InteractionResult ground(Player p,InteractionHand h,Doll doll){
        if(!(p.level() instanceof ServerLevel l))return InteractionResult.SUCCESS;
        var b=Bindings.of(l);
        var e=b.find(doll.ref);
        if(!owns(p,e) || !e.matches(GROUND,doll.getUUID()) || doll.level()!=l || p.distanceToSqr(doll)>36)return InteractionResult.FAIL;
        var s=p.getItemInHand(h);
        if(s.is(EMPTY.get()) && s.getCount()==1){
            if(!recall(l,e,doll.position().add(0,.32,0)))return InteractionResult.FAIL;
            b.move(e,CAGE,null);
            p.setItemInHand(h,stack(FULL.get(),e,l.getGameTime()));
            doll.discard();
        }else if(s.isEmpty() && e.body()==null){
            if(p.isShiftKeyDown()){
                b.move(e,HAND,null);
                p.setItemInHand(h,stack(BEAR.get(),e,-1));
                doll.discard();
            }else if(!Projection.start(l,p,e,doll)){
                msg(p,"玩偶后方需要一片空地。");return InteractionResult.FAIL;
            }
        }else return InteractionResult.PASS;
        return InteractionResult.CONSUME;
    }
    static boolean recall(ServerLevel l,Bindings.Entry e,Vec3 target){
        if(e.body()==null)return true;
        if(!(l.getEntity(e.body()) instanceof Daisojo d) || d.distanceToSqr(target)>32*32 || d.projecting())return false;
        d.projection.recall(d);
        return true;
    }
    static ItemStack combine(Player p,ItemStack bear,ItemStack cage){
        if(!(p.level() instanceof ServerLevel l) || !bear.is(BEAR.get()) || !cage.is(EMPTY.get()) || cage.getCount()!=1)return ItemStack.EMPTY;
        var b=Bindings.of(l);
        var e=b.find(ref(bear));
        if(!owns(p,e) || e.form()!=HAND || !recall(l,e,p.position().add(0,1,0)))return ItemStack.EMPTY;
        b.move(e,CAGE,null);
        bear.shrink(1);
        return stack(FULL.get(),e,l.getGameTime());
    }
    @Override public boolean overrideOtherStackedOnMe(ItemStack here,ItemStack cursor,Slot slot,ClickAction action,Player p,SlotAccess access){
        if(action!=ClickAction.SECONDARY || slot.container!=p.getInventory() || !slot.allowModification(p))return false;
        boolean bear=here.is(BEAR.get()) && cursor.is(EMPTY.get());
        if(!bear && !(here.is(EMPTY.get()) && cursor.is(BEAR.get())))return false;
        if(!p.level().isClientSide){
            ItemStack result=combine(p,bear?here:cursor,bear?cursor:here);
            if(!result.isEmpty()){slot.set(result);access.set(ItemStack.EMPTY);}
            else msg(p,"无法收笼，请检查归属、距离或释放进度。");
        }
        return true;
    }
}
