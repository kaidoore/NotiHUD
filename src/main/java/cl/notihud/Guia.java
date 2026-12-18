package cl.notihud;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.util.*;
import java.util.regex.*;

/** Flecha y haz de luz hacia tu última muerte + marcadores ("pings") compartidos con tus amigos. */
public class Guia {
    static final KeyMapping TECLA_PING = new KeyMapping("key.notihud.ping", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.notihud");
    private static final String MARCA = "@@NHP@@";
    private static final Pattern P = Pattern.compile("@@NHP@@ (-?[0-9.]+) (-?[0-9.]+) (-?[0-9.]+)");
    private static final net.minecraft.resources.ResourceLocation BEAM = new net.minecraft.resources.ResourceLocation("textures/entity/beacon_beam.png");

    record Ping(Vec3 pos, String nombre, int color, long t0) {}
    private static final List<Ping> pings = new ArrayList<>();
    private static Vec3 muerte;
    private static String muerteDim = "";
    private static long muerteT, ultimoPing;

    // ---------- muerte ----------
    static void muerte(BlockPos b, String dim) {
        muerte = Vec3.atBottomCenterOf(b);
        muerteDim = dim;
        muerteT = Util.getMillis();
        Extras.set("muerte.pos", b.getX() + "," + b.getY() + "," + b.getZ() + "," + dim);
    }

    private static void cargarMuerte() {
        if (muerte != null) return;
        String[] p = Extras.get("muerte.pos", "").split(",", 4);
        if (p.length == 4) try {
            muerte = new Vec3(Integer.parseInt(p[0]) + 0.5, Integer.parseInt(p[1]), Integer.parseInt(p[2]) + 0.5);
            muerteDim = p[3];
        } catch (Exception ignored) {}
    }

    static void limpiarMuerte() { muerte = null; Extras.set("muerte.pos", ""); }

    private static String dimActual() { return Minecraft.getInstance().player.level().dimension().location().toString(); }

    // ---------- pings ----------
    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) { pings.clear(); return; }
        cargarMuerte();
        while (TECLA_PING.consumeClick()) if (mc.screen == null && Cfg.b("ping")) lanzar(mc);
        long ahora = Util.getMillis();
        pings.removeIf(p -> ahora - p.t0() > Cfg.i("ping_dur") * 1000L || p.pos().distanceTo(mc.player.position()) < 2.5);
        if (muerte != null && !mc.player.isDeadOrDying() && muerteDim.equals(dimActual())
                && mc.player.position().distanceTo(muerte) < 4 && ahora - muerteT > 3000) {
            Hud.aviso("TUS COSAS", "Estás en el lugar donde caíste", new ItemStack(Items.CHEST));
            limpiarMuerte();
        }
    }

    private static void lanzar(Minecraft mc) {
        long ahora = Util.getMillis();
        if (ahora - ultimoPing < 1000) return;
        ultimoPing = ahora;
        HitResult h = mc.player.pick(256.0, 1.0f, false);
        if (h.getType() != HitResult.Type.BLOCK) {
            Hud.aviso("MARCADOR", "No hay nada que marcar ahí", new ItemStack(Items.BARRIER));
            return;
        }
        Vec3 v = h.getLocation();
        mc.player.connection.sendChat(String.format(Locale.ROOT, "%s %.1f %.1f %.1f", MARCA, v.x, v.y, v.z));
        agregar(v, mc.player.getGameProfile().getName());
    }

    private static void agregar(Vec3 v, String nombre) {
        pings.removeIf(p -> p.nombre().equals(nombre));
        pings.add(new Ping(v, nombre, Cfg.PALETA[1 + Math.floorMod(nombre.hashCode(), 7)], Util.getMillis()));
        Cliente.sonar(SoundEvents.NOTE_BLOCK_PLING.value(), 1.6f, 0.6f);
    }

    /** true = es un marcador (se oculta del chat). */
    static boolean recibir(String texto, UUID emisor) {
        if (!texto.contains(MARCA)) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !Cfg.b("ping")) return true;
        if (emisor != null && emisor.equals(mc.player.getUUID())) return true; // ya lo mostramos al lanzarlo
        Matcher m = P.matcher(texto);
        if (m.find()) {
            String nombre = "Alguien";
            if (emisor != null && mc.getConnection() != null) {
                var info = mc.getConnection().getPlayerInfo(emisor);
                if (info != null) nombre = info.getProfile().getName();
            }
            agregar(new Vec3(Double.parseDouble(m.group(1)), Double.parseDouble(m.group(2)), Double.parseDouble(m.group(3))), nombre);
            Hud.aviso("MARCADOR", nombre + " marcó un lugar", new ItemStack(Items.ENDER_EYE));
        }
        return true;
    }

    static void demo() {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Vec3 d = mc.player.position().add(mc.player.getLookAngle().scale(12));
        agregar(d, "Prueba");
    }

    // ---------- proyección mundo → pantalla ----------
    /** @return {x, y, enPantalla(1/0), distancia} en coordenadas virtuales del HUD */
    private static float[] proyectar(Vec3 p, int vw, int vh) {
        Minecraft mc = Minecraft.getInstance();
        Camera cam = mc.gameRenderer.getMainCamera();
        Vec3 v = p.subtract(cam.getPosition());
        Vector3f look = cam.getLookVector(), up = cam.getUpVector(), left = cam.getLeftVector();
        double z = v.x * look.x() + v.y * look.y() + v.z * look.z();
        double xr = -(v.x * left.x() + v.y * left.y() + v.z * left.z());
        double yu = v.x * up.x() + v.y * up.y() + v.z * up.z();
        double tanY = Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0);
        double aspecto = (double) mc.getWindow().getWidth() / mc.getWindow().getHeight();
        boolean delante = z > 0.05;
        double nx = delante ? xr / (z * tanY * aspecto) : -xr, ny = delante ? yu / (z * tanY) : -yu;
        boolean dentro = delante && Math.abs(nx) < 0.92 && Math.abs(ny) < 0.88;
        if (!dentro) {
            double k = Math.max(Math.abs(nx) / 0.9, Math.abs(ny) / 0.85);
            if (k < 1e-4) { nx = 0; ny = -0.85; k = 1; }
            nx /= k; ny /= k;
        }
        return new float[]{(float) (vw / 2.0 * (1 + nx)), (float) (vh / 2.0 * (1 - ny)), dentro ? 1 : 0, (float) v.length()};
    }

    // ---------- HUD ----------
    static void dibujar(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || mc.level == null || mc.options.hideGui || mc.options.renderDebug) return;
        var f = mc.font;
        int vw = Cfg.w(g), vh = Cfg.h(g);
        long ahora = Util.getMillis();
        boolean anim = Cfg.b("anim");

        // marcadores de amigos
        for (Ping pg : pings) {
            float[] s = proyectar(pg.pos(), vw, vh);
            float entra = Hud.atras((ahora - pg.t0()) / 400f);
            int x = (int) s[0], y = (int) s[1], c = pg.color();
            g.pose().pushPose();
            g.pose().translate(x, y, 50);
            g.pose().scale(entra, entra, 1);
            float onda = anim ? (ahora % 1400) / 1400f : 0;
            if (anim) g.renderOutline(-(int) (6 + onda * 18), -(int) (6 + onda * 18), (int) (12 + onda * 36), (int) (12 + onda * 36), ((int) ((1 - onda) * 120) << 24) | (c & 0xFFFFFF));
            g.pose().pushPose();
            g.pose().mulPose(Axis.ZP.rotationDegrees(45));
            g.fill(-5, -5, 5, 5, 0xFF0A0A0E);
            g.renderOutline(-5, -5, 10, 10, c);
            g.fill(-2, -2, 2, 2, c);
            g.pose().popPose();
            Efectos.item3d(g, new ItemStack(Items.ENDER_EYE), 0, -18, 5, (ahora / 8) % 360, 15);
            var txt = Hud.txt(pg.nombre() + "  " + (int) s[3] + " m");
            g.drawString(f, txt, -f.width(txt) / 2, 10, c, true);
            g.pose().popPose();
        }

        // flecha hacia tu última muerte
        if (Cfg.b("guia") && muerte != null && !p.isDeadOrDying()) {
            int cx = vw / 2, cy = vh / 2;
            if (!muerteDim.equals(dimActual())) {
                var t = Hud.txt("☠ Tu muerte fue en " + muerteDim.substring(muerteDim.indexOf(':') + 1).replace('_', ' '));
                Hud.sombra(g, cx - f.width(t) / 2 - 6, vh - 64, f.width(t) + 12, 14);
                g.drawString(f, t, cx - f.width(t) / 2, vh - 61, 0xFFC8C8D2, true);
                return;
            }
            double dx = muerte.x - p.getX(), dz = muerte.z - p.getZ(), dy = muerte.y - p.getY();
            float rel = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - p.getYRot());
            double dist = Math.sqrt(dx * dx + dz * dz + dy * dy);
            float latido = anim ? 1 + 0.12f * (float) Math.sin(ahora / 180.0) : 1;
            float aparece = Hud.atras((ahora - muerteT) / 700f);
            int R = 54;
            double a = Math.toRadians(rel);
            int ax = cx + (int) (Math.sin(a) * R), ay = cy - (int) (Math.cos(a) * R);
            g.pose().pushPose();
            g.pose().translate(ax, ay, 60);
            g.pose().mulPose(Axis.ZP.rotationDegrees(rel));
            g.pose().scale(latido * aparece, latido * aparece, 1);
            for (int r = 0; r < 11; r++) g.fill(-r, -11 + r, r + 1, -10 + r, 0xFFE0262B);
            g.fill(-2, 1, 3, 10, 0xFFE0262B);
            g.renderOutline(-3, 0, 7, 11, 0x66FFFFFF);
            g.pose().popPose();
            // etiqueta con calavera 3D
            String vert = dy > 6 ? "  ▲" : dy < -6 ? "  ▼" : "";
            var t = Hud.txt((int) dist + " m" + vert);
            int an = f.width(t) + 30, px = cx - an / 2, py = cy + R + 20;
            Hud.sombra(g, px, py, an, 18);
            g.renderOutline(px, py, an, 18, 0x66E0262B);
            Efectos.item3d(g, new ItemStack(Items.SKELETON_SKULL), px + 11, py + 9, 5, (ahora / 7) % 360, 10);
            g.drawString(f, t, px + 22, py + 5, 0xFFFFFFFF, true);
        }
    }

    // ---------- 3D: haces de luz en el mundo ----------
    static void mundo(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        List<Object[]> haces = new ArrayList<>();
        if (Cfg.b("guia_haz") && Cfg.b("guia") && muerte != null && muerteDim.equals(dimActual()))
            haces.add(new Object[]{muerte, new float[]{1f, 0.15f, 0.2f}});
        if (Cfg.b("ping_haz"))
            for (Ping p : pings) {
                int c = p.color();
                haces.add(new Object[]{p.pos(), new float[]{((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f}});
            }
        if (haces.isEmpty()) return;
        PoseStack ps = e.getPoseStack();
        Vec3 cam = e.getCamera().getPosition();
        var buf = mc.renderBuffers().bufferSource();
        for (Object[] h : haces) {
            Vec3 v = (Vec3) h[0];
            ps.pushPose();
            ps.translate(v.x - cam.x, v.y - cam.y, v.z - cam.z);
            BeaconRenderer.renderBeaconBeam(ps, buf, BEAM, e.getPartialTick(), 1.0f, mc.level.getGameTime(), 0, 200, (float[]) h[1], 0.12f, 0.18f);
            ps.popPose();
        }
        buf.endBatch();
    }
}
