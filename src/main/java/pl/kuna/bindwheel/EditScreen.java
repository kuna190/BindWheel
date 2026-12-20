package pl.kuna.bindwheel;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.util.Arrays;

final class EditScreen extends Screen {
    private static final int COLS = 10, CELL = 23;
    private final Bindings data;
    private final int page, index;
    private final Screen parent;
    private final EditScreen owner;
    private final Binding[] children = new Binding[Wheel.SLOTS];
    private final String[] names = new String[2];
    private final int[] icons = new int[2];
    private String command;
    private final Binding originalCommand;
    private final String initialLabel;
    private boolean folder;
    private TextFieldWidget labelField, commandField;
    private int x0, y0, span;
    private String error = "";

    EditScreen(Bindings data, int index, Screen parent) {
        this(data, Wheel.ROOT, index, parent);
    }

    EditScreen(Bindings data, int page, int index, Screen parent) {
        super(Text.literal(data.tr("edit.title")));
        this.data = data;
        this.page = page;
        this.index = index;
        this.parent = parent;
        this.owner = parent instanceof EditScreen p && p.folder ? p : null;

        Binding base = owner != null ? owner.children[index]
                : page == Wheel.ROOT ? data.get(index) : data.group(page).items().get(index);
        originalCommand = base;
        initialLabel = page == Wheel.ROOT && base.isExample(index) ? data.tr("sample." + index) : base.label();
        names[0] = initialLabel;
        icons[0] = base.icon();
        command = base.command();
        Subwheel group = page == Wheel.ROOT ? data.group(index) : null;
        folder = group != null && group.enabled();
        names[1] = group == null ? "" : group.label();
        icons[1] = group == null ? base.icon() : group.icon();
        if (group == null) Arrays.setAll(children, i -> Binding.blank());
        else group.items().toArray(children);
    }

    @Override public boolean shouldPause() { return false; }
    @Override public void close() { client.setScreen(parent); }

    private int mode() { return folder ? 1 : 0; }

    private void capture() {
        if (labelField != null) names[mode()] = labelField.getText();
        if (commandField != null) command = commandField.getText();
    }

    private void switchType(boolean next) {
        if (page != Wheel.ROOT || folder == next) return;
        capture();
        labelField = commandField = null;
        folder = next;
        error = "";
        clearAndInit();
    }

    @Override protected void init() {
        capture();
        span = Math.min(336, width - 32);
        x0 = (width - span) / 2;
        y0 = (height - 218) / 2;
        if (page == Wheel.ROOT) {
            int half = (span - 4) / 2;
            button(x0, y0 + 15, half, 18, data.tr("edit.command"), () -> switchType(false)).active = folder;
            button(x0 + half + 4, y0 + 15, half, 18, data.tr("wheel.sub"), () -> switchType(true)).active = !folder;
        }
        labelField = field(y0 + 48, folder ? data.tr("edit.subname") : data.tr("edit.name"), names[mode()], Binding.MAX_LABEL);
        commandField = folder ? null : field(y0 + 83, data.tr("edit.command"), command, Binding.MAX_COMMAND);
        int third = (span - 10) / 3;
        if (folder) {
            button(x0, y0 + 195, third, 20, data.tr("edit.restore"), () -> switchType(false));
        } else {
            button(x0, y0 + 195, third, 20, data.tr("edit.clear"), () -> {
                labelField.setText("");
                commandField.setText("");
                icons[0] = Binding.PLUS;
                error = "";
            });
        }
        button(x0 + third + 5, y0 + 195, third, 20, data.tr("edit.cancel"), this::close);
        button(x0 + 2 * third + 10, y0 + 195, span - 2 * third - 10, 20,
                owner == null ? data.tr("edit.save") : data.tr("edit.done"), this::commit);
        setInitialFocus(folder ? labelField : commandField);
    }

    private TextFieldWidget field(int y, String name, String content, int limit) {
        var input = new TextFieldWidget(textRenderer, x0, y, span, 18, Text.literal(name));
        input.setMaxLength(limit);
        input.setText(content);
        return addDrawableChild(input);
    }

    private ButtonWidget button(int x, int y, int w, int h, String caption, Runnable action) {
        return addDrawableChild(ButtonWidget.builder(Text.literal(caption), b -> action.run())
                .dimensions(x, y, w, h).build());
    }

    private void commit() {
        capture();
        try {
            if (folder) {
                data.updateGroup(index, new Subwheel(names[1], icons[1], true, Arrays.asList(children)));
            } else {
                boolean unchanged = names[0].equals(initialLabel) && command.equals(originalCommand.command())
                        && icons[0] == originalCommand.icon();
                Binding entry = unchanged ? originalCommand : new Binding(names[0], command, icons[0]);
                if (owner == null) data.update(page, index, entry);
                else {
                    owner.children[index] = entry;
                    owner.error = "";
                }
            }
            if (owner == null) BindWheelClient.writeError = false;
            close();
        } catch (IllegalArgumentException ex) {
            error = data.tr(ex.getMessage());
        } catch (IOException | SecurityException ex) {
            error = data.tr("error.save");
        }
    }

