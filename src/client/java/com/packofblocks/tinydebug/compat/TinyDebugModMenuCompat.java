package com.packofblocks.tinydebug.compat;

import com.packofblocks.tinydebug.screen.TinyDebugHomeScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public final class TinyDebugModMenuCompat implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return TinyDebugHomeScreen::new;
    }
}
