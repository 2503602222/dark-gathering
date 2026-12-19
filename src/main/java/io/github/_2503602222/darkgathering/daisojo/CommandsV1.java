package io.github._2503602222.darkgathering.daisojo;

import net.minecraft.commands.CommandSourceStack;
import io.github._2503602222.darkgathering.seal.ReleaseSettings;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import static net.minecraft.commands.Commands.*;

@Mod.EventBusSubscriber(modid="dark_gathering")
public final class CommandsV1 {
    @SubscribeEvent public static void start(ServerAboutToStartEvent e) {
        ReleaseSettings.FILE.reload(FMLPaths.CONFIGDIR.get(),true);
        Rules.FILE.reload(FMLPaths.CONFIGDIR.get(),true);
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent e) { Rules.FILE.reset(); ReleaseSettings.FILE.reset(); }
    @SubscribeEvent public static void register(RegisterCommandsEvent e) {
        e.getDispatcher().register(literal("dg").requires(s -> s.hasPermission(2))
            .then(literal("kit").executes(c->Vessels.kit(c.getSource().getPlayerOrException(),false)))
            .then(literal("replace_lost_doll").executes(c->Vessels.kit(c.getSource().getPlayerOrException(),true)))
            .then(literal("reload_release").executes(c->{
                boolean ok=ReleaseSettings.FILE.reload(FMLPaths.CONFIGDIR.get(),false);
                c.getSource().sendSuccess(()->Component.literal(ok?"释放配置已更新，下次释放生效。":"释放配置无效，保留原值。"),false);
                return ok?1:0;
            }))
            .then(literal("reload").executes(c -> {
                if (!Rules.FILE.reload(FMLPaths.CONFIGDIR.get(),false)) {
                    c.getSource().sendFailure(Component.literal("加载失败，保留原配置。请检查服务端日志。"));
                    return 0;
                }
                int updated=Rules.FILE.get().attributes().refresh(c.getSource().getServer(),Daisojo.class);
                c.getSource().sendSuccess(() -> Component.literal("配置 #"+Rules.FILE.version()+" 已加载。属性已更新 "+updated+" 位僧正，诵经和黑手在各自下一轮生效。"),true);
                return 1;
            }))
            .then(literal("status").executes(c -> nearest(c.getSource(),false)))
            .then(literal("reset").executes(c -> nearest(c.getSource(),true))));
    }
    private static int nearest(CommandSourceStack src,boolean reset) {
        var pos=src.getPosition();
        var target=src.getLevel().getEntitiesOfClass(Daisojo.class,new AABB(pos,pos).inflate(64),Daisojo::isAlive)
            .stream().min(java.util.Comparator.comparingDouble(m -> m.distanceToSqr(pos))).orElse(null);
        if (target==null) {
            src.sendFailure(Component.literal("附近没有僧正"));
            return 0;
        }
        if (reset) target.combat.reset();
        src.sendSuccess(() -> Component.literal("HP "+target.getHealth()+"/"+target.getMaxHealth()+" | "+target.combat.status()),false);
        return 1;
    }
}
