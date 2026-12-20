package pl.kuna.bindwheel;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;

/** Compile using Forge's SRG names. No coremod or transformer is installed. */
@Mod(modid="bindwheel", name="BindWheel", version=Target.VERSION, clientSideOnly=true,
        acceptedMinecraftVersions=Target.RANGE, acceptableRemoteVersions="*")
public final class BindWheelClient {
    private static final Wheel.Trigger trigger = new Wheel.Trigger();
    private static Bindings data;
    private static KeyBinding key;

    @Mod.EventHandler
    public void start(FMLPreInitializationEvent event) {
        data = new Bindings(event.getModConfigurationDirectory().toPath().resolve("bindwheel.json"));
        key = new KeyBinding("key.bindwheel.open", Keyboard.KEY_LMENU, "key.category.bindwheel.main");
        ClientRegistry.registerKeyBinding(key);
        FMLCommonHandler.instance().bus().register(this);
    }

    private static boolean held() {
        if (!Display.isActive()) return false;
        int n = key.func_151463_i();
        if (n < 0) return n >= -100 && n+100 < Mouse.getButtonCount() && Mouse.isButtonDown(n+100);
        return n > 0 && n < Keyboard.KEYBOARD_SIZE && Keyboard.isKeyDown(n);
    }
    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.func_71410_x();
        boolean pressed = false;
        while (key.func_151468_f()) pressed = true;
        boolean allowed = mc.field_71462_r == null && mc.field_71439_g != null
                && mc.field_71441_e != null && mc.field_71415_G;
        if (trigger.poll(held(),pressed,allowed)) {
            UiLanguage.followGame(mc.func_135016_M().func_135041_c().func_135034_a());
            mc.func_147108_a(new Menu());
        }
    }

    private static final class Menu extends GuiScreen implements Canvas {
        private final Panel panel = new Panel(data, this::finish, Target.COMMAND_LIMIT);
        private final ResourceLocation[] textures = new ResourceLocation[TEXTURES.length];
        Menu() {
            for (int i=0;i<textures.length;i++)
                textures[i] = new ResourceLocation("bindwheel","textures/gui/"+TEXTURES[i]+".png");
        }

        private boolean active() {
            return field_146297_k != null && field_146297_k.field_71462_r == this
                    && field_146297_k.field_71439_g != null && field_146297_k.field_71441_e != null;
        }
        private void finish(String action) {
            panel.cancel();
            Minecraft mc = field_146297_k;
            if (mc == null || mc.field_71462_r != this) return;
            net.minecraft.client.entity.EntityPlayerSP player = mc.field_71439_g;
            mc.func_147108_a(null);
            if (action != null && player != null && player == mc.field_71439_g)
                player.func_71165_d("/"+action);
        }
        @Override public boolean func_73868_f() { return false; }
        @Override public void func_146281_b() { panel.cancel(); }
        @Override public void func_73876_c() {
            if (!active() || panel.wheel() && !held()) {
                if (!held()) trigger.released();
                finish(null);
            }
        }
        @Override public void func_73863_a(int mx,int my,float delta) {
            if (active() && (!panel.wheel() || held())) panel.draw(this,field_146294_l,field_146295_m,mx,my);
        }
        @Override protected void func_73864_a(int mx,int my,int button) {
            if (active()) panel.click(field_146294_l,field_146295_m,mx,my,button,held());
        }
        @Override protected void func_146286_b(int mx,int my,int button) {
            if (panel.wheel() && key.func_151463_i() == button-100) {
                trigger.released(); finish(null);
            }
        }
        @Override protected void func_73869_a(char ch,int code) {
            boolean ctrl = Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL);
            int k;
            switch(code) {
                case Keyboard.KEY_ESCAPE: k=256; break;
                case Keyboard.KEY_RETURN: case Keyboard.KEY_NUMPADENTER: k=257; break;
                case Keyboard.KEY_TAB: k=258; break;
                case Keyboard.KEY_BACK: k=259; break;
                case Keyboard.KEY_DELETE: k=261; break;
                case Keyboard.KEY_RIGHT: k=262; break;
                case Keyboard.KEY_LEFT: k=263; break;
                case Keyboard.KEY_HOME: k=268; break;
                case Keyboard.KEY_END: k=269; break;
                case Keyboard.KEY_A: k=65; break;
                case Keyboard.KEY_V: k=86; break;
                default: k=-1;
            }
            panel.key(k,ctrl,GuiScreen::func_146277_j);
            if ((!ctrl || Keyboard.isKeyDown(Keyboard.KEY_RMENU)) && ch >= 32 && ch != 127)
                panel.type(String.valueOf(ch));
        }
        @Override public void rect(int a,int b,int c,int d,int argb) { func_73734_a(a,b,c,d,argb); }
        @Override public int measure(String value) { return field_146289_q.func_78256_a(value); }
        @Override public void text(String s,int x,int y,int c) { field_146289_q.func_175065_a(s,x,y,c,true); }
        @Override public void quad(int id,int x,int y,int size,int u,int v,int tint,int turn) {
            if ((tint>>>24)==0) return;
            int region = id==5 ? 64 : 512;
            GlStateManager.func_179094_E();
            try {
                if (turn != 0) {
                    GlStateManager.func_179109_b(x+size/2f,y+size/2f,0);
                    GlStateManager.func_179114_b(turn*45f,0,0,1);
                    x = y = -size/2;
                }
                field_146297_k.func_110434_K().func_110577_a(textures[id]);
                GlStateManager.func_179147_l();
                GlStateManager.func_179120_a(770,771,1,0);
                GlStateManager.func_179118_c();
                GlStateManager.func_179131_c(((tint>>16)&255)/255f,((tint>>8)&255)/255f,(tint&255)/255f,(tint>>>24)/255f);
                func_152125_a(x,y,u,v,region,region,size,size,512,id==5?192:512);
            } finally {
                GlStateManager.func_179131_c(1,1,1,1);
                GlStateManager.func_179141_d();
                GlStateManager.func_179084_k();
                GlStateManager.func_179121_F();
            }
        }
    }
}
