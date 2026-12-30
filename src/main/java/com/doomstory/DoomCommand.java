package com.doomstory;

import com.doomstory.net.Net;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DoomStory.MODID)
public class DoomCommand {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("doom")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("build").executes(c -> build(c.getSource())))
                .then(Commands.literal("save").executes(c -> save(c.getSource())))
                .then(Commands.literal("play").executes(c -> scene(c.getSource(), 1, true)))
                .then(Commands.literal("scene")
                        .then(Commands.argument("number", IntegerArgumentType.integer(1, Script.SCENES.length))
                                .executes(c -> scene(c.getSource(), IntegerArgumentType.getInteger(c, "number"), false))))
                .then(Commands.literal("next").executes(c -> scene(c.getSource(), Director.lastScene + 1, false)))
                .then(Commands.literal("reset").executes(c -> {
                    Director.reset(c.getSource().getPlayerOrException());
                    return say(c.getSource(), "Set reset ho gaya.");
                }))
                .then(Commands.literal("done").executes(c -> done(c.getSource())))
                .then(Commands.literal("tnt").executes(c -> tnt(c.getSource())))
                .then(Commands.literal("statue").then(Commands.literal("clear").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    House.Data d = House.data(p.serverLevel());
                    if (d.origin == null) return fail(c.getSource(), "Pehle /doom build chalao.");
                    House.clearStatue(p.serverLevel(), d);
                    return say(c.getSource(), "Statue ki jagah khali ho gayi.");
                })))
                .then(Commands.literal("tp")
                        .then(Commands.literal("mahal").executes(c -> tp(c.getSource(), true)))
                        .then(Commands.literal("ghar").executes(c -> tp(c.getSource(), false))))
                .then(Commands.literal("mysubtitles")
                        .then(Commands.argument("on", BoolArgumentType.bool()).executes(c -> {
                            Director.mySubtitles = BoolArgumentType.getBool(c, "on");
                            return say(c.getSource(), "Aap ke subtitles: " + (Director.mySubtitles ? "on" : "off"));
                        })))
                .then(Commands.literal("camera")
                        .then(Commands.argument("on", BoolArgumentType.bool()).executes(c -> {
                            Net.camera(c.getSource().getPlayerOrException(), BoolArgumentType.getBool(c, "on"));
                            return 1;
                        }))));
    }

    private static int say(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int fail(CommandSourceStack source, String text) {
        source.sendFailure(Component.literal(text));
        return 0;
    }

    private static int build(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Director.reset(player);
        // The house goes north of you; castle and statue go to its east
        BlockPos origin = player.blockPosition().offset(-8, -1, -14);
        House.Data data = House.data(player.serverLevel());
        data.origin = origin;
        data.dirty = false;
        House.build(player.serverLevel(), data);
        data.complete = true;
        data.setDirty();
        Director.giveDirt(player);
        return say(source, "Ghar aur mahal ban gaye. Ab: /doom play  ya  /doom scene 1");
    }

    private static int save(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        House.Data data = House.data(player.serverLevel());
        if (data.origin == null || !data.complete) return fail(source, "Pehle /doom build chalao.");
        if (Director.isRunning() || data.dirty) return fail(source, "Pehle /doom reset, phir apni tabdeeli karke save karo.");
        return House.save(player.serverLevel(), data)
                ? say(source, "Set save ho gaya.")
                : fail(source, "Save nahi ho saka, latest.log dekho.");
    }

    private static int done(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        House.Data data = House.data(player.serverLevel());
        if (data.origin == null || !data.complete) return fail(source, "Pehle /doom build chalao.");
        String error = Director.done(player);
        return error == null ? 1 : fail(source, error);
    }

    private static int tnt(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        House.Data data = House.data(player.serverLevel());
        if (data.origin == null || !data.complete) return fail(source, "Pehle /doom build chalao.");
        String error = Director.tnt(player);
        return error == null ? 1 : fail(source, error);
    }

    // Only when you ask for it: handy for retakes
    private static int tp(CommandSourceStack source, boolean castle) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        House.Data data = House.data(player.serverLevel());
        if (data.origin == null || !data.complete) return fail(source, "Pehle /doom build chalao.");
        BlockPos o = data.origin;
        double x = o.getX() + (castle ? House.CASTLE_X + 16.5 : 8);
        double y = (castle ? data.castleGround : o.getY()) + 1;
        double z = o.getZ() + (castle ? House.CASTLE_Z + 20.5 : 11.7);
        player.teleportTo(player.serverLevel(), x, y, z, castle ? 180f : 0f, 0f);
        return 1;
    }

    private static int scene(CommandSourceStack source, int number, boolean playAll) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (number > Script.SCENES.length) return fail(source, "Ye aakhri scene tha. /doom reset");
        House.Data data = House.data(player.serverLevel());
        if (data.origin == null || !data.complete) return fail(source, "Pehle khali jagah par /doom build chalao.");
        Director.start(player, number, playAll);
        return 1;
    }
}
