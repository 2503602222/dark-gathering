package io.github._2503602222.darkgathering.devtest.entity;

import io.github._2503602222.darkgathering.combat.ActionSnapshot;
import io.github._2503602222.darkgathering.devtest.DarkGatheringDev;
import io.github._2503602222.darkgathering.spirit.Graduate;
import io.github._2503602222.darkgathering.spirit.SpiritIdentity;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class Relay extends PathfinderMob implements Graduate {
    private static final ResourceLocation TYPE = new ResourceLocation(DarkGatheringDev.ID, "relay");
    private static final ResourceLocation SIGNAL = new ResourceLocation(DarkGatheringDev.ID, "signal");
    public static final int DURATION = 60;
    private static final EntityDataAccessor<CompoundTag> ACTION =
            SynchedEntityData.defineId(Relay.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Boolean> WALKING =
            SynchedEntityData.defineId(Relay.class, EntityDataSerializers.BOOLEAN);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int stillTicks;
    private boolean roam;

    public Relay(EntityType<? extends Relay> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ACTION, new CompoundTag());
        entityData.define(WALKING, false);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(1, new WaterAvoidingRandomStrollGoal(this, 1.0) {
            @Override public boolean canUse() { return roam && super.canUse(); }
            @Override public boolean canContinueToUse() { return roam && super.canContinueToUse(); }
        });
    }

    @Override public SpiritIdentity identity() { return new SpiritIdentity(getUUID(), TYPE); }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar registry) {
        registry.add(new RelayController(this));
    }

    public boolean walking() { return entityData.get(WALKING); }
    public long sequence() { return entityData.get(ACTION).getLong("seq"); }

    @Override public Optional<ActionSnapshot> currentAction() {
        CompoundTag state = entityData.get(ACTION);
        if (!state.contains("start")) return Optional.empty();
        return Optional.of(new ActionSnapshot(SIGNAL, sequence(), 0, state.getLong("start"), DURATION));
    }

    public void signal() {
        if (level().isClientSide) return;
        CompoundTag next = new CompoundTag();
        next.putLong("seq", sequence() + 1);
        next.putLong("start", level().getGameTime());
        entityData.set(ACTION, next);
    }

    public boolean interrupt(long expected) {
        if (level().isClientSide || expected != sequence() || currentAction().isEmpty()) return false;
        CompoundTag stopped = new CompoundTag();
        stopped.putLong("seq", expected);
        entityData.set(ACTION, stopped);
        return true;
    }

    public void setRoaming(boolean enabled) {
        if (level().isClientSide) return;
        roam = enabled;
        getNavigation().stop();
    }

    @Override public void tick() {
        double x = getX(), z = getZ();
        super.tick();
        if (level().isClientSide) return;
        currentAction().ifPresent(a -> {
            if (!a.contains(level().getGameTime())) interrupt(a.sequence());
        });
        // Higher threshold for starting than continuing; debounce a short navigation pause.
        double speed = Math.hypot(getX() - x, getZ() - z);
        if (speed > (walking() ? 0.008 : 0.025)) {
            stillTicks = 0;
            entityData.set(WALKING, true);
        } else if (walking() && ++stillTicks >= 4) {
            entityData.set(WALKING, false);
        }
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("RelayAction", entityData.get(ACTION).copy());
        tag.putBoolean("RelayRoam", roam);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        CompoundTag saved = tag.getCompound("RelayAction").copy();
        long start = saved.getLong("start");
        if (start < 0 || start > level().getGameTime() || level().getGameTime() - start >= DURATION)
            saved.remove("start");
        entityData.set(ACTION, saved);
        roam = tag.getBoolean("RelayRoam");
    }
}
