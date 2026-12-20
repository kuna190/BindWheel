package pl.kuna.bindwheel;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.minecraft.client.gui.screen.Screen;

public final class ModMenuIntegration implements ModMenuApi {
    @Override public ConfigScreenFactory<Screen> getModConfigScreenFactory() {
        return parent -> AppearanceScreen.create(parent, BindWheelClient.config);
    }
}
