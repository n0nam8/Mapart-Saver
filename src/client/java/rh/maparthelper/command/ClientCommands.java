package rh.maparthelper.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import rh.maparthelper.maps.EmptyFill;
import rh.maparthelper.state.FramesAreaSelectionState;
import rh.maparthelper.util.CompatUtils;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

@Environment(EnvType.CLIENT)
public class ClientCommands {

    public static void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(literal("mart")
                .executes(ctx -> {
                    var player = ctx.getSource().getPlayer();
                    CompatUtils.sendMessage(player, Component.empty(), false);
                    CompatUtils.sendMessage(player,
                            Component.translatable("maparthelper.commands_list_1")
                                    .withStyle(ChatFormatting.BOLD, ChatFormatting.DARK_AQUA),
                            false
                    );
                    for (int i = 2; i < 9; i++) {
                        CompatUtils.sendMessage(player, Component.translatable("maparthelper.commands_list_" + i), false);
                    }
                    CompatUtils.sendMessage(player, Component.empty(), false);
                    return 1;
                })
                .then(literal("hand")
                        .executes(ClientCommands::saveMapartFromHand)
                        .then(argument("mapart-name", StringArgumentType.string())
                                .executes(ClientCommands::saveMapartFromHand)))
                .then(literal("frame")
                        .executes(ClientCommands::saveMapartFromFrame)
                        .then(argument("mapart-name", StringArgumentType.string())
                                .executes(ClientCommands::saveMapartFromFrame)))
                .then(literal("selection")
                        .executes(ClientCommands::selectFramesArea)
                        .then(argument("mapart-name", StringArgumentType.string())
                                .executes(ctx -> saveMapartFromFramesArea(ctx, EmptyFill.NONE))
                                .then(literal("transp")
                                        .executes(ctx -> saveMapartFromFramesArea(ctx, EmptyFill.TRANSPARENT)))
                                .then(literal("black")
                                        .executes(ctx -> saveMapartFromFramesArea(ctx, EmptyFill.BLACK)))))
                .then(literal("wall")
                        .executes(ClientCommands::selectWall)
                        .then(argument("mapart-name", StringArgumentType.string())
                                .executes(ctx -> saveMapartFromWall(ctx, EmptyFill.NONE))
                                .then(literal("transp")
                                        .executes(ctx -> saveMapartFromWall(ctx, EmptyFill.TRANSPARENT)))
                                .then(literal("black")
                                        .executes(ctx -> saveMapartFromWall(ctx, EmptyFill.BLACK)))))
            ));
    }

    // Save image from the held FilledMapItem
    private static int saveMapartFromHand(CommandContext<FabricClientCommandSource> ctx) {
        Player player = (Player) ctx.getSource().getEntity();

        try {
            String mapartName = StringArgumentType.getString(ctx, "mapart-name");
            MapartToFile.saveMapImageFromHand(player, mapartName);
        } catch (IllegalArgumentException e) {
            MapartToFile.saveMapImageFromHand(player, null);
        }

        return 1;
    }

    // Save image from the item frames the player is looking at
    private static int saveMapartFromFrame(CommandContext<FabricClientCommandSource> ctx) {
        Player player = (Player) ctx.getSource().getEntity();

        try {
            String mapartName = StringArgumentType.getString(ctx, "mapart-name");
            MapartToFile.saveMapImageFromItemFrame(player, mapartName);
        } catch (IllegalArgumentException e) {
            MapartToFile.saveMapImageFromItemFrame(player, null);
        }

        return 1;
    }

    // Start or cancel the selection of an item frames area
    private static int selectFramesArea(CommandContext<FabricClientCommandSource> ctx) {
        Player player = (Player) ctx.getSource().getEntity();
        FramesAreaSelectionState.getInstance().selectFramesArea(player);
        return 1;
    }

    // Save image from the selected item frames area
    private static int saveMapartFromFramesArea(CommandContext<FabricClientCommandSource> ctx, EmptyFill fill) {
        Player player = (Player) ctx.getSource().getEntity();
        FramesAreaSelectionState selectionState = FramesAreaSelectionState.getInstance();

        String mapartName = StringArgumentType.getString(ctx, "mapart-name");
        if (selectionState.getSelectedPos1() == null || selectionState.getSelectedPos2() == null) {
            ctx.getSource().sendFeedback(Component.translatable("map_frames_selection.selection_required").withStyle(ChatFormatting.RED));
            return 0;
        }
        MapartToFile.saveImageFromItemFramesArea(player, mapartName, fill);

        return 1;
    }

    // Select the whole wall of maps the player is looking at
    private static int selectWall(CommandContext<FabricClientCommandSource> ctx) {
        Player player = (Player) ctx.getSource().getEntity();

        WallSelector.Result result = WallSelector.selectFromCrosshair(player.level());
        switch (result.status()) {
            case NO_MAP_IN_SIGHT -> {
                CompatUtils.sendMessage(player, Component.translatable("map_frames_selection.wall_look_at_map").withStyle(ChatFormatting.RED), true);
                return 0;
            }
            case TOO_MANY -> {
                CompatUtils.sendMessage(player, Component.translatable("map_frames_selection.too_many_maps", FramesAreaSelectionState.MAX_MAPS).withStyle(ChatFormatting.RED), true);
                return 0;
            }
            case OK -> {
                CompatUtils.sendMessage(player, Component.translatable("map_frames_selection.wall_selected",
                        result.width(), result.height(), result.found(), result.width() * result.height())
                        .withStyle(ChatFormatting.DARK_AQUA), false);
                CompatUtils.sendMessage(player, Component.translatable("map_frames_selection.wall_selected_hint").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), false);
            }
        }
        return 1;
    }

    // Save the wall of maps the player is looking at.
    // If there is no map in sight, the area that is already selected is saved
    private static int saveMapartFromWall(CommandContext<FabricClientCommandSource> ctx, EmptyFill fill) {
        Player player = (Player) ctx.getSource().getEntity();
        FramesAreaSelectionState selectionState = FramesAreaSelectionState.getInstance();

        WallSelector.Result result = WallSelector.selectFromCrosshair(player.level());
        if (result.status() == WallSelector.Status.TOO_MANY) {
            CompatUtils.sendMessage(player, Component.translatable("map_frames_selection.too_many_maps", FramesAreaSelectionState.MAX_MAPS).withStyle(ChatFormatting.RED), true);
            return 0;
        }
        if (result.status() == WallSelector.Status.NO_MAP_IN_SIGHT
                && (selectionState.getSelectedPos1() == null || selectionState.getSelectedPos2() == null)) {
            CompatUtils.sendMessage(player, Component.translatable("map_frames_selection.wall_look_at_map").withStyle(ChatFormatting.RED), true);
            return 0;
        }

        String mapartName = StringArgumentType.getString(ctx, "mapart-name");
        MapartToFile.saveImageFromItemFramesArea(player, mapartName, fill);

        return 1;
    }
}
