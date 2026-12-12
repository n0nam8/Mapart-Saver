package rh.maparthelper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MapartHelper {
    public static final String MOD_ID = "maparthelper";
    public static final String MOD_NAME = "Mapart Helper";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    // Colour of the particles used to highlight the item frames area selection.
    // Used to be a Cloth Config option (commonConfig.selectionColor, default 0x9900ff).
    public static final int SELECTION_COLOR = 0x9900ff;
}
