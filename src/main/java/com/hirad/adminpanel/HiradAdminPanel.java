package com.hirad.adminpanel;

import net.minecraftforge.fml.common.Mod;

@Mod(HiradAdminPanel.MOD_ID)
public final class HiradAdminPanel {
    public static final String MOD_ID = "hiradadminpanel";

    public HiradAdminPanel() {
        // The dashboard is client-side. Commands are sent through Minecraft's
        // normal command connection and are evaluated by the world/server.
    }
}
