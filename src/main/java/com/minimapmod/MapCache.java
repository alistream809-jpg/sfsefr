package com.minimapmod;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.*;

/** Kesfedilen dunyayi 512x512'lik bolge dokulari olarak tutar, diske kaydeder. */
public final class MapCache {
    private static final Map<Long, Region> REGIONS = new HashMap<>();
    private static ResourceKey<Level> dim;
    private static File dir;
    public static BlockPos waypoint;

    private static int nearIdx, farIdx, farRadius = -1, ticks;
    private static final int[][] NEAR = build(2);
    private static int[][] far;

    private static int[][] build(int r) {
        List<int[]> l = new ArrayList<>();
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++)
                if (x * x + z * z <= r * r + 1) l.add(new int[]{x, z});
        l.sort(Comparator.comparingInt(o -> o[0] * o[0] + o[1] * o[1]));
        return l.toArray(new int[0][]);
    }

    // ---------- bolge ----------
    static final class Region {
        final NativeImage img;
        final DynamicTexture tex;
        final ResourceLocation loc;
        final File file;
        boolean dirty = true, saveDirty = false;

        Region(int rx, int rz) {
            file = new File(dir, "r." + rx + "." + rz + ".png");
            NativeImage loaded = null;
            if (file.exists()) {
                try (InputStream in = Files.newInputStream(file.toPath())) {
                    NativeImage n = NativeImage.read(in);
                    if (n.getWidth() == 512 && n.getHeight() == 512) loaded = n;
                    else n.close();
                } catch (Exception ignored) {
                }
            }
            img = loaded != null ? loaded : new NativeImage(NativeImage.Format.RGBA, 512, 512, true);
            tex = new DynamicTexture(img);
            loc = new ResourceLocation(MinimapMod.MODID, "region_" + rx + "_" + rz);
            Minecraft.getInstance().getTextureManager().register(loc, tex);
        }

        void upload() {
            if (dirty) {
                tex.upload();
                dirty = false;
            }
        }

        void save() {
            if (!saveDirty) return;
            try {
                file.getParentFile().mkdirs();
                img.writeToFile(file);
                saveDirty = false;
            } catch (IOException ignored) {
            }
        }
    }

    private static Region region(int rx, int rz) {
        return REGIONS.computeIfAbsent(ChunkPos.asLong(rx, rz), k -> new Region(rx, rz));
    }

    // ---------- tick ----------
    public static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        LocalPlayer pl = mc.player;
        if (dim == null || !dim.equals(level.dimension())) {
            shutdown();
            dim = level.dimension();
            waypoint = null;
            dir = new File(mc.gameDirectory, "minimapmod/" + worldId(mc) + "/"
                    + dim.location().toString().replace(':', '_').replace('/', '_'));
        }
        int rad = Mth.clamp(mc.options.getEffectiveRenderDistance(), 2, 12);
        if (rad != farRadius) {
            farRadius = rad;
            far = build(rad);
            farIdx = 0;
        }
        ChunkPos cp = pl.chunkPosition();
        int py = pl.getBlockY();
        for (int i = 0; i < 3; i++) {
            int[] o = NEAR[nearIdx++ % NEAR.length];
            scan(level, cp.x + o[0], cp.z + o[1], py);
        }
        for (int i = 0; i < 3; i++) {
            int[] o = far[farIdx++ % far.length];
            scan(level, cp.x + o[0], cp.z + o[1], py);
        }
        if (++ticks % 2400 == 0) save();
    }

    private static String worldId(Minecraft mc) {
        String n;
        if (mc.getSingleplayerServer() != null) n = "sp_" + mc.getSingleplayerServer().getWorldData().getLevelName();
        else if (mc.getCurrentServer() != null) n = "mp_" + mc.getCurrentServer().ip;
        else n = "unknown";
        return n.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    public static void save() {
        if (dir == null) return;
        for (Region r : REGIONS.values()) r.save();
    }

    public static void shutdown() {
        if (REGIONS.isEmpty() && dim == null) return;
        save();
        for (Region r : REGIONS.values()) Minecraft.getInstance().getTextureManager().release(r.loc);
        REGIONS.clear();
        dim = null;
        dir = null;
    }

    // ---------- tarama ----------
    private static final BlockPos.MutableBlockPos P = new BlockPos.MutableBlockPos();

    private static void scan(ClientLevel level, int cx, int cz, int playerY) {
        if (!level.getChunkSource().hasChunk(cx, cz)) return;
        LevelChunk ch = level.getChunk(cx, cz);
        Region r = region(Math.floorDiv(cx, 32), Math.floorDiv(cz, 32));
        boolean ceil = level.dimensionType().hasCeiling();
        for (int lz = 0; lz < 16; lz++) {
            for (int lx = 0; lx < 16; lx++) {
                int wx = cx * 16 + lx, wz = cz * 16 + lz;
                int c = column(level, ch, cx, cz, lx, lz, wx, wz, ceil, playerY);
                r.img.setPixelRGBA(Math.floorMod(wx, 512), Math.floorMod(wz, 512), c);
            }
        }
        r.dirty = true;
        r.saveDirty = true;
    }

    private static int column(ClientLevel level, LevelChunk ch, int cx, int cz, int lx, int lz,
                              int wx, int wz, boolean ceil, int playerY) {
        int min = level.getMinBuildHeight();
        int y = ceil ? Math.min(playerY, level.getMaxBuildHeight() - 1)
                : ch.getHeight(Heightmap.Types.WORLD_SURFACE, lx, lz) - 1;
        BlockState st = null;
        for (; y >= min; y--) {
            st = ch.getBlockState(P.set(wx, y, wz));
            if (!st.isAir() && st.getMapColor(level, P) != MapColor.NONE) break;
        }
        if (y < min || st == null) return 0xFF000000;

        MapColor mc = st.getMapColor(level, P);
        MapColor.Brightness b = MapColor.Brightness.NORMAL;

        if (st.getFluidState().is(FluidTags.WATER)) {
            mc = MapColor.WATER;
            int d = 0;
            for (int yy = y; yy > min && d < 14; yy--) {
                BlockState s2 = ch.getBlockState(P.set(wx, yy, wz));
                if (!s2.getFluidState().is(FluidTags.WATER)) break;
                d++;
            }
            b = d < 3 ? MapColor.Brightness.HIGH : d < 6 ? MapColor.Brightness.NORMAL
                    : d < 10 ? MapColor.Brightness.LOW : MapColor.Brightness.LOWEST;
        } else if (!ceil) {
            int north;
            if (lz > 0) north = ch.getHeight(Heightmap.Types.WORLD_SURFACE, lx, lz - 1) - 1;
            else if (level.getChunkSource().hasChunk(cx, cz - 1))
                north = level.getChunk(cx, cz - 1).getHeight(Heightmap.Types.WORLD_SURFACE, lx, 15) - 1;
            else north = y;
            if (y > north) b = MapColor.Brightness.HIGH;
            else if (y < north) b = MapColor.Brightness.LOW;
        }
        return mc.calculateRGBColor(b);
    }

    // ---------- cizim ----------
    public static void draw(GuiGraphics g, double cx, double cz, float zoom, int x, int y, int w, int h) {
        g.enableScissor(x, y, x + w, y + h);
        g.fill(x, y, x + w, y + h, 0xFF0B0B10);
        double hw = w / 2.0 / zoom, hh = h / 2.0 / zoom;
        int rx0 = Math.floorDiv((int) Math.floor(cx - hw), 512);
        int rx1 = Math.floorDiv((int) Math.floor(cx + hw), 512);
        int rz0 = Math.floorDiv((int) Math.floor(cz - hh), 512);
        int rz1 = Math.floorDiv((int) Math.floor(cz + hh), 512);
        for (int rx = rx0; rx <= rx1; rx++) {
            for (int rz = rz0; rz <= rz1; rz++) {
                Region r = REGIONS.get(ChunkPos.asLong(rx, rz));
                if (r == null) continue;
                r.upload();
                double sx = x + w / 2.0 + (rx * 512.0 - cx) * zoom;
                double sy = y + h / 2.0 + (rz * 512.0 - cz) * zoom;
                PoseStack ps = g.pose();
                ps.pushPose();
                ps.translate((float) sx, (float) sy, 0f);
                ps.scale(zoom, zoom, 1f);
                g.blit(r.loc, 0, 0, 0f, 0f, 512, 512, 512, 512);
                ps.popPose();
            }
        }
        g.disableScissor();
    }

    private static void tri(GuiGraphics g, int s, int color) {
        for (int r = 0; r <= s * 2; r++) {
            int half = r / 2;
            g.fill(-half, -s + r, half + 1, -s + r + 1, color);
        }
    }

    /** Oyuncu oku (yaw dereceye gore doner). */
    public static void drawPlayer(GuiGraphics g, float x, float y, float yaw) {
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(x, y, 0f);
        ps.mulPose(Axis.ZP.rotationDegrees(yaw + 180f));
        tri(g, 5, 0xFF000000);
        tri(g, 4, 0xFFFFFFFF);
        ps.popPose();
    }

    /** GTA tarzi mor waypoint (elmas isaret). */
    public static void drawWaypoint(GuiGraphics g, int x, int y) {
        for (int dy = -6; dy <= 6; dy++) {
            int half = 6 - Math.abs(dy);
            g.fill(x - half, y + dy, x + half + 1, y + dy + 1, 0xFFFFFFFF);
        }
        for (int dy = -5; dy <= 5; dy++) {
            int half = 5 - Math.abs(dy);
            g.fill(x - half, y + dy, x + half + 1, y + dy + 1, 0xFF9B30FF);
        }
    }
}
