package pl.kuna.bindwheel;

/** All percentages except size are 0..100. Transparency = 100 means invisible. */
record Style(int ring, int center, int accent, int text, int icons,
             int transparency, int centerTransparency, int selectionTransparency,
             int dim, int size, boolean labels, boolean symbols, boolean hints,
             boolean previewCommand, boolean trim) {

    static final Style DEFAULT = new Style(0x152338, 0x091321, 0x65F1D2, 0xF5FAFF, 0xD4EEFF,
            16, 5, 68, 13, 100, true, true, true, true, true);

    Style {
        ring &= 0xffffff;
        center &= 0xffffff;
        accent &= 0xffffff;
        text &= 0xffffff;
        icons &= 0xffffff;
        transparency = percent(transparency);
        centerTransparency = percent(centerTransparency);
        selectionTransparency = percent(selectionTransparency);
        dim = percent(dim);
        size = Math.max(60, Math.min(140, size));
        if (!labels && !symbols) labels = true;
    }

    private static int percent(int p) { return Math.max(0, Math.min(100, p)); }
    static int tint(int rgb, int opacity) {
        return (rgb & 0xFFFFFF) | (Math.round(255 * percent(opacity) / 100f) << 24);
    }
}
