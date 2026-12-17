package rh.maparthelper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MapartHelper {
    public static final String MOD_ID = /*$ mod_id */ "maparthelper";
    public static final String MOD_NAME = /*$ mod_name */ "Mapart Saver";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    // Colour of the particles that highlight the selected area of item frames.
    // It used to be a configuration option (the default value was 0x9900ff)
    public static final int SELECTION_COLOR = 0xFF9900FF;
}
