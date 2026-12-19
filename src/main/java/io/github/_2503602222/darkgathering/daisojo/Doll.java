package io.github._2503602222.darkgathering.daisojo;

import io.github._2503602222.darkgathering.seal.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

public final class Doll extends Entity {
    private static final EntityDataAccessor<Integer> STATE=SynchedEntityData.defineId(Doll.class,EntityDataSerializers.INT);
    SealReference ref;
    public Doll(EntityType<? extends Doll> type,Level l){
        super(type,l);
        noPhysics=true;
        setInvulnerable(true);
        setNoGravity(true);
    }
    @Override protected void defineSynchedData(){entityData.define(STATE,0);}
    int state(){return entityData.get(STATE);}
    @Override public boolean isPickable(){return true;}
    @Override public boolean canChangeDimensions(){return false;}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
    @Override protected void readAdditionalSaveData(CompoundTag tag){ref=SealReference.read(tag.getCompound("Bond")).orElse(null);}
    @Override protected void addAdditionalSaveData(CompoundTag tag){if(ref!=null)tag.put("Bond",ref.toTag());}
    @Override public void tick(){
        super.tick();
        if(level() instanceof ServerLevel l){
            var e=Bindings.of(l).find(ref);
            if(e==null || !e.matches(Bindings.Form.GROUND,getUUID())){discard();return;}
            entityData.set(STATE,e.body()==null?0:l.getEntity(e.body()) instanceof Daisojo d && d.projecting()?1:2);
        }
    }
    @Override public InteractionResult interact(Player p,InteractionHand h){
        return Vessels.ground(p,h,this);
    }
}
