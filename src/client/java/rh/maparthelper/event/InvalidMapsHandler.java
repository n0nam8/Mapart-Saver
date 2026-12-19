package rh.maparthelper.event;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.phys.Vec3;
import rh.maparthelper.state.InvalidMapsHighlight;
import rh.maparthelper.util.ParticleUtils;

/** Outlines the item frames with invalid maps (see {@link InvalidMapsHighlight}) with red particles */
public class InvalidMapsHandler {
    private static final int HIGHLIGHT_COLOR = 0xFFFF2020;

    public static void init() {
        InvalidMapsHighlight highlight = InvalidMapsHighlight.getInstance();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!highlight.isActive()) return;
            if (client.level == null) {
                highlight.clear();
                return;
            }
            if (!highlight.tick(client.level)) return;

            for (ItemFrame frame : highlight.getFrames()) {
                // The outline of the block's side the frame hangs on, a bit in front of the frame
                Direction facing = frame.getNearestViewDirection();
                Vec3 pos = Vec3.atCenterOf(frame.blockPosition().relative(facing.getOpposite())).relative(facing, 0.58);
                ParticleUtils.drawSelectionBox(client.level, pos, pos, facing, HIGHLIGHT_COLOR);
            }
        });
    }
}
