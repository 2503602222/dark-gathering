package io.github._2503602222.darkgathering.daisojo;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Transient visual only. One vanilla-sized data snapshot, never a damage source. */
public final class BlackHand extends Entity implements GeoEntity {
    private static final EntityDataAccessor<CompoundTag> CYCLE = SynchedEntityData.defineId(BlackHand.class,EntityDataSerializers.COMPOUND_TAG);
    private static final RawAnimation[] CLIPS = {RawAnimation.begin().thenPlayAndHold("extend"),
        RawAnimation.begin().thenPlayAndHold("grip"),RawAnimation.begin().thenPlayAndHold("retract")};
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public BlackHand(EntityType<? extends BlackHand> type,Level level) {
        super(type,level);
        noPhysics=true;
        setNoGravity(true);
    }
    @Override protected void defineSynchedData() { entityData.define(CYCLE,new CompoundTag()); }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    private double offsetX,offsetZ;

    void begin(Daisojo owner,LivingEntity target,int duration) {
        // Keep the palm outside the target's hitbox, curl fingertips back toward its flank.
        // Compute once so a moving target cannot rotate the hand around itself mid-grip.
        double dx=target.getX()-owner.getX(), dz=target.getZ()-owner.getZ();
        double dist=Math.hypot(dx,dz);
        double reach=Math.min(2.1, target.getBbWidth()*.5+.19);
        offsetX=dist<.001 ? reach : reach*dx/dist;
        offsetZ=dist<.001 ? 0 : reach*dz/dist;
        setYRot((float)Math.toDegrees(Math.atan2(offsetX,-offsetZ)));
        yRotO=getYRot();
        CompoundTag tag=new CompoundTag();
        tag.putLong("start",level().getGameTime());
        tag.putInt("duration",duration);
        tag.putInt("target",target.getId());
        entityData.set(CYCLE,tag);
        follow(target);
    }
    private void follow(Entity target) { setPos(target.getX()+offsetX,target.getY()-.22,target.getZ()+offsetZ); }
    double frame(double partial) {
        var tag=entityData.get(CYCLE);
        return Math.max(0,(level().getGameTime()-tag.getLong("start")+partial)*66/Math.max(1,tag.getInt("duration")));
    }
    @Override public void tick() {
        super.tick();
        if (!level().isClientSide) {
            var target=level().getEntity(entityData.get(CYCLE).getInt("target"));
            if (frame(0)>=66) discard();
            else if (target!=null && target.isAlive()) follow(target);
        }
    }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar registry) {
        registry.add(new AnimationController<BlackHand>(this,"grasp",0,state -> {
            double f=frame(0);
            return state.setAndContinue(CLIPS[f<20?0:f<42?1:2]);
        }) {
            @Override protected double adjustTick(double tick) {
                double local=super.adjustTick(tick);
                if (getAnimationState()!=State.RUNNING) return local;
                double f=frame(tick-Math.floor(tick));
                int i=getCurrentRawAnimation()==CLIPS[0]?0:getCurrentRawAnimation()==CLIPS[1]?1:2;
                return Math.max(0,Math.min(i==0?19.99:i==1?21.99:23.99,f-(i==0?0:i==1?20:42)));
            }
        });
    }
}
