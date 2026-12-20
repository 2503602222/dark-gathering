package io.github._2503602222.darkgathering.daisojo;

import com.mojang.authlib.GameProfile;
import io.github._2503602222.darkgathering.seal.*;
import io.github._2503602222.darkgathering.spirit.HoldingKey;
import java.util.UUID;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.*;

@GameTestHolder("dark_gathering")
@PrefixGameTestTemplate(false)
public final class SealChecks {
    @GameTest(template="platform")
    public static void persistence(GameTestHelper t){
        var l=t.getLevel();
        var b=Bindings.of(l);
        var k=new HoldingKey(Daisojo.id("test_persistence"));
        var e=b.issue(k);
        var r=e.ref();
        var id=UUID.randomUUID();
        t.assertTrue(b.issue(k)==null && b.isCurrent(r),"duplicate issue");
        b.move(e,Bindings.Form.HAND,null);
        t.assertTrue(!b.isCurrent(r) && e.begin(id) && !e.begin(UUID.randomUUID()),"copied seal");
        e.end(UUID.randomUUID());
        t.assertTrue(id.equals(e.body()),"foreign detach");
        var loaded=Bindings.load(b.save(new CompoundTag()));
        t.assertTrue(loaded.isCurrent(e.ref()) && loaded.occupant(k).orElseThrow().spiritId().equals(r.spiritId()),"reload");
        var nether=l.getServer().getLevel(Level.NETHER);
        t.assertTrue(nether!=null && Bindings.of(nether).get(k)==e,"cross-dimensional duplicate");
        e.end(id);
        for(int i=0;i<20;i++){
            t.assertTrue(e.begin(UUID.randomUUID()),"redeploy");
            e.end(e.body());
            b.move(e,Bindings.Form.CAGE,null);
            b.move(e,Bindings.Form.HAND,null);
        }
        t.assertTrue(e.ref().containerId().equals(r.containerId()),"changed doll");
        t.succeed();
    }

    @GameTest(template="platform")
    public static void inventoryAndGround(GameTestHelper t){
        var l=t.getLevel();
        var a=FakePlayerFactory.get(l,new GameProfile(UUID.randomUUID(),"SealOwner"));
        var other=FakePlayerFactory.get(l,new GameProfile(UUID.randomUUID(),"OtherOwner"));
        var b=Bindings.of(l);
        var e=b.issue(new HoldingKey(Daisojo.id("daisojo")));
        b.move(e,Bindings.Form.HAND,null);
        var bear=Vessels.stack(Vessels.BEAR.get(),e,-1);
        var cage=new ItemStack(Vessels.EMPTY.get());
        var copy=bear.copy();
        t.assertTrue(b.issue(new HoldingKey(Daisojo.id("daisojo")))==null,"second player duplicate");
        var full=Vessels.combine(other,bear,cage);
        t.assertTrue(!full.isEmpty() && bear.isEmpty() && Vessels.combine(a,copy,cage).isEmpty(),"double cage");
        b.move(e,Bindings.Form.HAND,null);
        var pos=net.minecraft.world.phys.Vec3.atBottomCenterOf(t.absolutePos(new net.minecraft.core.BlockPos(0,4,0)));
        a.setPos(pos.add(0,0,-2));
        other.setPos(a.position());
        var h=InteractionHand.MAIN_HAND;
        a.setItemInHand(h,Vessels.stack(Vessels.BEAR.get(),e,-1));
        var doll=Vessels.place(l,a,h,pos);
        t.assertTrue(doll!=null && a.getItemInHand(h).isEmpty(),"placement");
        CompoundTag nbt=doll.saveWithoutId(new CompoundTag());
        doll.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        var restored=Vessels.DOLL.get().create(l);
        restored.load(nbt);
        t.assertTrue(l.addFreshEntity(restored) && restored.ref.equals(e.ref()),"anchor reload");
        other.setItemInHand(h,cage);
        restored.interact(other,h);
        t.assertTrue(restored.isRemoved() && other.getItemInHand(h).is(Vessels.FULL.get()),"other player ground recovery");
        t.assertTrue(Vessels.ref(other.getItemInHand(h)).spiritId().equals(e.ref().spiritId()),"different identity");
        t.succeed();
    }

