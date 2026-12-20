package pl.kuna.bindwheel;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

final class WheelScreen extends Screen {
    private final Bindings data;
    private final Wheel.Session session = new Wheel.Session();

    WheelScreen(Bindings data) {
        super(Text.literal("BindWheel"));
        this.data = data;
    }

    @Override public boolean shouldPause() { return false; }
    @Override public void renderBackground(DrawContext ctx, int mx, int my, float delta) {}

    private boolean ready() {
        return client != null && client.currentScreen == this && client.player != null
                && client.world != null && client.getNetworkHandler() != null && BindWheelClient.isHeld(client);
    }

    @Override public void tick() {
        if (!ready() && client != null && client.currentScreen == this) close();
    }

    @Override public void removed() { session.cancel(); }

    @Override public boolean keyReleased(KeyInput input) {
        if (!BindWheelClient.open.matchesKey(input)) return super.keyReleased(input);
        BindWheelClient.TRIGGER.released();
        close();
        return true;
    }

    @Override public boolean mouseReleased(Click click) {
        if (BindWheelClient.open.matchesMouse(click)) {
            BindWheelClient.TRIGGER.released();
            close();
        }
        return true;
    }

    @Override public boolean mouseClicked(Click click, boolean doubled) {
        if (client == null || client.currentScreen != this) return true;
        Wheel wheel = Wheel.fit(width, height, data.style());
        Wheel.Action action = session.click(wheel, data, ready(), click.x(), click.y(), click.button());
        switch (action.kind()) {
            case IGNORE, ENTER, BACK -> { }
            case CLOSE -> close();
            case STYLE -> client.setScreen(AppearanceScreen.create(null, data));
            case EDIT -> client.setScreen(new EditScreen(data, session.page(), action.slot(), null));
            case SEND -> {
                var connection = client.getNetworkHandler();
                close();
                if (connection != null && client.getNetworkHandler() == connection) {
                    connection.sendChatCommand(action.payload());
                }
            }
        }
        // Consume even the click which just closed the screen. Do not pass it on as an attack.
        return true;
    }

    @Override public void render(DrawContext ctx, int mx, int my, float delta) {
        if (!ready()) return;
        Style style = data.style();
        Wheel wheel = Wheel.fit(width, height, style);
        if (style.dim() > 0) ctx.fill(0, 0, width, height, Style.tint(0, style.dim()));
        WheelPainter.paint(ctx, textRenderer, wheel, style, data, wheel.pick(mx, my), false, session.page());
        if (data.recovered() || BindWheelClient.writeError) {
            WheelPainter.centered(ctx, textRenderer, data.recovered()
                    ? data.tr("error.load")
                    : data.tr("error.save"), width / 2, 4, 0xFFFF9B87, width - 8);
        }
    }
}
