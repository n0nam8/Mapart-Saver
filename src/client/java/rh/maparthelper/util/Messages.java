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
 * Chat messages of the mod: the [Mapart Saver] tag, the text coloured by its kind
 * (blue is information, green is success, red is an error), then gray hint lines (if any)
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

    private static final long THROTTLE_MS = 5000;
    // When each throttled message was sent last, by its text. Used by the client thread only
    private static final Map<String, Long> LAST_SENT = new HashMap<>();

    public static void info(Player player, Component main, Component... hints) {
        deliver(player, Kind.INFO, false, main, hints);
    }

    public static void success(Player player, Component main, Component... hints) {
        deliver(player, Kind.SUCCESS, false, main, hints);
    }

    public static void error(Player player, Component main, Component... hints) {
        deliver(player, Kind.ERROR, false, main, hints);
    }

    /** For messages that every click can cause: the same message is not sent again for a few seconds */
    public static void sendThrottled(Player player, Kind kind, Component main, Component... hints) {
        deliver(player, kind, true, main, hints);
    }

    /** A chat line as it is, without the tag */
    public static void plain(Player player, Component message) {
        CompatUtils.sendMessage(player, message);
    }

    private static void deliver(Player player, Kind kind, boolean throttled, Component main, Component... hints) {
        MutableComponent message = Component.empty()
                .append(tag())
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
        LAST_SENT.values().removeIf(time -> now - time >= THROTTLE_MS);
        return false;
    }

    private static Component tag() {
        return Component.empty()
                .append(Component.literal("[").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(MapartHelper.MOD_NAME).withStyle(ChatFormatting.GREEN))
                .append(Component.literal("] ").withStyle(ChatFormatting.GRAY));
    }
}