    @GameTest(template="platform")
    public static void movingEndpoint(GameTestHelper t){
        var l=t.getLevel();
        var p=FakePlayerFactory.get(l,new GameProfile(UUID.randomUUID(),"FollowOwner"));
        var b=Bindings.of(l);
        var e=b.issue(new HoldingKey(Daisojo.id("test_endpoint")));
        var anchor=Vessels.DOLL.get().create(l);
        var monk=Daisojo.TYPE.get().create(l);
        var pos=net.minecraft.world.phys.Vec3.atBottomCenterOf(t.absolutePos(new net.minecraft.core.BlockPos(0,4,0)));
        anchor.setPos(pos);
        b.move(e,Bindings.Form.GROUND,anchor.getUUID());
        var effect=new Projection(e,anchor,l);
        p.setPos(pos.add(2,0,0));
        t.assertTrue(effect.returnTarget(p,monk).x==pos.x,"ground death");
        b.move(e,Bindings.Form.CAGE,null);
        t.assertTrue(effect.returnTarget(p,monk).x==p.getX(),"cage still targets anchor");
        p.setPos(pos.add(4,0,0));
        t.assertTrue(effect.returnTarget(p,monk).x==p.getX(),"stale player position");
        b.move(e,Bindings.Form.HAND,null);
        var drop=new net.minecraft.world.entity.item.ItemEntity(l,pos.x,pos.y,pos.z,Vessels.stack(Vessels.BEAR.get(),e,-1));
        l.addFreshEntity(drop);
        drop.setPos(pos.add(1,0,0));
        t.assertTrue(effect.returnTarget(p,monk).x==drop.getX(),"toss not tracked");
        drop.setPos(pos.add(2,0,0));
        t.assertTrue(effect.returnTarget(p,monk).x==drop.getX(),"stale drop");
        drop.discard();
        t.assertTrue(effect.returnTarget(p,monk).x==p.getX(),"pickup");
        t.succeed();
    }

    @GameTest(template="platform")
    public static void legacySlots(GameTestHelper t){
        var old=new Bindings();
        var key=new HoldingKey(Daisojo.id("daisojo"));
        var e=old.issue(key);
        old.move(e,Bindings.Form.HAND,null);
        var nbt=old.save(new CompoundTag());
        nbt.remove("Version");
        var slots=nbt.getList("Slots",10);
        slots.getCompound(0).putUUID("Owner",UUID.randomUUID());
        var single=Bindings.load(nbt);
        t.assertTrue(single.isCurrent(e.ref()) && single.get(key).form()==Bindings.Form.HAND,"old save changed");
        var other=slots.getCompound(0).copy();
        other.putUUID("Owner",UUID.randomUUID());
        other.putUUID("spirit",UUID.randomUUID());
        other.putUUID("container",UUID.randomUUID());
        other.putUUID("credential",UUID.randomUUID());
        other.putLong("epoch",0);
        slots.add(0,other);
        var merged=Bindings.load(nbt);
        var saved=merged.save(new CompoundTag());
        t.assertTrue(saved.getList("Slots",10).size()==1 && !saved.getList("Slots",10).getCompound(0).contains("Owner"),"owner retained");
        t.assertTrue(saved.getList("ArchivedSlots",10).getCompound(0).equals(other),"legacy loss");
        var again=Bindings.load(saved);
        t.assertTrue(again.isCurrent(e.ref()) && !again.isCurrent(SealReference.read(other).orElseThrow()) && again.issue(key)==null,"duplicate after reload");
        t.succeed();
    }
}
