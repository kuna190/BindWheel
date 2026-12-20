package pl.kuna.bindwheel;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class BindWheelClient implements ClientModInitializer {
    static final String ID = "bindwheel";
    static final Wheel.Trigger TRIGGER = new Wheel.Trigger();
    static KeyBinding open;
    static Bindings config;
    static boolean writeError;

    @Override public void onInitializeClient() {
        config = new Bindings(FabricLoader.getInstance().getConfigDir().resolve("bindwheel.json"));
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(ID, "main"));
        open = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.bindwheel.open",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, category));
        ClientTickEvents.END_CLIENT_TICK.register(BindWheelClient::endTick);
    }

    private static void endTick(MinecraftClient game) {
        if (game.getLanguageManager() != null) UiLanguage.followGame(game.getLanguageManager().getLanguage());
        AppearanceScreen.refreshAfterSave(game);
        boolean pressed = false;
        while (open.wasPressed()) pressed = true;
        boolean held = isHeld(game);
        boolean allowed = game.currentScreen == null && game.player != null && game.world != null
                && game.getNetworkHandler() != null && game.mouse.isCursorLocked();
        if (TRIGGER.poll(held, pressed, allowed)) game.setScreen(new WheelScreen(config));
    }

    // setScreen clears KeyBinding.isPressed(). Poll the actual device even inside the GUI.
    static boolean isHeld(MinecraftClient game) {
        if (game == null || !game.isWindowFocused() || open.isUnbound()) return false;
        InputUtil.Key key = KeyBindingHelper.getBoundKeyOf(open);
        int code = key.getCode();
        long handle = game.getWindow().getHandle();
        if (key.getCategory() == InputUtil.Type.MOUSE) {
            return code >= 0 && code <= GLFW.GLFW_MOUSE_BUTTON_LAST
                    && GLFW.glfwGetMouseButton(handle, code) == GLFW.GLFW_PRESS;
        }
        if (key.getCategory() == InputUtil.Type.SCANCODE) {
            // Non-standard scan codes cannot be polled by GLFW. Rely on keyReleased.
            return game.currentScreen instanceof WheelScreen || open.isPressed();
        }
        return code >= GLFW.GLFW_KEY_SPACE && code <= GLFW.GLFW_KEY_LAST
                && GLFW.glfwGetKey(handle, code) == GLFW.GLFW_PRESS;
    }
}
