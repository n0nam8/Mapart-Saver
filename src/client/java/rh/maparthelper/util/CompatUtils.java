package rh.maparthelper.util;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class CompatUtils {

    /** Can be called from any thread */
    public static void sendMessage(@NotNull Player player, Component message) {
        Minecraft.getInstance().execute(() -> {
            //? if >=26.1 {
            /*player.sendSystemMessage(message);
            *///?} else
            player.displayClientMessage(message, false);
        });
    }
}
