package io.github._2503602222.darkgathering.daisojo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="dark_gathering",value=Dist.CLIENT)
public final class CreativeClicks {
    @SubscribeEvent public static void click(ScreenEvent.MouseButtonPressed.Pre event){
        if(event.getButton()!=1 || !(event.getScreen() instanceof CreativeModeInventoryScreen screen))return;
        if(handle(screen,screen.getSlotUnderMouse()))event.setCanceled(true);
    }
    public static boolean handle(CreativeModeInventoryScreen screen,net.minecraft.world.inventory.Slot slot){
        var p=Minecraft.getInstance().player;
        if(p==null || !p.isCreative() || slot==null || slot.container!=p.getInventory())return false;
        // Creative's inventory tab wraps inventoryMenu slots; resolve by actual stack identity.
        var here=slot.getItem();
        var cursor=screen.getMenu().getCarried();
        if(!(here.is(Vessels.BEAR.get()) && cursor.is(Vessels.EMPTY.get()) ||
             here.is(Vessels.EMPTY.get()) && cursor.is(Vessels.BEAR.get())))return false;
        for(int i=0;i<p.getInventory().getContainerSize();i++){
            if(p.getInventory().getItem(i)!=here)continue;
            screen.getMenu().setCarried(ItemStack.EMPTY);
            new CreativeSeal(i,cursor.copy()).send();
            return true;
        }
        return false;
    }
}
