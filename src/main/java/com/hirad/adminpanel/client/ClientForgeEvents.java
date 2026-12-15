package com.hirad.adminpanel.client;

import com.hirad.adminpanel.HiradAdminPanel;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = HiradAdminPanel.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientForgeEvents {
    private static boolean pWasDown;

    private ClientForgeEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getWindow() == null) {
            return;
        }

        // Poll P directly instead of subscribing to RegisterKeyMappingsEvent.
        // This avoids a Forge event-bus mismatch seen on Forge 61.2.4.
        boolean pIsDown = GLFW.glfwGetKey(minecraft.getWindow().handle(), GLFW.GLFW_KEY_P) == GLFW.GLFW_PRESS;
        boolean justPressed = pIsDown && !pWasDown;
        pWasDown = pIsDown;

        if (!justPressed) {
            return;
        }

        if (minecraft.screen instanceof AdminPanelScreen) {
            minecraft.setScreen(null);
        } else if (minecraft.player != null && minecraft.level != null && minecraft.screen == null) {
            minecraft.setScreen(new AdminPanelScreen());
        }
    }
}
