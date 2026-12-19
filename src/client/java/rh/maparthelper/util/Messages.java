package rh.maparthelper.util;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import rh.maparthelper.MapartHelper;

import java.util.HashMap;
import java.util.Map;

/**
 * All the messages of the mod go to the chat through this class, so they look the same:
 * <ul>
 *     <li>every message starts with the [Mapart Saver] tag, so it is easy to tell from other chat lines;</li>
 *     <li>the colour shows the kind: red is an error, green is a success, blue is information;</li>
 *     <li>one event is one chat message: the main line, then the gray indented hint lines (if any);</li>
 *     <li>a message that can be caused by every click (see {@link #send}) is not repeated for a few seconds.</li>
 * </ul>
 */
public final class Messages {
    private Messages() {
    }

    public enum Kind {
        INFO(ChatFormatting.DARK_AQUA),
        SUCCESS(ChatFormatting.GREEN),
        ERROR(ChatFormatting.RED);

        private final ChatFormatting color;

        Kind(ChatFormatting color) {
            this.color = color;
        }
    }

    /** The same throttled message is not sent again within this time */
    private static final long THROTTLE_MS = 5000;
    // The time of the last throttled messages by their text. Used only by the client thread
    private static final Map<String, Long> LAST_SENT = new HashMap<>();

    public static void info(Player player, Component main, Component... hints) {
        send(player, Kind.INFO, false, main, hints);
    }

    public static void success(Player player, Component main, Component... hints) {
        send(player, Kind.SUCCESS, false, main, hints);
    }

    public static void error(Player player, Component main, Component... hints) {
        send(player, Kind.ERROR, false, main, hints);
    }

    /** A line of chat as it is: without the tag and the colour (for the list of commands) */
    public static void plain(Player player, Component message) {
        CompatUtils.sendMessage(player, message);
    }

    /**
     * @param throttled for the messages that are caused by clicks while selecting an area: the same message
     *                  is not shown again for a few seconds, so clicking again and again does not flood the chat
     * @param hints     additional lines in gray (null ones are skipped)
     */
    public static void send(Player player, Kind kind, boolean throttled, Component main, Component... hints) {
        MutableComponent message = Component.empty()
                .append(prefix())
                .append(main.copy().withStyle(kind.color));
        for (Component hint : hints) {
            if (hint != null)
                message.append(Component.literal("\n  ")).append(hint.copy().withStyle(ChatFormatting.GRAY));
        }

        Minecraft.getInstance().execute(() -> {
            if (throttled && isRepeated(kind + main.getString()))
                return;
            CompatUtils.sendMessage(player, message);
        });
    }

    private static boolean isRepeated(String key) {
        long now = System.currentTimeMillis();
        Long last = LAST_SENT.get(key);
        if (last != null && now - last < THROTTLE_MS)
            return true;

        LAST_SENT.put(key, now);
        if (LAST_SENT.size() > 32)
            LAST_SENT.values().removeIf(time -> now - time >= THROTTLE_MS);
        return false;
    }

    private static Component prefix() {
        return Component.literal("[").withStyle(ChatFormatting.DARK_GRAY)
                .append(Component.literal(MapartHelper.MOD_NAME).withStyle(ChatFormatting.AQUA))
                .append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY));
    }
}
