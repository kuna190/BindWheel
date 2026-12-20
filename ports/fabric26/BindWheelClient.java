package pl.kuna.bindwheel;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

// The 26.1, 26.2 and 26.4 screen APIs differ. Target bridges the three signatures.
public final class BindWheelClient implements ClientModInitializer {
    private static final Wheel.Trigger trigger = new Wheel.Trigger();
    private static KeyMapping open;
    private static Bindings data;

    @Override public void onInitializeClient() {
        data = new Bindings(FabricLoader.getInstance().getConfigDir().resolve("bindwheel.json"));
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("bindwheel","main"));
        open = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bindwheel.open",InputConstants.KEY_LALT,category));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            boolean pressed = false;
            while (open.consumeClick()) pressed = true;
            boolean allowed = Target.screen(mc) == null && mc.player != null && mc.level != null
                    && mc.getConnection() != null && mc.mouseHandler.isMouseGrabbed();
            if (trigger.poll(held(mc), pressed, allowed)) {
                UiLanguage.followGame(mc.getLanguageManager().getSelected());
                Target.show(mc,new Menu());
            }
        });
    }

    private static boolean held(Minecraft mc) {
        if (mc == null || !mc.isWindowActive() || open.isUnbound()) return false;
        var key = KeyMappingHelper.getBoundKeyOf(open);
        return Target.down(mc,key,Target.screen(mc) instanceof Menu || open.isDown());
    }

    private static final class Menu extends Target implements Canvas {
        private final Panel panel = new Panel(data,this::finish,256);
        private final Identifier[] ids = new Identifier[TEXTURES.length];
        private GuiGraphicsExtractor g;

        Menu() {
            super(Component.literal("BindWheel"));
            for (int i=0; i<ids.length; i++) ids[i] = Identifier.fromNamespaceAndPath("bindwheel","textures/gui/"+TEXTURES[i]+".png");
        }

        private boolean active() {
            return Target.screen(minecraft) == this && minecraft.player != null
                    && minecraft.level != null && minecraft.getConnection() != null;
        }
        private void finish(String action) {
            panel.cancel();
            if (Target.screen(minecraft) != this) return;
            var connection = minecraft.getConnection();
            Target.show(minecraft,null);
            if (action != null && connection != null && connection == minecraft.getConnection())
                connection.sendCommand(action);
        }
        @Override public boolean isPauseScreen() { return false; }
        @Override public void tick() { if (!active() || panel.wheel() && !held(minecraft)) finish(null); }
        @Override public void removed() { textFocus(false); panel.cancel(); }
        @Override public boolean keyReleased(KeyEvent event) {
            if (open.matches(event)) {
                trigger.released();
                if (panel.wheel()) finish(null);
            }
            return true;
        }
        @Override public boolean mouseReleased(MouseButtonEvent event) {
            if (open.matchesMouse(event)) {
                trigger.released();
                if (panel.wheel()) finish(null);
            }
            return true;
        }
        @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice) {
            if (active()) {
                int button = event.button()==InputConstants.MOUSE_BUTTON_LEFT ? 0
                        : event.button()==InputConstants.MOUSE_BUTTON_RIGHT ? 1 : 2;
                panel.click(width,height,event.x(),event.y(),button,held(minecraft));
                textFocus(panel.editing());
            }
            return true;
        }
        @Override public boolean charTyped(CharacterEvent e) { panel.type(e.codepointAsString()); return true; }
        @Override public boolean keyPressed(KeyEvent event) {
            int normalized = switch(event.key()) {
                case InputConstants.KEY_ESCAPE -> 256;
                case InputConstants.KEY_TAB -> 258;
                case InputConstants.KEY_BACKSPACE -> 259;
                case InputConstants.KEY_DELETE -> 261;
                case InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> 257;
                case InputConstants.KEY_LEFT -> 263;
                case InputConstants.KEY_RIGHT -> 262;
                case InputConstants.KEY_HOME -> 268;
                case InputConstants.KEY_END -> 269;
                case InputConstants.KEY_A -> 65;
                case InputConstants.KEY_V -> 86;
                default -> -1;
            };
            panel.key(normalized,(event.modifiers() & (InputConstants.MOD_CONTROL|InputConstants.MOD_SUPER))!=0,
                    minecraft.keyboardHandler::getClipboard);
            return true;
        }
        @Override void drawPanel(GuiGraphicsExtractor graphics,int mouseX,int mouseY) {
            if (!active() || panel.wheel() && !held(minecraft)) return;
            g = graphics;
            try { panel.draw(this,width,height,mouseX,mouseY); } finally { g = null; }
        }
        @Override public int measure(String s) { return font.width(s); }
        @Override public void rect(int a,int b,int c,int d,int argb) { g.fill(a,b,c,d,argb); }
        @Override public void text(String s,int x,int y,int c) { g.text(font,s,x,y,c,true); }
        @Override public void quad(int id,int x,int y,int size,int u,int v,int tint,int turn) {
            if ((tint>>>24)==0) return;
            var pose = g.pose();
            if (turn!=0) {
                pose.pushMatrix();
                pose.translate(x+size/2f,y+size/2f);
                pose.rotate((float)(turn*Wheel.STEP));
                x = y = -size/2;
            }
            try { Target.texture(g,ids[id],x,y,size,u,v,id==5,tint); }
            finally { if (turn!=0) pose.popMatrix(); }
        }
    }
}
