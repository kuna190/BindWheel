package pl.kuna.bindwheel;

/** All percentages except size are 0..100. Transparency = 100 means invisible. */
final class Style {
    private final int ring;
    private final int center;
    private final int accent;
    private final int text;
    private final int icons;
    private final int transparency;
    private final int centerTransparency;
    private final int selectionTransparency;
    private final int dim;
    private final int size;
    private final boolean labels;
    private final boolean symbols;
    private final boolean hints;
    private final boolean previewCommand;
    private final boolean trim;
    public int ring() { return ring; }
    public int center() { return center; }
    public int accent() { return accent; }
    public int text() { return text; }
    public int icons() { return icons; }
    public int transparency() { return transparency; }
    public int centerTransparency() { return centerTransparency; }
    public int selectionTransparency() { return selectionTransparency; }
    public int dim() { return dim; }
    public int size() { return size; }
    public boolean labels() { return labels; }
    public boolean symbols() { return symbols; }
    public boolean hints() { return hints; }
    public boolean previewCommand() { return previewCommand; }
    public boolean trim() { return trim; }

    @Override public int hashCode() { return java.util.Objects.hash(ring, center, accent, text, icons, transparency, centerTransparency, selectionTransparency, dim, size, labels, symbols, hints, previewCommand, trim); }
    @Override public boolean equals(Object other) {
        if (!(other instanceof Style)) return false;
        Style b = (Style)other;
        return ring == b.ring &&
                center == b.center &&
                accent == b.accent &&
                text == b.text &&
                icons == b.icons &&
                transparency == b.transparency &&
                centerTransparency == b.centerTransparency &&
                selectionTransparency == b.selectionTransparency &&
                dim == b.dim &&
                size == b.size &&
                labels == b.labels &&
                symbols == b.symbols &&
                hints == b.hints &&
                previewCommand == b.previewCommand &&
                trim == b.trim;
    }


    static final Style DEFAULT = new Style(0x152338, 0x091321, 0x65F1D2, 0xF5FAFF, 0xD4EEFF,
            16, 5, 68, 13, 100, true, true, true, true, true);

    Style(int ring, int center, int accent, int text, int icons, int transparency, int centerTransparency, int selectionTransparency, int dim, int size, boolean labels, boolean symbols, boolean hints, boolean previewCommand, boolean trim) {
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
        this.ring = ring;
        this.center = center;
        this.accent = accent;
        this.text = text;
        this.icons = icons;
        this.transparency = transparency;
        this.centerTransparency = centerTransparency;
        this.selectionTransparency = selectionTransparency;
        this.dim = dim;
        this.size = size;
        this.labels = labels;
        this.symbols = symbols;
        this.hints = hints;
        this.previewCommand = previewCommand;
        this.trim = trim;

    }

    private static int percent(int p) { return Math.max(0, Math.min(100, p)); }
    static int tint(int rgb, int opacity) {
        return (rgb & 0xFFFFFF) | (Math.round(255 * percent(opacity) / 100f) << 24);
    }
}
