package io.github._2503602222.darkgathering.devtest;

import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import io.github._2503602222.darkgathering.devtest.entity.Relay;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;

final class RelayCommands {
    static void register(RegisterCommandsEvent event) {
        var target = Commands.argument("target", EntityArgument.entity());
        for (String op : new String[]{"status", "signal", "stop", "roam", "stay", "come"}) {
            var command = Commands.literal(op);
            com.mojang.brigadier.Command<net.minecraft.commands.CommandSourceStack> run = ctx -> {
                if (!(EntityArgument.getEntity(ctx, "target") instanceof Relay relay))
                    throw new SimpleCommandExceptionType(Component.literal("Expected a Relay")).create();
                switch (op) {
                    case "signal" -> relay.signal();
                    case "stop" -> {
                        if (!relay.interrupt(LongArgumentType.getLong(ctx, "sequence"))) {
                            ctx.getSource().sendFailure(Component.literal("Stale sequence or idle"));
                            return 0;
                        }
                    }
                    case "stay", "roam" -> relay.setRoaming(op.equals("roam"));
                    case "come" -> {
                        relay.setRoaming(false);
                        var pos = ctx.getSource().getPosition();
                        relay.getNavigation().moveTo(pos.x, pos.y, pos.z, 1.0);
                    }
                }
                String pose = relay.currentAction().map(a -> "signal phase=" + a.phase() + " tick="
                        + (relay.level().getGameTime() - a.phaseStartTick()) + "/" + a.durationTicks())
                        .orElse(relay.walking() ? "walk" : "idle");
                ctx.getSource().sendSuccess(() -> Component.literal(pose + " seq=" + relay.sequence()), false);
                return 1;
            };
            if (op.equals("stop")) command.then(Commands.argument("sequence", LongArgumentType.longArg(1)).executes(run));
            else command.executes(run);
            target.then(command);
        }
        event.getDispatcher().register(Commands.literal("relay").requires(s -> s.hasPermission(2)).then(target));
    }
}
