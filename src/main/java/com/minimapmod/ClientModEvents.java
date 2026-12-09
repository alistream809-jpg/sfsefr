package com.minimapmod;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = MinimapMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {
    // Hotbar 3. slot ile cakismasin diye M. Istersen GLFW_KEY_M yerine GLFW_KEY_3 yaz.
    public static final KeyMapping OPEN_MAP = new KeyMapping(
            "key.minimapmod.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, "key.categories.minimapmod");

    @SubscribeEvent
    public static void onKeys(RegisterKeyMappingsEvent e) {
        e.register(OPEN_MAP);
    }

    @SubscribeEvent
    public static void onOverlays(RegisterGuiOverlaysEvent e) {
        e.registerAboveAll("minimap", (gui, g, pt, w, h) -> MinimapHud.render(g, pt, w, h));
    }
}
