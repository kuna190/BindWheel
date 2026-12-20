package pl.kuna.bindwheel;

import dev.isxander.yacl3.api.ButtonOption;
import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.ColorControllerBuilder;
import dev.isxander.yacl3.api.controller.EnumControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.TickBoxControllerBuilder;
import dev.isxander.yacl3.gui.image.ImageRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

final class AppearanceScreen {
    private static AppearanceScreen pendingRefresh;
    private Screen screen, previous;
    private final Option<UiLanguage> language;
    private final Bindings data;
    private final List<Option<?>> all = new ArrayList<>();
    private final Option<Color> ring, center, accent, textColor, icons;
    private final Option<Integer> transparency, centerTransparency, selectionTransparency, dim, size;
    private final Option<Boolean> labels, symbols, hints, previewCommand, trim;

    static Screen create(Screen parent, Bindings data) {
        return new AppearanceScreen(data).buildScreen(parent);
    }

    // YACL snapshots option titles at construction. Refresh only after a successful save.
    static void refreshAfterSave(MinecraftClient game) {
        var request = pendingRefresh;
        if (request == null) return;
        pendingRefresh = null;
        if (game.currentScreen == request.screen && request.screen != null) {
            game.setScreen(create(request.previous, request.data));
        }
    }

    private AppearanceScreen(Bindings data) {
        this.data = data;
        language = option(data.tr("language"), data.language(), UiLanguage.AUTO, data.tr("language.help"))
                .controller(o -> EnumControllerBuilder.create(o).enumClass(UiLanguage.class)
                        .formatValue(v -> Text.literal(v == UiLanguage.AUTO ? data.tr("auto") : v.nativeName)))
                .build();
        size = slider(data.tr("settings.size"), Style::size, 60, 140, 5,
                data.tr("settings.size.help"));
        ring = color(data.tr("settings.ring"), Style::ring);
        center = color(data.tr("settings.center"), Style::center);
        accent = color(data.tr("settings.accent"), Style::accent);
        textColor = color(data.tr("settings.text"), Style::text);
        icons = color(data.tr("settings.icons"), Style::icons);
        String alphaTip = data.tr("settings.alpha.help");
        transparency = slider(data.tr("settings.transparency"), Style::transparency, 0, 100, 1, alphaTip);
        centerTransparency = slider(data.tr("settings.hub"), Style::centerTransparency, 0, 100, 1, alphaTip);
        selectionTransparency = slider(data.tr("settings.selection"), Style::selectionTransparency, 0, 100, 1,
                data.tr("settings.selection.help"));
        dim = slider(data.tr("settings.dim"), Style::dim, 0, 100, 1,
                data.tr("settings.dim.help"));
        labels = toggle(data.tr("settings.labels"), Style::labels, data.tr("settings.labels.help"));
        symbols = toggle(data.tr("settings.symbols"), Style::symbols, data.tr("settings.symbols.help"));
        trim = toggle(data.tr("settings.trim"), Style::trim, data.tr("settings.trim.help"));
        previewCommand = toggle(data.tr("settings.preview"), Style::previewCommand,
                data.tr("settings.preview.help"));
        hints = toggle(data.tr("settings.hints"), Style::hints,
                data.tr("settings.hints.help"));
    }

    private <T> Option.Builder<T> option(String name, T initial, T reset, String tip) {
        AtomicReference<T> value = new AtomicReference<>(initial);
        return Option.<T>createBuilder().name(Text.literal(name)).description(description(tip, 1))
                .binding(reset, value::get, value::set);
    }

    private <T> Option<T> add(Option<T> option) {
        all.add(option);
        return option;
    }

    private Option<Color> color(String name, Function<Style, Integer> get) {
        return add(option(name, new Color(get.apply(data.style())), new Color(get.apply(Style.DEFAULT)),
                data.tr("settings.color.help"))
                .controller(o -> ColorControllerBuilder.create(o).allowAlpha(false)).build());
    }

    private Option<Integer> slider(String name, Function<Style, Integer> get,
                                   int lo, int hi, int step, String tip) {
        return add(option(name, get.apply(data.style()), get.apply(Style.DEFAULT), tip)
                .controller(o -> IntegerSliderControllerBuilder.create(o).range(lo, hi).step(step)
                        .formatValue(i -> Text.literal(i + "%"))).build());
    }

    private Option<Boolean> toggle(String name, Function<Style, Boolean> get, String tip) {
        return add(option(name, get.apply(data.style()), get.apply(Style.DEFAULT), tip)
                .controller(TickBoxControllerBuilder::create).build());
    }

