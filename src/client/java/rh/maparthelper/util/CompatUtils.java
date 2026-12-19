package rh.maparthelper.util;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class CompatUtils {

    /** Sends the message to the chat of the player. It can be called from any thread */
    public static void sendMessage(@NotNull Player player, Component message) {
        Minecraft.getInstance().execute(() -> {
            //? if >=26.1 {
            /*player.sendSystemMessage(message);
            *///?} else
            player.displayClientMessage(message, false);
        });
    }
}
