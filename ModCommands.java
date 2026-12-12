package com.abyssaltech.command;

import com.abyssaltech.config.ModConfig;
import com.abyssaltech.event.DeepOceanEvents;
import com.abyssaltech.worldgen.LairRingCalculator;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Debug commands (op level 2):
 *   /abyssaltech leviathan            spawn a peaceful visit near you
 *   /abyssaltech leviathan hostile    spawn a hostile one near you (you must be in water)
 *   /abyssaltech lair <ring>          print the lair position of a ring for this world's seed
 */
public final class ModCommands {

    private ModCommands() {
    }

    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("abyssaltech")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("leviathan")
                                .executes(ctx -> summon(ctx, false))
                                .then(Commands.literal("hostile").executes(ctx -> summon(ctx, true))))
                        .then(Commands.literal("lair")
                                .then(Commands.argument("ring", IntegerArgumentType.integer(1, 30))
                                        .executes(ModCommands::lair)))));
    }

    private static int summon(CommandContext<CommandSourceStack> ctx, boolean hostile) {
        try {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            boolean ok = DeepOceanEvents.spawnLeviathanNear(player.serverLevel(), player, hostile);
            ctx.getSource().sendSuccess(() -> Component.literal(ok
                    ? "Leviathan spawned (" + (hostile ? "hostile" : "peaceful") + ")"
                    : "No room for the Leviathan: you must be in a big body of water"), false);
            return ok ? 1 : 0;
        } catch (Exception e) {
            ctx.getSource().sendFailure(Component.literal("This command must be run by a player"));
            return 0;
        }
    }

    private static int lair(CommandContext<CommandSourceStack> ctx) {
        int ring = IntegerArgumentType.getInteger(ctx, "ring");
        ModConfig cfg = ModConfig.get();
        long seed = ctx.getSource().getServer().overworld().getSeed();
        LairRingCalculator.LairPos pos = LairRingCalculator.compute(
                seed, ring, cfg.ringBaseDistance, cfg.ringGrowth, cfg.ringMinGap);
        ctx.getSource().sendSuccess(() -> Component.literal(String.format(
                "Ring %d lair: x=%d z=%d (distance %.0f, %d digit(s) read: %d)",
                pos.ring(), pos.x(), pos.z(), pos.distance(), pos.digitsUsed(), pos.number())), false);
        return 1;
    }
}
