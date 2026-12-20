package rh.maparthelper.maps;

/** What to put in the places of an area that have no item frame with a map */
public enum EmptyFill {
    /** Save nothing if the area has empty places */
    NONE(0x00000000),
    TRANSPARENT(0x00000000),
    BLACK(0xFF000000);

    private final int argb;

    EmptyFill(int argb) {
        this.argb = argb;
    }

    public int argb() {
        return argb;
    }
}
