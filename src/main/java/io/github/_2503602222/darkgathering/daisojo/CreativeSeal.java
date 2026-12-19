package io.github._2503602222.darkgathering.daisojo;

import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

/** Creative screens keep their cursor client-side. Never accept this request in survival. */
record CreativeSeal(int index, ItemStack cursor) {
    private static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(
        Daisojo.id("creative_seal"),()->"1","1"::equals,"1"::equals);
    static void register(){
        CHANNEL.registerMessage(0,CreativeSeal.class,
            (m,b)->{b.writeVarInt(m.index);b.writeItem(m.cursor);},
            b->new CreativeSeal(b.readVarInt(),b.readItem()),(m,ctx)->{
                var c=ctx.get();
                var p=c.getSender();
                c.enqueueWork(()->{
                    if(p==null || !p.isCreative() || !p.isAlive() || p.containerMenu!=p.inventoryMenu ||
                       m.index<0 || m.index>=p.getInventory().getContainerSize() || m.cursor.getCount()!=1)return;
                    var inv=p.getInventory();
                    var here=inv.getItem(m.index);
                    boolean bear=here.is(Vessels.BEAR.get());
                    var result=Vessels.combine(p,bear?here:m.cursor,bear?m.cursor:here);
                    if(!result.isEmpty()){
                        inv.setItem(m.index,result);
                        p.inventoryMenu.broadcastChanges();
                    }else{
                        Vessels.msg(p,"无法收笼，请确认玩偶归属、释放进度及距离。");
                        p.connection.send(new ClientboundContainerSetSlotPacket(-1,0,-1,m.cursor));
                    }
                });
                c.setPacketHandled(true);
            },Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
    void send(){CHANNEL.sendToServer(this);}
}
