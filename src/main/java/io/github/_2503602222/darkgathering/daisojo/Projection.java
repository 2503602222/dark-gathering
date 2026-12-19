package io.github._2503602222.darkgathering.daisojo;

import io.github._2503602222.darkgathering.seal.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class Projection {
    static final ReturnEffect RETURN=new ReturnEffect(ReturnEffect.Style.HOSTILE,24,0x381747,ParticleTypes.SQUID_INK);
    private final Bindings.Entry entry;
    private final Doll anchor;
    private final long ready;
    private final int ticks;
    private Vec3 destination;
    private long finish;
    private boolean charging=true;

    private Projection(Bindings.Entry e,Doll doll,ServerLevel l){
        entry=e;anchor=doll;
        ticks=ReleaseSettings.FILE.get().duration(e.key.graduateType());
        ready=l.getGameTime()+ticks;
    }
    static boolean start(ServerLevel level,Player p,Bindings.Entry e,Doll doll){
        if(e.body()!=null)return false;
        var d=Daisojo.TYPE.get().create(level);
        float yaw=doll==null?p.getYRot()+180:doll.getYRot();
        Vec3 origin=doll==null?p.position():doll.position();
        Vec3 pos=origin.subtract(Vec3.directionFromRotation(0,yaw).scale(doll==null?3:2));
        d.moveTo(pos.x,pos.y,pos.z,yaw,0);
        d.setYBodyRot(yaw);
        d.setYHeadRot(yaw);
        if(!clear(level,d) || !e.begin(d.getUUID()))return false;
        d.projection=new Projection(e,doll,level);
        d.setInvulnerable(true);
        d.setNoGravity(true);
        d.visual(e.ref().spiritId(),d.projection.ready,d.projection.ticks);
        if(level.addFreshEntity(d)){
            if(doll==null)Bindings.of(level).renewHeld(e,d.getUUID());
            return true;
        }
        e.end(d.getUUID());
        return false;
    }
    private static boolean clear(ServerLevel l,Daisojo d){
        var box=d.getBoundingBox();
        return l.hasChunksAt(BlockPos.containing(box.minX,box.minY,box.minZ),BlockPos.containing(box.maxX,box.maxY,box.maxZ))
            && box.maxY<=l.getMaxBuildHeight() && box.minY>=l.getMinBuildHeight()
            && l.getWorldBorder().isWithinBounds(box) && l.noCollision(d,box)
            && l.getEntities(d,box,x->x instanceof net.minecraft.world.entity.LivingEntity && x.isAlive() && !x.isSpectator()).isEmpty()
            && !l.noCollision(d,box.move(0,-.8,0));
    }
    void detach(Daisojo d){entry.end(d.getUUID());}
    void recall(Daisojo d,Vec3 target){
        if(destination!=null)return;
        detach(d);
        d.combat.reset();
        d.setInvulnerable(true);
        d.setNoGravity(true);
        d.setDeltaMovement(Vec3.ZERO);
        destination=target;
        finish=d.level().getGameTime()+RETURN.ticks;
        d.visual(entry.ref().spiritId(),finish,-RETURN.ticks);
    }
    private Vec3 target(Player p,Daisojo d){
        return anchor!=null?anchor.position().add(0,.34,0):p==null?d.position():p.position().add(0,1.1,0);
    }
    void defeated(Daisojo d,ServerLevel l){
        recall(d,target(l.getPlayerByUUID(entry.key.playerId()),d));
        d.setHealth(d.getMaxHealth());
    }
    private boolean carries(Player p){
        var inv=p.getInventory();
        for(int i=0;i<inv.getContainerSize();i++){
            var s=inv.getItem(i);
            if(s.is(Vessels.BEAR.get()) && entry.ref().equals(Vessels.ref(s)))return true;
        }
        return entry.ref().equals(Vessels.ref(p.containerMenu.getCarried()));
    }
    boolean update(Daisojo d,ServerLevel l){
        long now=l.getGameTime();
        if(destination!=null){
            if(now>=finish)d.discard();
            else RETURN.emit(l,d.position().add(0,1,0),destination,1-(finish-now)/(float)RETURN.ticks);
            return false;
        }
        var p=l.getPlayerByUUID(entry.key.playerId());
        if(!d.getUUID().equals(entry.body()) || (anchor!=null && (anchor.isRemoved() || l.getEntity(anchor.getId())!=anchor)) ||
            (anchor==null && (p==null || !p.isAlive() || !carries(p)))){
            d.discard();return false;
        }
        if(!charging)return true;
        if(anchor==null && (!p.isUsingItem() || !entry.ref().equals(Vessels.ref(p.getUseItem())))){
            d.discard();return false;
        }
        if(now<ready){
            float t=1-(ready-now)/(float)ticks;
            var src=target(p,d);
            var v=src.lerp(d.position().add(0,1,0),t);
            l.sendParticles(ParticleTypes.SQUID_INK,v.x,v.y+.6*Math.sin(t*Math.PI),v.z,7,.17,.23,.17,.018);
            l.sendParticles(ParticleTypes.SMOKE,src.x,src.y,src.z,4,.18,.12,.18,.04);
            if(t<.3)l.sendParticles(ParticleTypes.ENCHANT,src.x,src.y,src.z,5,.36,.3,.36,.1);
            return false;
        }
        if(anchor==null)p.stopUsingItem();
        if(!clear(l,d)){d.discard();return false;}
        charging=false;
        d.setNoGravity(false);
        d.setInvulnerable(false);
        d.visual(entry.ref().spiritId(),0,0);
        return true;
    }
}