    private Style pending() {
        return new Style(ring.pendingValue().getRGB(), center.pendingValue().getRGB(),
                accent.pendingValue().getRGB(), textColor.pendingValue().getRGB(), icons.pendingValue().getRGB(),
                transparency.pendingValue(), centerTransparency.pendingValue(), selectionTransparency.pendingValue(),
                dim.pendingValue(), size.pendingValue(), labels.pendingValue(), symbols.pendingValue(),
                hints.pendingValue(), previewCommand.pendingValue(), trim.pendingValue());
    }

    private void save() {
        try {
            UiLanguage next = language.pendingValue();
            boolean changed = data.language() != next;
            data.updatePreferences(pending(), next);
            if (changed && screen != null) pendingRefresh = this;
            BindWheelClient.writeError = false;
        } catch (IOException | SecurityException error) {
            BindWheelClient.writeError = true;
            var game = MinecraftClient.getInstance();
            if (game.player != null) game.player.sendMessage(Text.literal(data.tr("error.save")), true);
        }
    }

    private void violet() {
        ring.requestSet(new Color(0x35254B));
        center.requestSet(new Color(0x250E32));
        accent.requestSet(new Color(0xF9B970));
        textColor.requestSet(new Color(0xFFF9E7));
        icons.requestSet(new Color(0xFFE6F7));
        transparency.requestSet(42);
        centerTransparency.requestSet(18);
        selectionTransparency.requestSet(55);
        dim.requestSet(0);
    }

    private Screen buildScreen(Screen parent) {
        previous = parent;
        var appearance = ConfigCategory.createBuilder().name(Text.literal(data.tr("settings.appearance")))
                .option(language)
                .option(ButtonOption.createBuilder().name(Text.literal(data.tr("settings.violet")))
                        .text(Text.literal(data.tr("settings.apply")))
                        .description(description(data.tr("settings.violet.help"), 5))
                        .action((screen, option) -> violet()).build())
                .options(all)
                .option(ButtonOption.createBuilder().name(Text.literal(data.tr("settings.default")))
                        .text(Text.literal(data.tr("settings.reset")))
                        .description(description(data.tr("settings.default.help"), 1))
                        .action((screen, option) -> all.forEach(Option::requestSetDefault)).build());
        var bindings = ConfigCategory.createBuilder().name(Text.literal(data.tr("settings.binds")));
        for (int i = 0; i < Wheel.SLOTS; i++) {
            int slot = i;
            bindings.option(ButtonOption.createBuilder().name(Text.literal((i + 1) + "   " + data.tr("direction." + i)))
                    .text(Text.literal(data.tr("settings.edit")))
                    .description(description(data.tr("settings.edit.help"), i))
                    .action((screen, option) -> MinecraftClient.getInstance().setScreen(new EditScreen(data, slot, screen)))
                    .build());
        }
        screen = YetAnotherConfigLib.createBuilder().title(Text.literal("BindWheel"))
                .category(appearance.build()).category(bindings.build())
                .save(this::save).build().generateScreen(parent);
        return screen;
    }

    private OptionDescription description(String tip, int slot) {
        return OptionDescription.createBuilder().text(Text.literal(tip)).customImage(new ImageRenderer() {
            @Override public int render(DrawContext ctx, int x, int y, int area, float delta) {
                if (area < 16) return 0;
                Style draft = pending();
                int box = Math.min(232, area);
                int left = x + (area - box) / 2;
                int tall = box + 16;
                // Two tones make opacity changes visible even outside a loaded world.
                ctx.fill(left, y, left + box, y + tall / 2, 0xFF597386);
                ctx.fill(left, y + tall / 2, left + box, y + tall, 0xFF364958);
                if (draft.dim() != 0) ctx.fill(left, y, left + box, y + tall, Style.tint(0, draft.dim()));
                float scale = box / 320f;
                var m = ctx.getMatrices();
                m.pushMatrix();
                try {
                    m.translate(left, y);
                    m.scale(scale, scale);
                    int radius = Math.round(draft.size() * 1.12f);
                    Wheel sample = new Wheel(160, 160, radius);
                    WheelPainter.paint(ctx, MinecraftClient.getInstance().textRenderer, sample, draft, data, slot, true);
                } finally {
                    m.popMatrix();
                }
                return tall;
            }
            @Override public void close() { }
        }).build();
    }
}
