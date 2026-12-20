package pl.kuna.bindwheel;

/** Drawing is shared across all ports. Only the six texture blits are platform specific. */
final class WheelPainter {
    private static final int GEAR = 20, NEXT = 21, BACK = 22;
    static void paint(Canvas ctx, Wheel w, Style s, Bindings data, int focus, boolean sample, int page) {
        boolean inside = page != Wheel.ROOT;
        int cx = w.cx(), cy = w.cy(), r = w.r(), side = 2 * r;
        int accent = Style.tint(s.accent(), 100);
        int white = Style.tint(s.text(), 100);
        int normal = Style.tint(s.icons(), 100);
        ctx.quad(0, cx-r, cy-r, side, 0, 0, Style.tint(s.ring(), 100 - s.transparency()), 0);
        ctx.quad(1, cx-r, cy-r, side, 0, 0, Style.tint(s.center(), 100 - s.centerTransparency()), 0);
        if (s.trim()) ctx.quad(2, cx-r, cy-r, side, 0, 0, Style.tint(s.accent(), 65), 0);
        if (focus >= 0) {
            ctx.quad(3, cx-r, cy-r, side, 0, 0, Style.tint(s.accent(), 100 - s.selectionTransparency()), focus);
            ctx.quad(4, cx-r, cy-r, side, 0, 0, accent, focus);
        }
        int pixels = Math.max(10, Math.round(r * .158f));
        int maxLabel = Math.round(r * .424f);
        for (int i = 0; i < Wheel.SLOTS; i++) {
            WheelItem b = data.item(page, i);
            boolean selected = i == focus;
            int x = w.xAt(i, .691), y = w.yAt(i, .691);
            boolean hasText = s.labels() && (!s.symbols() || r >= 86) && !b.empty();
            boolean hasIcon = s.symbols() || b.empty();
            if (hasIcon) {
                int tint = selected ? accent : b.empty() ? Style.tint(s.icons(), 52) : normal;
                ctx.icon(b.icon(), x, y - (hasText ? 6 : 0), pixels, tint);
            }
            if (hasText) {
                int top = y + (hasIcon ? (pixels - 6) / 2 : -4);
                ctx.center(data.label(page, i), x, top, white, maxLabel);
            }
            if (b instanceof Subwheel) {
                int arrow = Math.max(8, Math.round(.084f * r));
                ctx.icon(NEXT, x + (hasIcon ? pixels / 2 + arrow / 2 + 1 : 0),
                        y - (hasIcon ? (hasText ? 6 : 0) : 11), arrow, accent);
            }
        }

        int max = Math.round(r * .73f);
        WheelItem choice = focus < 0 ? null : data.item(page, focus);
        if (choice == null) {
            int gear = Math.max(10, Math.round(r * .125f));
            ctx.icon(inside ? BACK : GEAR, cx, cy - 10, gear, accent);
            ctx.center(inside ? data.group(page).label() : data.tr("wheel.title"), cx, cy + 3, white, max);
            if (s.hints() && r >= 98) ctx.center(inside ? data.tr("wheel.back") : data.tr("wheel.settings"), cx, cy + 16, accent, max);
        } else if (choice instanceof Subwheel) {
            Subwheel group = (Subwheel)choice;
            ctx.center(group.label(), cx, cy - 11, white, max);
            ctx.center((r < 100 ? "" : data.tr("wheel.sub") + "  ") + group.used() + "/8", cx, cy + 4, accent, max);
        } else {
            Binding b = (Binding)choice;
            boolean show = s.previewCommand() && !b.empty();
            int top = cy - (show ? 10 : 4) + (inside ? 7 : 0);
            if (inside) ctx.center(data.group(page).label(), cx, top - 14, accent, Math.round(r * .57f));
            ctx.center(b.empty() ? data.tr("wheel.empty") : data.label(page, focus), cx, top, white, max);
            if (show) ctx.center(b.command(), cx, top + 14, accent, max);
        }
        if (s.hints()) {
            String hint;
            if (inside) {
                String action = choice == null ? data.tr("hint.settings") : choice.empty() ? data.tr("hint.add") : data.tr("hint.use");
                hint = action + "   •   " + data.tr("hint.back");
            } else if (choice == null) {
                hint = r >= 98 ? data.tr("hint.release") : data.tr("hint.small");
            } else if (choice instanceof Subwheel) {
                hint = data.tr("hint.open");
            } else {
                hint = choice.empty() ? data.tr("hint.create") : data.tr("hint.run");
            }
            ctx.center(hint, cx, cy + r + 1, white, sample ? 310 : 2 * cx - 8);
        }
    }

    private WheelPainter() {}
}
