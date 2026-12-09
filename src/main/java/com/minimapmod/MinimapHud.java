package com.minimapmod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

public class MinimapHud {
    static final int W = 150, H = 100, MARGIN = 4;
    static final float ZOOM = 1.5f;

    public static void render(GuiGraphics g, float pt, int sw, int sh) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || mc.level == null || mc.screen instanceof MapScreen) return;

        int x = MARGIN, y = sh - H - MARGIN;
        double px = Mth.lerp(pt, mc.player.xo, mc.player.getX());
        double pz = Mth.lerp(pt, mc.player.zo, mc.player.getZ());

        g.fill(x - 2, y - 2, x + W + 2, y + H + 2, 0xFFE8E8E8);
        MapCache.draw(g, px, pz, ZOOM, x, y, W, H);

        BlockPos wp = MapCache.waypoint;
        String right = "";
        if (wp != null) {
            double dx = (wp.getX() + 0.5 - px);
            double dz = (wp.getZ() + 0.5 - pz);
            int sx = (int) Mth.clamp(x + W / 2.0 + dx * ZOOM, x + 7, x + W - 7);
            int sy = (int) Mth.clamp(y + H / 2.0 + dz * ZOOM, y + 7, y + H - 18);
            MapCache.drawWaypoint(g, sx, sy);
            right = "WP " + (int) Math.sqrt(dx * dx + dz * dz) + "m";
        }
        MapCache.drawPlayer(g, x + W / 2f, y + H / 2f, mc.player.getViewYRot(pt));

        g.fill(x, y + H - 11, x + W, y + H, 0xAA000000);
        g.drawString(mc.font, mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ(),
                x + 3, y + H - 9, 0xFFFFFF, true);
        if (!right.isEmpty())
            g.drawString(mc.font, right, x + W - 3 - mc.font.width(right), y + H - 9, 0xC77DFF, true);
    }
}
