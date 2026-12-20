package rh.maparthelper.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import rh.maparthelper.maps.EmptyFill;
import rh.maparthelper.state.FramesAreaSelectionState;
import rh.maparthelper.util.Messages;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

@Environment(EnvType.CLIENT)
public class ClientCommands {
    private static final String NAME_ARGUMENT = "mapart-name";
    // The number of commands_list_N lines in the lang files (the first one is the title)
    private static final int COMMANDS_LIST_LINES = 8;

    public static void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(literal("mart")
                .executes(ClientCommands::showCommandsList)
                .then(literal("hand")
                        .executes(ctx -> saveMapartFromHand(ctx, null))
                        .then(argument(NAME_ARGUMENT, StringArgumentType.string())
                                .executes(ctx -> saveMapartFromHand(ctx, nameOf(ctx)))))
                .then(literal("frame")
                        .executes(ctx -> saveMapartFromFrame(ctx, null))
                        .then(argument(NAME_ARGUMENT, StringArgumentType.string())
                                .executes(ctx -> saveMapartFromFrame(ctx, nameOf(ctx)))))
                .then(literal("select")
                        .executes(ClientCommands::selectFramesArea)
                        .then(argument(NAME_ARGUMENT, StringArgumentType.string())
                                .executes(ctx -> saveMapartFromFramesArea(ctx, EmptyFill.NONE))
                                .then(literal("transp")
                                        .executes(ctx -> saveMapartFromFramesArea(ctx, EmptyFill.TRANSPARENT)))
                                .then(literal("black")
                                        .executes(ctx -> saveMapartFromFramesArea(ctx, EmptyFill.BLACK)))))
                .then(literal("wall")
                        .executes(ClientCommands::selectWall)
                        .then(argument(NAME_ARGUMENT, StringArgumentType.string())
                                .executes(ctx -> saveMapartFromWall(ctx, EmptyFill.NONE))
                                .then(literal("transp")
                                        .executes(ctx -> saveMapartFromWall(ctx, EmptyFill.TRANSPARENT)))
                                .then(literal("black")
                                        .executes(ctx -> saveMapartFromWall(ctx, EmptyFill.BLACK)))))
            ));
    }

    private static String nameOf(CommandContext<FabricClientCommandSource> ctx) {
        return StringArgumentType.getString(ctx, NAME_ARGUMENT);
    }

    private static int showCommandsList(CommandContext<FabricClientCommandSource> ctx) {
        Player player = ctx.getSource().getPlayer();
        Messages.plain(player, Component.empty());
        Messages.plain(player, Component.translatable("maparthelper.commands_list_1")
                .withStyle(ChatFormatting.BOLD, ChatFormatting.DARK_AQUA));
        for (int i = 2; i <= COMMANDS_LIST_LINES; i++) {
            Messages.plain(player, Component.translatable("maparthelper.commands_list_" + i, MapartToFile.DEFAULT_NAME));
        }
        Messages.plain(player, Component.empty());
        return 1;
    }

    private static int saveMapartFromHand(CommandContext<FabricClientCommandSource> ctx, String mapartName) {
        Player player = (Player) ctx.getSource().getEntity();
        MapartToFile.saveMapImageFromHand(player, mapartName);
        return 1;
    }

    private static int saveMapartFromFrame(CommandContext<FabricClientCommandSource> ctx, String mapartName) {
        Player player = (Player) ctx.getSource().getEntity();
        MapartToFile.saveMapImageFromItemFrame(player, mapartName);
        return 1;
    }

    private static int selectFramesArea(CommandContext<FabricClientCommandSource> ctx) {
        Player player = (Player) ctx.getSource().getEntity();
        FramesAreaSelectionState.getInstance().selectFramesArea(player);
        return 1;
    }

    private static int saveMapartFromFramesArea(CommandContext<FabricClientCommandSource> ctx, EmptyFill fill) {
        Player player = (Player) ctx.getSource().getEntity();
        FramesAreaSelectionState selectionState = FramesAreaSelectionState.getInstance();

        if (selectionState.getSelectedPos1() == null || selectionState.getSelectedPos2() == null) {
            Messages.error(player, Component.translatable("map_frames_selection.selection_required"));
            return 0;
        }
        MapartToFile.saveImageFromItemFramesArea(player, nameOf(ctx), fill);

        return 1;
    }

    // /mart wall: selects the wall; if it is already selected, saves it with the default name.
    // If the player does not look at a map, the selection is reset
    private static int selectWall(CommandContext<FabricClientCommandSource> ctx) {
        Player player = (Player) ctx.getSource().getEntity();
        FramesAreaSelectionState selectionState = FramesAreaSelectionState.getInstance();
        boolean hadSelection = selectionState.getSelectedPos1() != null || selectionState.getSelectedPos2() != null;

        WallSelector.Result result = WallSelector.selectFromCrosshair(player.level(), Direction.fromYRot(player.getYHeadRot()));
        switch (result.status()) {
            case OK -> Messages.info(player,
                    Component.translatable("map_frames_selection.wall_selected",
                            result.width(), result.height(), result.found(), result.width() * result.height()),
                    Component.translatable("map_frames_selection.wall_selected_hint", MapartToFile.DEFAULT_NAME));
            case UNCHANGED -> MapartToFile.saveImageFromItemFramesArea(player, null, EmptyFill.NONE);
            case NO_MAP_IN_SIGHT -> {
                selectionState.resetSelection();
                Messages.error(player,
                        Component.translatable("map_frames_selection.wall_look_at_map"),
                        hadSelection ? Component.translatable("map_frames_selection.wall_selection_reset") : null);
                return 0;
            }
            case TOO_MANY -> {
                sendTooMany(player);
                return 0;
            }
        }
        return 1;
    }

    // /mart wall <name>: selects the wall and saves it.
    // If the player does not look at a map, the area that is already selected is saved
    private static int saveMapartFromWall(CommandContext<FabricClientCommandSource> ctx, EmptyFill fill) {
        Player player = (Player) ctx.getSource().getEntity();
        FramesAreaSelectionState selectionState = FramesAreaSelectionState.getInstance();

        WallSelector.Result result = WallSelector.selectFromCrosshair(player.level(), Direction.fromYRot(player.getYHeadRot()));
        if (result.status() == WallSelector.Status.TOO_MANY) {
            sendTooMany(player);
            return 0;
        }
        if (result.status() == WallSelector.Status.NO_MAP_IN_SIGHT
                && (selectionState.getSelectedPos1() == null || selectionState.getSelectedPos2() == null)) {
            Messages.error(player, Component.translatable("map_frames_selection.wall_look_at_map"));
            return 0;
        }

        MapartToFile.saveImageFromItemFramesArea(player, nameOf(ctx), fill);
        return 1;
    }

    private static void sendTooMany(Player player) {
        Messages.error(player, Component.translatable("map_frames_selection.too_many_maps", FramesAreaSelectionState.MAX_MAPS));
    }
}
