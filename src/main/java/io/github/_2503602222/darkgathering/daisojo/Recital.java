package io.github._2503602222.darkgathering.daisojo;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.AABB;
import java.util.*;
import io.github._2503602222.darkgathering.combat.SkillTargets;

/** One global chant and one independent volley clock, owned by the server-side graduate. */
final class Recital {
    static final SkillTargets CHANT_TARGETS=SkillTargets.DEFAULT, HAND_TARGETS=SkillTargets.EXCLUDE_PLAYERS;
    static final int VISUAL_LIMIT=32;
    private static final ResourceKey<DamageType> VOICE=ResourceKey.create(Registries.DAMAGE_TYPE,Daisojo.id("recital"));
    private static final ResourceKey<DamageType> GRASP=ResourceKey.create(Registries.DAMAGE_TYPE,Daisojo.id("grasp"));
    private final Daisojo self;
    private final List<BlackHand> visuals=new ArrayList<>();
    private final Set<UUID> locked=new HashSet<>();
    private Rules chant, wave;
    private long start,launch;
    private int chantVersion,waveVersion;
    private boolean struck;
    private int count, lastHits, pulses, executions;
    private long elapsed,scanNanos;
    private int visualOffset;
    Recital(Daisojo owner) { self=owner; }

    private void stopChant() {
        chant=null;
        elapsed=0;
        self.chanting(false);
    }
    private void clearWave() {
        for (var hand:visuals) if (!hand.isRemoved()) hand.discard();
        visuals.clear();
        locked.clear();
        wave=null;
    }
    // Section removal iterates live entity lists. Let transient hands expire on their own tick.
    void unloaded() { visuals.clear(); reset(); }
    void reset() {
        stopChant();
        clearWave();
        count=lastHits=pulses=executions=0;
    }
    int visualCount() { return (int)visuals.stream().filter(e -> !e.isRemoved()).count(); }
    long progress() { return elapsed; }
    String status() {
        return "ID "+self.getId()+" | 诵经 "+elapsed+" tick / 目标 "+count+
            " / 阈值 "+(chant==null?0:chant.threshold(elapsed))+" HP / 击杀 "+executions+
            " / Boss 命中 "+pulses+" / 黑手 "+visualCount()+" / 上次抓握命中 "+lastHits+
            " / 配置 当前#"+Rules.FILE.version()+" 诵经#"+(chant==null?"-":chantVersion)+
            " 黑手#"+(wave==null?"-":waveVersion)+" / 上次计算 "+scanNanos/1000+" μs";
    }

    void tick(ServerLevel level) {
        long begin=System.nanoTime();
        update(level,level.getGameTime(),Rules.FILE.get());
        scanNanos=System.nanoTime()-begin;
    }
    // Package visibility allows deterministic server tests at precise timeline boundaries.
    void update(ServerLevel level,long now,Rules current) {
        if (wave!=null && now-launch>=wave.interval()) clearWave();
        Rules c=chant==null?current:chant;
        Rules h=wave==null?current:wave;
        long age=wave==null?0:now-launch;
        if (wave!=null && age>=wave.duration() && !visuals.isEmpty()) {
            for (var v:visuals) if (!v.isRemoved()) v.discard();
            visuals.clear();
        }
        boolean launchNow=wave==null && h.handDamage()>0;
        boolean hit=wave!=null && !struck && age>=h.impact();
        boolean scanHands=launchNow || hit;
        double r=scanHands?Math.max(c.chantRadius(),h.handRadius()):c.chantRadius();
        double dy=scanHands?Math.max(c.verticalRange(),h.verticalRange()):c.verticalRange();
        var center=self.position();
        var bounds=new AABB(center,center).inflate(r+.001,dy+.001,r+.001);
        var nearby=level.getEntitiesOfClass(LivingEntity.class,bounds,e -> Targets.valid(self,e));
        List<LivingEntity> casts=launchNow?new ArrayList<>():Collections.emptyList();
        count=0;
        elapsed=chant==null?0:now-start;
        double threshold=c.threshold(elapsed),percent=c.pulse(elapsed);
        if (hit) { struck=true; lastHits=0; }
        for (var e:nearby) {
            if (!self.isAlive() || self.isRemoved()) break;
            boolean inside=CHANT_TARGETS.allows(e) && Targets.within(self,e,c.chantRadius(),c.verticalRange());
            if (inside && (threshold>0 || percent>0)) {
                if (Targets.boss(e,c)) {
                    if (percent>0 && damage(e,VOICE,(float)(e.getMaxHealth()*percent/100))) pulses++;
                } else if (e.getHealth()<=threshold) {
                    // Normal Forge hurt path, with a lethal amount including absorption.
                    if (damage(e,VOICE,Math.max(1,e.getHealth()+e.getAbsorptionAmount()+1)) && !e.isAlive()) executions++;
                }
            }
            if (!e.isAlive() || e.isRemoved()) continue;
            if (scanHands && HAND_TARGETS.allows(e) && Targets.within(self,e,h.handRadius(),h.verticalRange())) {
                if (hit && locked.contains(e.getUUID()) &&
                    GraspImpulse.withoutKnockback(e,() -> damage(e,GRASP,(float)h.handDamage()))) lastHits++;
                if (launchNow) casts.add(e);
            }
            if (inside && e.isAlive() && !e.isRemoved()) count++;
        }
        if (!self.isAlive() || self.isRemoved()) { reset(); return; }
        if (count==0) {
            if (chant!=null) stopChant();
        } else if (chant==null) {
            chant=c;
            start=now;
            chantVersion=Rules.FILE.version();
            self.chanting(true);
        }
        if (hit) locked.clear();
        if (!casts.isEmpty()) {
            wave=h;
            waveVersion=Rules.FILE.version();
            launch=now;
            struck=false;
            for (var e:casts) locked.add(e.getUUID());
            int n=Math.min(VISUAL_LIMIT,casts.size());
            for (int i=0;i<n;i++) {
                var e=casts.get((visualOffset+i)%casts.size());
                var hand=Daisojo.HAND.get().create(level);
                if (hand==null) continue;
                hand.begin(self,e,h.duration());
                if (level.addFreshEntity(hand)) visuals.add(hand);
            }
            visualOffset=(visualOffset+n)%casts.size();
        }
    }

    private boolean damage(LivingEntity e,ResourceKey<DamageType> type,float amount) {
        var holder=self.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type);
        var source=new DamageSource(holder,self);
        if (e instanceof EnderDragon dragon) return dragon.hurt(dragon.head,source,amount);
        return e.hurt(source,amount);
    }
}
