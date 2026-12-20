package pl.kuna.bindwheel;

/** Pixel coordinates are in the current scaled GUI. Texture 5 is the 8 by 3 icon atlas. */
interface Canvas {
    String[] TEXTURES = {"sectors", "hub", "detail", "selection", "edge", "icons"};
    void quad(int layer, int x, int y, int size, int u, int v, int argb, int turn);
    void rect(int left, int top, int right, int bottom, int argb);
    int measure(String value);
    void text(String value, int x, int y, int argb);

    default void center(String value, int x, int y, int color, int max) {
        if (value.isEmpty() || max < 4) return;
        if (measure(value) > max) {
            String dots = "…";
            int end = value.length();
            int available = max - measure(dots);
            while (end > 0 && measure(value.substring(0, end)) > available)
                end = value.offsetByCodePoints(end, -1);
            value = value.substring(0, end) + dots;
        }
        text(value, x - measure(value) / 2, y, color);
    }

    default void icon(int id, int x, int y, int size, int tint) {
        quad(5, x - size / 2, y - size / 2, size, id % 8 * 64, id / 8 * 64, tint, 0);
    }
}
