package pl.kuna.bindwheel;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** Only draws textured quads and text. No per-frame image creation, file I/O or pixel loops. */
final class WheelPainter {
    private static final Identifier BASE = texture("sectors"), HUB = texture("hub"), LINES = texture("detail");
    private static final Identifier SELECT = texture("selection"), EDGE = texture("edge");
    private static final Identifier ICONS = texture("icons");
    private static final int GEAR = 20, NEXT = 21, BACK = 22;

    private static Identifier texture(String id) {
        return Identifier.of(BindWheelClient.ID, "textures/gui/" + id + ".png");
    }

    private static void layer(DrawContext ctx, Identifier id, int x, int y, int side, int tint) {
        if ((tint >>> 24) == 0) return;
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f,
                side, side, 512, 512, 512, 512, tint);
    }

    static void icon(DrawContext ctx, int id, int cx, int cy, int pixels, int tint) {
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, ICONS, cx - pixels / 2, cy - pixels / 2,
                (id % 8) * 64f, (id / 8) * 64f, pixels, pixels, 64, 64, 512, 192, tint);
    }

    static void centered(DrawContext ctx, TextRenderer font, String value, int x, int y, int color, int max) {
        if (value.isEmpty() || max <= 2) return;
        if (font.getWidth(value) > max) {
            String dots = "…";
            value = font.trimToWidth(value, Math.max(0, max - font.getWidth(dots))) + dots;
        }
        ctx.drawText(font, value, x - font.getWidth(value) / 2, y, color, true);
    }

    static void paint(DrawContext ctx, TextRenderer font, Wheel w, Style s, Bindings data, int focus, boolean sample) {
        paint(ctx, font, w, s, data, focus, sample, Wheel.ROOT);
    }

    static void paint(DrawContext ctx, TextRenderer font, Wheel w, Style s, Bindings data, int focus, boolean sample, int page) {
        boolean inside = page != Wheel.ROOT;
        int cx = w.cx(), cy = w.cy(), r = w.r(), side = 2 * r;
        int accent = Style.tint(s.accent(), 100);
        int white = Style.tint(s.text(), 100);
        int normal = Style.tint(s.icons(), 100);
        layer(ctx, BASE, cx - r, cy - r, side, Style.tint(s.ring(), 100 - s.transparency()));
        layer(ctx, HUB, cx - r, cy - r, side, Style.tint(s.center(), 100 - s.centerTransparency()));
        if (s.trim()) layer(ctx, LINES, cx - r, cy - r, side, Style.tint(s.accent(), 65));
        if (focus >= 0) {
            var m = ctx.getMatrices();
            m.pushMatrix();
            try {
                m.translate(cx, cy);
                m.rotate((float)(Wheel.STEP * focus));
                layer(ctx, SELECT, -r, -r, side, Style.tint(s.accent(), 100 - s.selectionTransparency()));
                layer(ctx, EDGE, -r, -r, side, accent);
            } finally {
                m.popMatrix();
            }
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
                icon(ctx, b.icon(), x, y - (hasText ? 6 : 0), pixels, tint);
            }
            if (hasText) {
                int top = y + (hasIcon ? (pixels - 6) / 2 : -4);
                centered(ctx, font, data.label(page, i), x, top, white, maxLabel);
            }
            if (b instanceof Subwheel) {
                int arrow = Math.max(8, Math.round(.084f * r));
                icon(ctx, NEXT, x + (hasIcon ? pixels / 2 + arrow / 2 + 1 : 0),
                        y - (hasIcon ? (hasText ? 6 : 0) : 11), arrow, accent);
            }
        }

        int max = Math.round(r * .73f);
        WheelItem choice = focus < 0 ? null : data.item(page, focus);
        if (choice == null) {
            int gear = Math.max(10, Math.round(r * .125f));
            icon(ctx, inside ? BACK : GEAR, cx, cy - 10, gear, accent);
            centered(ctx, font, inside ? data.group(page).label() : data.tr("wheel.title"), cx, cy + 3, white, max);
            if (s.hints() && r >= 98) centered(ctx, font, inside ? data.tr("wheel.back") : data.tr("wheel.settings"), cx, cy + 16, accent, max);
        } else if (choice instanceof Subwheel group) {
            centered(ctx, font, group.label(), cx, cy - 11, white, max);
            centered(ctx, font, (r < 100 ? "" : data.tr("wheel.sub") + "  ") + group.used() + "/8", cx, cy + 4, accent, max);
        } else {
            Binding b = (Binding)choice;
            boolean show = s.previewCommand() && !b.empty();
            int top = cy - (show ? 10 : 4) + (inside ? 7 : 0);
            if (inside) centered(ctx, font, data.group(page).label(), cx, top - 14, accent, Math.round(r * .57f));
            centered(ctx, font, b.empty() ? data.tr("wheel.empty") : data.label(page, focus), cx, top, white, max);
            if (show) centered(ctx, font, b.command(), cx, top + 14, accent, max);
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
            centered(ctx, font, hint, cx, cy + r + 1, white, sample ? 310 : 2 * cx - 8);
        }
    }

    private WheelPainter() {}
}
