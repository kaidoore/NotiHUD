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
    private static final Set<String> gastados = new HashSet<>();
    private static String banner = "", sub = "", dimension = "";
    private static long inicioBanner, dia = -1;
    private static boolean muerto;
    private static int tic;
    private static final String[] FRASES = {"Sobrevive.", "La noche no perdona.", "Un día más, un riesgo más.",
            "No confíes en el silencio.", "¿Llegarán todos al próximo?", "Revisa tu comida.",
            "Algo te está observando.", "Hoy puede ser el último.", "Cuida tus espaldas.", "Las leyendas no mueren fácil."};

    static String get(String k, String d) { return cfg.getProperty(k, d); }
    static void set(String k, String v) { cfg.setProperty(k, v); guardar(); }
    static void setRapido(String k, String v) { cfg.setProperty(k, v); }
    static void flush() { guardar(); }
    static boolean on(String k) { return Boolean.parseBoolean(cfg.getProperty(k, "false")); }
    static int contarMuerte(String n) {
        int v = Integer.parseInt(cfg.getProperty("muertes." + n, "0")) + 1;
        cfg.setProperty("muertes." + n, String.valueOf(v));
        guardar();
        return v;
    }

    static List<Map.Entry<String, Integer>> ranking() {
        Map<String, Integer> m = new HashMap<>();
        for (String k : cfg.stringPropertyNames())
            if (k.startsWith("muertes.")) m.put(k.substring(8), Integer.parseInt(cfg.getProperty(k)));
        List<Map.Entry<String, Integer>> l = new ArrayList<>(m.entrySet());
        l.sort((a, b) -> b.getValue() - a.getValue());
        return l;
    }

    // dias sin morir, guardado por servidor
    private static long racha(long hoy) {
        var s = Minecraft.getInstance().getCurrentServer();
        String k = "racha." + (s == null ? "local" : s.ip);
        if (cfg.getProperty(k) == null || muerto) { cfg.setProperty(k, String.valueOf(hoy)); guardar(); }
        return Math.max(0, hoy - Long.parseLong(cfg.getProperty(k)));
    }

    static void iniciar() {
        for (String k : new String[]{"panel", "equipo", "vida_baja", "titulos", "ocultar_toasts", "tab"}) cfg.setProperty(k, "true");
        cfg.setProperty("izquierda", "false");
        try (Reader r = Files.newBufferedReader(ARCHIVO)) { cfg.load(r); } catch (IOException e) { guardar(); }
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) Cliente.seguro(Extras::tick);
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent e) -> {
            if (e.phase == TickEvent.Phase.START && on("ocultar_toasts")) Minecraft.getInstance().getToasts().clear();
        });
        MinecraftForge.EVENT_BUS.addListener((InputEvent.Key e) -> tecla(e.getKey(), e.getAction()));
        MinecraftForge.EVENT_BUS.addListener((RenderGuiEvent.Post e) -> Cliente.seguro(() -> dibujar(e.getGuiGraphics())));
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

    static void titulo(String t, String s) {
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
            gastados.clear();
            return;
        }
        tic++;

        long hoy = mc.level.getDayTime() / 24000 + 1;
        if (dia != -1 && hoy > dia) titulo("DÍA " + hoy, FRASES[(int) (Math.random() * FRASES.length)]);
        dia = hoy;

        var d = p.level().dimension();
        String dim = d == Level.NETHER ? "EL NETHER" : d == Level.END ? "EL END" : "EL MUNDO";
        if (!dimension.isEmpty() && !dim.equals(dimension)) titulo(dim, "Has entrado a una nueva dimensión.");
        dimension = dim;

        boolean ahora = p.isDeadOrDying();
        if (ahora && !muerto) {
            BlockPos b = p.blockPosition();
            Hud.aviso("TU MUERTE", "X " + b.getX() + "  Y " + b.getY() + "  Z " + b.getZ() + "  (" + dim + ")", new ItemStack(net.minecraft.world.item.Items.COMPASS));
        }
        muerto = ahora;
        racha(hoy);

        if (on("vida_baja") && !ahora && p.getHealth() <= 6 && !p.isCreative() && !p.isSpectator() && tic % 20 == 0)
            Cliente.sonar(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.6f, 0.8f);

        // aviso de equipo por romperse (una vez por objeto)
        if (tic % 40 == 0) {
            for (ItemStack s : equipo()) {
                if (!s.isDamageableItem()) continue;
                String n = s.getHoverName().getString();
                if (porcentaje(s) > 10) gastados.remove(n);
                else if (gastados.add(n)) Hud.aviso("SE VA A ROMPER", n + " (" + porcentaje(s) + "%)", new ItemStack(net.minecraft.world.item.Items.ANVIL));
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
        int max = s.getMaxDamage();
        return max <= 0 ? 100 : Math.max(0, 100 * (max - s.getDamageValue()) / max);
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
            var linea1 = Hud.txt("DÍA " + dia + "  ·  " + String.format("%02d:%02d", hora / 1000, hora % 1000 * 60 / 1000)
                    + "  ·  racha " + racha(dia));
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
                if (pc >= 0) g.fill(w - 52, base + 15, w - 52 + 16 * pc / 100, base + 16,
                        pc > 50 ? 0xFF55FF88 : pc > 20 ? 0xFFFFC83D : 0xFFFF5555);
            }
        }

        long t = Util.getMillis() - inicioBanner;
        if (t < 4500 && Hud.muerte == null && !banner.isEmpty()) {
            Efectos.dia(g, f, banner, sub, t);
        }
    }
}
