package com.minimapmod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

public class MapScreen extends Screen {
    private double cx, cz;
    private float zoom = 2f;

    public MapScreen() {
        super(Component.literal("Map"));
    }

    @Override
    protected void init() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            cx = mc.player.getX();
            cz = mc.player.getZ();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private double sx(double wx) { return width / 2.0 + (wx - cx) * zoom; }
    private double sy(double wz) { return height / 2.0 + (wz - cz) * zoom; }
    private double wx(double mx) { return cx + (mx - width / 2.0) / zoom; }
    private double wz(double my) { return cz + (my - height / 2.0) / zoom; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        Minecraft mc = Minecraft.getInstance();
        MapCache.draw(g, cx, cz, zoom, 0, 0, width, height);

        BlockPos wp = MapCache.waypoint;
        if (mc.player != null) {
            double px = Mth.lerp(pt, mc.player.xo, mc.player.getX());
            double pz = Mth.lerp(pt, mc.player.zo, mc.player.getZ());
            float psx = (float) sx(px), psy = (float) sy(pz);

            if (wp != null) {
                float wsx = (float) sx(wp.getX() + 0.5), wsy = (float) sy(wp.getZ() + 0.5);
                float ddx = wsx - psx, ddy = wsy - psy;
                float len = (float) Math.sqrt(ddx * ddx + ddy * ddy);
                if (len > 1f && len < 20000f) {
                    PoseStack ps = g.pose();
                    ps.pushPose();
                    ps.translate(psx, psy, 0f);
                    ps.mulPose(Axis.ZP.rotation((float) Math.atan2(ddy, ddx)));
                    g.fill(0, -1, (int) len, 1, 0xAA9B30FF);
                    ps.popPose();
                }
            }
            MapCache.drawPlayer(g, psx, psy, mc.player.getViewYRot(pt));
        }

        if (wp != null) {
            int wsx = (int) sx(wp.getX() + 0.5), wsy = (int) sy(wp.getZ() + 0.5);
            if (wsx > -20 && wsx < width + 20 && wsy > -20 && wsy < height + 20) {
                MapCache.drawWaypoint(g, wsx, wsy);
                if (mc.player != null) {
                    double dx = wp.getX() + 0.5 - mc.player.getX(), dz = wp.getZ() + 0.5 - mc.player.getZ();
                    String s = (int) Math.sqrt(dx * dx + dz * dz) + "m";
                    g.drawString(font, s, wsx - font.width(s) / 2, wsy + 9, 0xE0B0FF, true);
                }
            }
        }

        g.fill(0, 0, width, 14, 0xAA000000);
        g.drawCenteredString(font,
                "Sol tik: surukle  |  Sag tik: waypoint (uzerine tekrar sag tik = sil)  |  Tekerlek: zoom  |  Bosluk: bana don",
                width / 2, 3, 0xFFFFFF);
        String c = "X: " + (int) Math.floor(wx(mx)) + "  Z: " + (int) Math.floor(wz(my));
        g.fill(0, height - 14, width, height, 0xAA000000);
        g.drawCenteredString(font, c, width / 2, height - 11, 0xFFFFFF);
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 1) {
            BlockPos wp = MapCache.waypoint;
            if (wp != null) {
                double dx = sx(wp.getX() + 0.5) - mx, dy = sy(wp.getZ() + 0.5) - my;
                if (dx * dx + dy * dy < 100) {
                    MapCache.waypoint = null;
                    return true;
                }
            }
            MapCache.waypoint = new BlockPos((int) Math.floor(wx(mx)), 64, (int) Math.floor(wz(my)));
            Minecraft.getInstance().getSoundManager()
                    .play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2f));
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (button == 0) {
            cx -= dx / zoom;
            cz -= dy / zoom;
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        double bx = wx(mx), bz = wz(my);
        zoom = Mth.clamp(zoom * (delta > 0 ? 1.2f : 1f / 1.2f), 0.2f, 16f);
        cx = bx - (mx - width / 2.0) / zoom;
        cz = bz - (my - height / 2.0) / zoom;
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (ClientModEvents.OPEN_MAP.matches(key, scan)) {
            onClose();
            return true;
        }
        if (key == GLFW.GLFW_KEY_SPACE) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                cx = mc.player.getX();
                cz = mc.player.getZ();
            }
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
