package io.github._2503602222.darkgathering.daisojo;

import io.github._2503602222.darkgathering.seal.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

final class Projection {
    static final ReturnEffect RETURN=new ReturnEffect(ReturnEffect.Style.HOSTILE,24,0x381747,ParticleTypes.SQUID_INK);
    private final Bindings.Entry entry;
    private final Doll anchor;
    private final long ready;
    private final int ticks;
    private boolean returning;
    private int missingTicks;
    // Tracking hint only. Never persisted or used as permission to operate a vessel.
    private java.util.UUID lastCarrier;
    private long finish;
    private boolean charging=true;

    Projection(Bindings.Entry e,Doll doll,ServerLevel l){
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
        d.projection.lastCarrier=p.getUUID();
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
    void recall(Daisojo d){
        if(returning)return;
        detach(d);
        d.combat.reset();
        d.setInvulnerable(true);
        d.setNoGravity(true);
        d.setDeltaMovement(Vec3.ZERO);
        returning=true;
        finish=d.level().getGameTime()+RETURN.ticks;
        d.visual(entry.ref().spiritId(),finish,-RETURN.ticks);
    }
    private Vec3 target(Player p,Daisojo d){
        return anchor!=null?anchor.position().add(0,.34,0):p==null?d.position():p.position().add(0,1.1,0);
    }
    void defeated(Daisojo d,ServerLevel l){
        recall(d);
        d.setHealth(d.getMaxHealth());
    }
    Vec3 returnTarget(Player p,Daisojo d){
        if(entry.form()==Bindings.Form.GROUND && anchor!=null && !anchor.isRemoved())
            return anchor.position().add(0,.34,0);
        ItemEntity dropped=liveDrop((ServerLevel)d.level());
        if(dropped!=null)return dropped.position().add(0,.2,0);
        return p==null?d.position():p.position().add(0,p.getBbHeight()*.58,0);
    }
    private ItemEntity liveDrop(ServerLevel level){
        var id=entry.dropped();
        if(id==null || !(level.getEntity(id) instanceof ItemEntity item) || !item.isAlive())return null;
        var stack=item.getItem();
        return entry.ref().equals(Vessels.ref(stack)) &&
            (stack.is(Vessels.BEAR.get()) || stack.is(Vessels.FULL.get())) ? item : null;
    }
    private boolean matches(net.minecraft.world.item.ItemStack s){
        return (s.is(Vessels.BEAR.get()) || s.is(Vessels.FULL.get())) && entry.ref().equals(Vessels.ref(s));
    }
    private boolean carries(Player p){
        var inv=p.getInventory();
        for(int i=0;i<inv.getContainerSize();i++){
            var s=inv.getItem(i);
            if(matches(s))return true;
        }
        return matches(p.containerMenu.getCarried());
    }
    boolean update(Daisojo d,ServerLevel l){
        long now=l.getGameTime();
        Player p=lastCarrier==null?null:l.getPlayerByUUID(lastCarrier);
        boolean held=false;
        if(anchor==null || returning){
            held=p!=null && carries(p);
            if(!held && (!charging || returning)){
                for(Player next:l.players()){
                    if(next!=p && carries(next)){
                        lastCarrier=next.getUUID();
                        p=next;
                        held=true;
                        break;
                    }
                }
            }
        }
        if(returning){
            if(now>=finish)d.discard();
            else RETURN.emit(l,d.position().add(0,1,0),returnTarget(p,d),1-(finish-now-1)/(float)RETURN.ticks);
            return false;
        }
        if(!d.getUUID().equals(entry.body()) || (anchor!=null && (anchor.isRemoved() || l.getEntity(anchor.getId())!=anchor))){
            d.discard();return false;
        }
        if(anchor==null && !held){
            // Throwing a released doll changes its location, never its deployment.
            ItemEntity item=liveDrop(l);
            if(!charging && item!=null && item.getItem().is(Vessels.BEAR.get())){
                missingTicks=0;
                return true;
            }
            if(p==null){d.discard();return false;}
            // A creative cursor is not present in the server's inventory menu.
            if(!charging && entry.dropped()==null && ++missingTicks<=(p.isCreative()?600:2) && p.isAlive())return true;
            recall(d);
            return false;
        }
        missingTicks=0;
        if(anchor==null && entry.dropped()!=null && liveDrop(l)==null)entry.dropped(null);
        if(!charging)return true;
        if(anchor==null && (!p.isUsingItem() || !entry.ref().equals(Vessels.ref(p.getUseItem())))){
            d.discard();return false;
        }
        if(now<ready){
            float t=1-(ready-now)/(float)ticks;
            var src=target(p,d);
            var v=src.lerp(d.position().add(0,1,0),t);
            l.sendParticles(ParticleTypes.SQUID_INK,v.x,v.y+.6*Math.sin(t*Math.PI),v.z,3,.25,.21,.25,.018);
            l.sendParticles(ParticleTypes.SMOKE,src.x,src.y,src.z,2,.31,.12,.31,.04);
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
