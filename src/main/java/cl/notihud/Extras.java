package cl.notihud;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import org.lwjgl.glfw.GLFW;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public class Extras {
    private static final Properties cfg = new Properties();
    private static final Path ARCHIVO = FMLPaths.CONFIGDIR.get().resolve("notihud.properties");
    private static final Map<String, Integer> muertes = new HashMap<>();
    private static final Set<String> gastados = new HashSet<>();
    private static String banner = "", sub = "", dimension = "";
    private static long inicioBanner, dia = -1;
    private static boolean muerto;
    private static int tic;

    static boolean on(String k) { return Boolean.parseBoolean(cfg.getProperty(k, "false")); }
    static int contarMuerte(String n) { return muertes.merge(n, 1, Integer::sum); }

    static void iniciar() {
        for (String k : new String[]{"panel", "equipo", "vida_baja", "titulos"}) cfg.setProperty(k, "true");
        cfg.setProperty("izquierda", "false");
        try (Reader r = Files.newBufferedReader(ARCHIVO)) { cfg.load(r); } catch (IOException e) { guardar(); }
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) tick();
        });
        MinecraftForge.EVENT_BUS.addListener((InputEvent.Key e) -> tecla(e.getKey(), e.getAction()));
        MinecraftForge.EVENT_BUS.addListener((RenderGuiEvent.Post e) -> dibujar(e.getGuiGraphics()));
    }

    private static void guardar() {
        try (Writer w = Files.newBufferedWriter(ARCHIVO)) { cfg.store(w, "NotiHUD"); } catch (IOException ignored) {}
    }

    // F8 cambia de lado, F9 muestra u oculta panel y equipo
    private static void tecla(int k, int accion) {
        if (accion != GLFW.GLFW_PRESS || Minecraft.getInstance().screen != null) return;
        if (k == GLFW.GLFW_KEY_F8) cfg.setProperty("izquierda", String.valueOf(!on("izquierda")));
        else if (k == GLFW.GLFW_KEY_F9) {
            String v = String.valueOf(!on("panel"));
            cfg.setProperty("panel", v);
            cfg.setProperty("equipo", v);
        } else return;
        guardar();
    }

    private static void titulo(String t, String s) {
        if (!on("titulos")) return;
        banner = t;
        sub = s;
        inicioBanner = Util.getMillis();
        Cliente.sonar(SoundEvents.NOTE_BLOCK_BELL.value(), 0.6f, 0.6f);
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || mc.level == null) {
            dia = -1;
            dimension = "";
            muertes.clear();
            gastados.clear();
            return;
        }
        tic++;

        long hoy = mc.level.getDayTime() / 24000 + 1;
        if (dia != -1 && hoy > dia) titulo("DÍA " + hoy, "sobrevive");
        dia = hoy;

        var d = p.level().dimension();
        String dim = d == Level.NETHER ? "EL NETHER" : d == Level.END ? "EL END" : "EL MUNDO";
        if (!dimension.isEmpty() && !dim.equals(dimension)) titulo(dim, "has entrado a");
        dimension = dim;

        boolean ahora = p.isDeadOrDying();
        if (ahora && !muerto) {
            BlockPos b = p.blockPosition();
            Hud.aviso("TU MUERTE", "X " + b.getX() + "  Y " + b.getY() + "  Z " + b.getZ() + "  (" + dim + ")", "!");
        }
        muerto = ahora;

        if (on("vida_baja") && !ahora && p.getHealth() <= 6 && !p.isCreative() && !p.isSpectator() && tic % 20 == 0)
            Cliente.sonar(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.6f, 0.8f);

        // aviso de equipo por romperse (una vez por objeto)
        if (tic % 40 == 0) {
            for (ItemStack s : equipo()) {
                if (!s.isDamageableItem()) continue;
                String n = s.getHoverName().getString();
                if (porcentaje(s) > 10) gastados.remove(n);
                else if (gastados.add(n)) Hud.aviso("SE VA A ROMPER", n + " (" + porcentaje(s) + "%)", "!");
            }
        }
    }

    private static List<ItemStack> equipo() {
        var p = Minecraft.getInstance().player;
        List<ItemStack> l = new ArrayList<>();
        for (int i = 3; i >= 0; i--) l.add(p.getInventory().armor.get(i));
        l.add(p.getMainHandItem());
        l.add(p.getOffhandItem());
        l.removeIf(ItemStack::isEmpty);
        return l;
    }

    private static int porcentaje(ItemStack s) {
        return 100 * (s.getMaxDamage() - s.getDamageValue()) / s.getMaxDamage();
    }

    private static void dibujar(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || mc.level == null || mc.getConnection() == null
                || mc.options.hideGui || mc.options.renderDebug) return;
        var f = mc.font;
        int w = g.guiWidth(), h = g.guiHeight();

        if (on("vida_baja") && p.getHealth() <= 6 && !p.isCreative() && !p.isSpectator()) {
            int a = (int) (60 + 50 * Math.sin(Util.getMillis() / 160.0));
            for (int i = 0; i < 10; i++)
                g.renderOutline(i * 2, i * 2, w - i * 4, h - i * 4, ((a * (10 - i) / 10) << 24) | 0xE0262B);
        }

        int base = h - 6;
        if (on("panel")) {
            long hora = (mc.level.getDayTime() + 6000) % 24000;
            var yo = mc.getConnection().getPlayerInfo(p.getUUID());
            var linea1 = Hud.txt("DÍA " + dia + "  ·  " + String.format("%02d:%02d", hora / 1000, hora % 1000 * 60 / 1000));
            var linea2 = Hud.txt(mc.getConnection().getOnlinePlayers().size() + " en línea  ·  "
                    + (yo == null ? 0 : yo.getLatency()) + " ms  ·  " + mc.getFps() + " fps");
            int an = Math.max(f.width(linea1), f.width(linea2)) + 14;
            Hud.sombra(g, w - an - 6, base - 27, an, 26);
            g.drawString(f, linea1, w - an + 1, base - 23, 0xFFFFFFFF, true);
            g.fill(w - an + 1, base - 13, w - 13, base - 12, 0x59FFFFFF);
            g.drawString(f, linea2, w - an + 1, base - 10, 0xFFC8C8D2, true);
            base -= 32;
        }
        if (on("equipo")) {
            List<ItemStack> l = equipo();
            for (int i = l.size() - 1; i >= 0; i--) {
                ItemStack s = l.get(i);
                base -= 20;
                Hud.sombra(g, w - 54, base, 48, 18);
                g.renderItem(s, w - 52, base + 1);
                int pc = s.isDamageableItem() ? porcentaje(s) : -1;
                String t = pc < 0 ? "x" + s.getCount() : pc + "%";
                g.drawString(f, Hud.txt(t), w - 33, base + 5, pc >= 0 && pc <= 10 ? 0xFFFF5555 : 0xFFFFFFFF, true);
            }
        }

        long t = Util.getMillis() - inicioBanner;
        if (t < 3500 && Hud.muerte == null && !banner.isEmpty()) {
            float ver = Math.min(Hud.suave(t / 400f), Hud.suave((3500 - t) / 500f));
            int y = h / 4, medio = (int) (70 * ver);
            g.fill(w / 2 - medio, y + 22, w / 2 + medio, y + 23, 0xFFFFFFFF);
            if (ver > 0.3f) {
                var chico = Hud.txt(sub);
                g.drawString(f, chico, w / 2 - f.width(chico) / 2, y + 27, 0xFFC8C8D2, true);
                var grande = Hud.txt(banner);
                g.pose().pushPose();
                g.pose().translate(w / 2f, y, 0);
                g.pose().scale(2, 2, 1);
                g.drawString(f, grande, -f.width(grande) / 2, 0, 0xFFFFFFFF, true);
                g.pose().popPose();
            }
        }
    }
}
