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
    private static final RawAnimation STRIKE=RawAnimation.begin().thenPlayAndHold("grasp_v12");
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
        int duration=tag.getInt("duration");
        if (duration<2) return 0;
        // Pin contact to a whole server tick, even with odd or sub-second intervals.
        int impact=Rules.impactAt(duration);
        double age=Math.max(0,level().getGameTime()-tag.getLong("start")+partial);
        if (age<=impact) return age*Rules.GRIP_TICK/impact;
        return Rules.GRIP_TICK+(age-impact)*(Rules.STRIKE_TICKS-Rules.GRIP_TICK)/(duration-impact);
    }
    @Override public void tick() {
        super.tick();
        if (!level().isClientSide) {
            var target=level().getEntity(entityData.get(CYCLE).getInt("target"));
            if (frame(0)>=Rules.STRIKE_TICKS) discard();
            else if (target!=null && target.isAlive()) follow(target);
        }
    }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar registry) {
        registry.add(new AnimationController<BlackHand>(this,"grasp",0,
                state -> state.setAndContinue(STRIKE)) {
            @Override protected double adjustTick(double tick) {
                double local=super.adjustTick(tick);
                if (getAnimationState()!=State.RUNNING) return local;
                return Math.min(Rules.STRIKE_TICKS-.001,frame(tick-Math.floor(tick)));
            }
        });
    }
}