    private int iconAt(double x, double y) {
        int start = (width - CELL * COLS) / 2;
        double dx = x - start, dy = y - y0 - 120;
        if (dx < 0 || dy < 0 || dx >= CELL * COLS || dy >= CELL * 2) return -1;
        return (int)(dy / CELL) * COLS + (int)(dx / CELL);
    }

    private int childAt(double x, double y) {
        if (!folder || x < x0 || y < y0 + 83 || y >= y0 + 102 || x >= x0 + span) return -1;
        for (int i = 0; i < Wheel.SLOTS; i++) {
            if (x >= x0 + i * span / 8 && x < x0 + (i + 1) * span / 8 - 1) return i;
        }
        return -1;
    }

    @Override public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            int hit = iconAt(click.x(), click.y());
            if (hit >= 0) {
                icons[mode()] = hit;
                return true;
            }
            int sub = childAt(click.x(), click.y());
            if (sub >= 0) {
                capture();
                client.setScreen(new EditScreen(data, index, sub, this));
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override public boolean keyPressed(KeyInput input) {
        if ((input.key() == GLFW.GLFW_KEY_ENTER || input.key() == GLFW.GLFW_KEY_KP_ENTER)
                && (labelField.isFocused() || (commandField != null && commandField.isFocused()))) {
            commit();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        if (client.world != null) ctx.fill(0, 0, width, height, 0x73030A16);
        else super.renderBackground(ctx, mx, my, delta);
    }

    @Override public void render(DrawContext ctx, int mx, int my, float delta) {
        int accent = Style.tint(data.style().accent(), 100);
        int pale = 0xFFB4CCDF;
        ctx.fill(x0 - 12, y0 - 7, x0 + span + 12, y0 + 224, 0xF5101928);
        ctx.fill(x0 - 12, y0 - 7, x0 + span + 12, y0 - 5, accent);
        String title = (page == Wheel.ROOT ? data.tr("edit.main") : data.tr("wheel.sub"))
                + "   /   " + data.tr("edit.slot") + " " + (index + 1) + "/8";
        ctx.drawText(textRenderer, title, x0, y0 + 1, 0xFFF4FBFF, true);
        if (page == Wheel.ROOT) {
            int half = (span - 4) / 2;
            int start = x0 + (folder ? half + 4 : 0);
            ctx.fill(start, y0 + 33, start + half, y0 + 35, accent);
        } else {
            String name = owner == null ? data.group(page).label() : owner.names[1];
            if (name.isBlank()) name = data.tr("wheel.sub") + " " + (page + 1);
            ctx.drawText(textRenderer, textRenderer.trimToWidth(name, span), x0, y0 + 19, accent, false);
        }
        ctx.drawText(textRenderer, folder ? data.tr("edit.subname") : data.tr("edit.name"), x0, y0 + 38, pale, false);
        int hovered = childAt(mx, my);
        if (folder) {
            ctx.drawText(textRenderer, data.tr("edit.select"), x0, y0 + 72, pale, false);
            for (int i = 0; i < Wheel.SLOTS; i++) {
                int left = x0 + i * span / 8, right = x0 + (i + 1) * span / 8 - 1;
                ctx.fill(left, y0 + 83, right, y0 + 102, i == hovered ? 0xFF45627E : 0xFF233449);
                ctx.drawText(textRenderer, "" + (i + 1), left + 4, y0 + 89, pale, false);
                WheelPainter.icon(ctx, children[i].icon(), right - 11, y0 + 92, 14,
                        children[i].empty() ? 0xFF9AB0C3 : accent);
            }
        } else {
            ctx.drawText(textRenderer, data.tr("edit.example"), x0, y0 + 72, pale, false);
        }
        int hover = iconAt(mx, my);
        int selected = icons[mode()];
        ctx.drawText(textRenderer, data.tr("edit.icon") + "   /   " + data.tr("icon." + (hover < 0 ? selected : hover)),
                x0, y0 + 108, pale, false);
        int light = 299 * (accent >> 16 & 255) + 587 * (accent >> 8 & 255) + 114 * (accent & 255);
        for (int i = 0; i < Binding.ICONS; i++) {
            int x = (width - CELL * COLS) / 2 + i % COLS * CELL;
            int y = y0 + 120 + i / COLS * CELL;
            ctx.fill(x, y, x + CELL - 1, y + CELL - 1, i == selected ? accent :
                    hover == i ? 0xFF45627E : 0xFF233449);
            WheelPainter.icon(ctx, i, x + CELL / 2, y + CELL / 2, CELL - 5,
                    i == selected && light > 142000 ? 0xFF091320 : 0xFFFFFFFF);
        }
        String info;
        if (hovered >= 0) info = data.tr("edit.slot") + " " + (hovered + 1) + "  /  " +
                (children[hovered].empty() ? data.tr("edit.blank") : children[hovered].label());
        else if (folder) info = data.tr("edit.save_all");
        else if (owner != null) info = data.tr("edit.finish");
        else info = data.tr("edit.remove");
        if (data.recovered()) info = data.tr("edit.backup");
        if (!error.isEmpty()) info = error;
        WheelPainter.centered(ctx, textRenderer, info, width / 2, y0 + 176,
                error.isEmpty() ? pale : 0xFFFF957F, span);
        super.render(ctx, mx, my, delta);
    }
}
