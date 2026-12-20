package io.github._2503602222.darkgathering.daisojo;

import io.github._2503602222.darkgathering.combat.ActionSnapshot;
import io.github._2503602222.darkgathering.registry.ModRegistries;
import io.github._2503602222.darkgathering.spirit.*;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegistryObject;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class Daisojo extends PathfinderMob implements Graduate {
    static ResourceLocation id(String path) { return new ResourceLocation("dark_gathering", path); }
    public static final RegistryObject<EntityType<Daisojo>> TYPE = ModRegistries.ENTITIES.register("daisojo",
        () -> EntityType.Builder.<Daisojo>of(Daisojo::new, MobCategory.MISC).noSummon().sized(2.6f,2.4f)
            .clientTrackingRange(10).build("dark_gathering:daisojo"));
    public static final RegistryObject<EntityType<BlackHand>> HAND = ModRegistries.ENTITIES.register("black_hand",
        () -> EntityType.Builder.<BlackHand>of(BlackHand::new, MobCategory.MISC).sized(.6f,2.1f)
            .noSave().noSummon().clientTrackingRange(10).updateInterval(2).build("dark_gathering:black_hand"));
    public static void attach(IEventBus bus) { Vessels.register(); bus.addListener(Daisojo::attributes); }
    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(TYPE.get(), Mob.createMobAttributes().add(Attributes.MAX_HEALTH,100)
            .add(Attributes.MOVEMENT_SPEED,0).add(Attributes.KNOCKBACK_RESISTANCE,1).build());
    }
    private static final EntityDataAccessor<CompoundTag> POSE = SynchedEntityData.defineId(Daisojo.class,EntityDataSerializers.COMPOUND_TAG);
    private static final ResourceLocation CHANT = id("chant"), HURT = id("hurt");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    final Recital combat=new Recital(this);
    @Override public void tick() {
        // Retire old unbound debug summons before they can fight outside the ledger.
        if(!level().isClientSide && projection==null){discard();return;}
        super.tick();
        if (level() instanceof net.minecraft.server.level.ServerLevel server) {
            if(projection!=null && !projection.update(this,server))return;
            if (isAlive() && !isRemoved() && !isNoAi()) combat.tick(server);
            else combat.reset();
        }
    }
    @Override public void onRemovedFromWorld() {
        if (!level().isClientSide) combat.unloaded();
        if(projection!=null)projection.detach(this);
        super.onRemovedFromWorld();
    }
    Projection projection;
    @Override public boolean shouldBeSaved(){return projection==null && super.shouldBeSaved();}
    @Override public boolean canChangeDimensions(){return projection==null && super.canChangeDimensions();}
    @Override public void die(DamageSource source){
        if(projection!=null && level() instanceof net.minecraft.server.level.ServerLevel l){
            projection.defeated(this,l);
            return;
        }
        super.die(source);
    }
    void visual(java.util.UUID spirit,long end,int duration){
        var data=entityData.get(POSE).copy();
        data.putUUID("Spirit",spirit);
        data.putLong("End",end);
        data.putInt("Span",duration);
        entityData.set(POSE,data);
    }
    public boolean projecting(){return entityData.get(POSE).getInt("Span")>0;}
    public float presence(float partial){
        var data=entityData.get(POSE);
        int span=data.getInt("Span");
        if(span==0)return 1;
        float t=net.minecraft.util.Mth.clamp(1-(data.getLong("End")-level().getGameTime()-partial)/Math.abs(span),0,1);
        return span<0?Projection.RETURN.opacity(t):net.minecraft.util.Mth.clamp((t-.32f)*1.55f,0,1);
    }
    private long sequence;
    private static final RawAnimation REST = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation SING = RawAnimation.begin().thenLoop("chant");
    private static final RawAnimation HIT = RawAnimation.begin().thenPlay("hurt");

    public Daisojo(EntityType<? extends Daisojo> type, Level level) {
        super(type,level);
        setPersistenceRequired();
        // Runs before saved attributes/health are deserialized.
        Rules.FILE.get().attributes().apply(this,true);
    }
    @Override public void onAddedToWorld() {
        super.onAddedToWorld();
        // Reconcile saved entities, including chunks unloaded at reload time, without healing.
        Rules.FILE.get().attributes().apply(this,false);
    }
    @Override public boolean isPushable() { return false; }
    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(POSE,new CompoundTag());
    }
    @Override public SpiritIdentity identity() { return new SpiritIdentity(entityData.get(POSE).hasUUID("Spirit")?entityData.get(POSE).getUUID("Spirit"):getUUID(),id("daisojo")); }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    void chanting(boolean active) {
        CompoundTag state = entityData.get(POSE);
        if (active == state.contains("chant")) return;
        CompoundTag next = state.copy();
        if (active) {
            next.putLong("chant",level().getGameTime());
            next.putLong("seq",++sequence);
        } else next.remove("chant");
        entityData.set(POSE,next);
    }
    @Override public boolean hurt(DamageSource src,float amount) {
        boolean applied = super.hurt(src,amount);
        if (applied && !level().isClientSide && isAlive()) {
            CompoundTag next = entityData.get(POSE).copy();
            next.putLong("hurt",level().getGameTime());
            next.putLong("reaction",++sequence);
            entityData.set(POSE,next);
        }
        return applied;
    }
    @Override public Optional<ActionSnapshot> currentAction() {
        var tag = entityData.get(POSE);
        if (tag.contains("hurt") && level().getGameTime()-tag.getLong("hurt")<16)
            return Optional.of(new ActionSnapshot(HURT,tag.getLong("reaction"),0,tag.getLong("hurt"),16));
        return tag.contains("chant") ? Optional.of(new ActionSnapshot(CHANT,tag.getLong("seq"),0,
            tag.getLong("chant"),Integer.MAX_VALUE)) : Optional.empty();
    }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar registry) {
        registry.add(new AnimationController<Daisojo>(this,"pose",0,state -> {
            var a = currentAction().orElse(null);
            return state.setAndContinue(a == null ? REST : a.action().equals(HURT) ? HIT : SING);
        }) {
            @Override protected double adjustTick(double tick) {
                double local = super.adjustTick(tick);
                var a = currentAction().orElse(null);
                if (a == null || getAnimationState()!=State.RUNNING) return local;
                double age = Math.max(0,level().getGameTime()-a.phaseStartTick()+tick-Math.floor(tick));
                if (getCurrentRawAnimation()==HIT && a.action().equals(HURT)) return Math.min(15.99,age);
                if (getCurrentRawAnimation()==SING && a.action().equals(CHANT)) return age%60;
                return local;
            }
        });
    }
}
