package com.galad.smoothanimations.command;

import com.galad.smoothanimations.api.SmoothAnimationsAPI;
import com.galad.smoothanimations.anim.AnimationRegistry;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.commands.SharedSuggestionProvider;

public final class AnimCommand {

    private AnimCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("smoothanimations")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("play")
                                .then(Commands.literal("server")
                                        .then(buildPlayArgs(false)))
                                .then(Commands.literal("client")
                                        .then(buildPlayArgs(true))))
                        .then(Commands.literal("stop")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> execStop(ctx,
                                                EntityArgument.getPlayer(ctx, "player"), 0))
                                        .then(Commands.argument("blend_out_ms", IntegerArgumentType.integer(0))
                                                .executes(ctx -> execStop(ctx,
                                                        EntityArgument.getPlayer(ctx, "player"),
                                                        IntegerArgumentType.getInteger(ctx, "blend_out_ms"))))))
                        .then(Commands.literal("list")
                                .executes(AnimCommand::execList))
                        .then(Commands.literal("reload")
                                .executes(AnimCommand::execReload))
        );
    }

    private static com.mojang.brigadier.builder.ArgumentBuilder<CommandSourceStack, ?>
    buildPlayArgs(boolean clientSide) {
        return Commands.argument("animation_id", StringArgumentType.string())
                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                        AnimationRegistry.INSTANCE.ids(), builder))
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> execPlay(ctx,
                                StringArgumentType.getString(ctx, "animation_id"),
                                EntityArgument.getPlayer(ctx, "player"),
                                false, 0, null, clientSide))
                        .then(Commands.argument("block_vanilla", BoolArgumentType.bool())
                                .executes(ctx -> execPlay(ctx,
                                        StringArgumentType.getString(ctx, "animation_id"),
                                        EntityArgument.getPlayer(ctx, "player"),
                                        BoolArgumentType.getBool(ctx, "block_vanilla"), 0, null, clientSide))
                                .then(Commands.argument("blend_in_ms", IntegerArgumentType.integer(0))
                                        .executes(ctx -> execPlay(ctx,
                                                StringArgumentType.getString(ctx, "animation_id"),
                                                EntityArgument.getPlayer(ctx, "player"),
                                                BoolArgumentType.getBool(ctx, "block_vanilla"),
                                                IntegerArgumentType.getInteger(ctx, "blend_in_ms"),
                                                null, clientSide))
                                        .then(Commands.argument("hold_at_tick", FloatArgumentType.floatArg(0f))
                                                .executes(ctx -> execPlay(ctx,
                                                        StringArgumentType.getString(ctx, "animation_id"),
                                                        EntityArgument.getPlayer(ctx, "player"),
                                                        BoolArgumentType.getBool(ctx, "block_vanilla"),
                                                        IntegerArgumentType.getInteger(ctx, "blend_in_ms"),
                                                        FloatArgumentType.getFloat(ctx, "hold_at_tick"),
                                                        clientSide))))));
    }

    private static int execPlay(
            CommandContext<CommandSourceStack> ctx,
            String animId, ServerPlayer player,
            boolean blockVanilla, int blendInMs, Float holdAtTick,
            boolean clientSide
    ) {
        SmoothAnimationsAPI.playGlobal(player, animId, blockVanilla, blendInMs, holdAtTick);

        String mode = clientSide ? "client-proxy" : "global";
        String extra = "";
        if (blockVanilla) extra += " [block-vanilla]";
        if (blendInMs > 0) extra += " [blend-in " + blendInMs + "ms]";
        if (holdAtTick != null) extra += " [hold @ tick " + holdAtTick + "]";

        final String suffix = extra;
        ctx.getSource().sendSuccess(
                () -> Component.literal("[SmoothAnim] ▶ Playing '" + animId + "' (" + mode + ") on "
                        + player.getName().getString() + suffix),
                false
        );
        return 1;
    }

    private static int execStop(
            CommandContext<CommandSourceStack> ctx, ServerPlayer player, int blendOutMs
    ) {
        SmoothAnimationsAPI.stopGlobal(player, blendOutMs);
        String msg = blendOutMs > 0
                ? "[SmoothAnim] ⏹ Blending out over " + blendOutMs + "ms for " + player.getName().getString()
                : "[SmoothAnim] ■ Stopped animation for " + player.getName().getString();
        ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
        return 1;
    }

    private static int execList(CommandContext<CommandSourceStack> ctx) {
        int count = com.galad.smoothanimations.anim.AnimationRegistry.INSTANCE.count();
        ctx.getSource().sendSuccess(
                () -> Component.literal("[SmoothAnim] " + count + " animation(s) loaded."), false);
        return 1;
    }

    private static int execReload(CommandContext<CommandSourceStack> ctx) {
        try {
            Class<?> clientSetup = Class.forName(
                    "com.galad.smoothanimations.client.ClientSetup");
            clientSetup.getMethod("reloadAnimations").invoke(null);
        } catch (ReflectiveOperationException | LinkageError ignored) {
        }
        ctx.getSource().sendSuccess(
                () -> Component.literal("[SmoothAnim] Reloading animation resources..."), false);
        return 1;
    }
}
