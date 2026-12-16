package cl.notihud;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.*;

public class Hud {
    record Aviso(String titulo, String texto, ItemStack icono) {}
    record Epico(String titulo, String texto, ItemStack icono) {}
    private static final Deque<Epico> epicos = new ArrayDeque<>();
    private static Epico epico;
    private static long inicioEpico;
    static void epico(String t, String m, ItemStack i) { epicos.add(new Epico(t, m, i)); }
    record Muerte(String nombre, String causa, ResourceLocation cara) {}

    // colores del overlay
    private static final int FONDO = 0xFF0A0A0E, BLANCO = 0xFFFFFFFF, GRIS = 0xFFC8C8D2;
    private static final Style FUENTE = Style.EMPTY.withFont(new ResourceLocation("notihud", "hud"));
    private static final Deque<Aviso> cola = new ArrayDeque<>();
    private static final Deque<Muerte> muertes = new ArrayDeque<>();
    private static final List<Activo> activos = new ArrayList<>();
    static class Activo {
        final Aviso aviso; final long inicio; float y = -1; int h = 30;
        Activo(Aviso a, long i) { aviso = a; inicio = i; }
    }
    static Muerte muerte;
    private static long inicioMuerte;
    private static final long DUR_AVISO = 5000, DUR_MUERTE = 6000;

    static void aviso(String t, String m, ItemStack i) { if (cola.size() < 20) cola.add(new Aviso(t, m, i)); }
    static void muerte(String n, String c, ResourceLocation cara) { muertes.add(new Muerte(n, c, cara)); }
    static Component txt(String s) { return Component.literal(s).withStyle(FUENTE); }

    static void dibujar(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;
        long ahora = Util.getMillis();
        if (muerte != null && ahora - inicioMuerte > DUR_MUERTE) muerte = null;
        if (muerte == null && !muertes.isEmpty()) { muerte = muertes.poll(); inicioMuerte = ahora; }
        activos.removeIf(x -> ahora - x.inicio > DUR_AVISO);
        if (muerte == null && activos.size() < 3 && !cola.isEmpty()
                && (activos.isEmpty() || ahora - activos.get(activos.size() - 1).inicio > 400))
            activos.add(new Activo(cola.poll(), ahora));

        if (epico != null && ahora - inicioEpico > 5000) epico = null;
        if (muerte == null && epico == null && !epicos.isEmpty()) { epico = epicos.poll(); inicioEpico = ahora; }
        if (muerte != null) Efectos.muerte(g, mc.font, muerte, ahora - inicioMuerte);
        if (epico != null) Efectos.epico(g, mc.font, epico, ahora - inicioEpico);
        boolean izq = Extras.on("izquierda");
        int y = izq ? 150 : 56; // bajo el minimapa / bajo los efectos de pocion
        for (Activo x : activos) { // al irse uno, los demas se deslizan a su sitio
            if (x.y < 0) x.y = y;
            x.y += (y - x.y) * 0.2f;
            x.h = dibujarAviso(g, mc.font, x.aviso, ahora - x.inicio, (int) x.y, izq);
            y += x.h + 6;
        }
    }

    // entra pasandose un poco y vuelve (rebote)
    static float atras(float x) {
        x = Math.max(0, Math.min(1, x)) - 1;
        return 1 + 2.70158f * x * x * x + 1.70158f * x * x;
    }

    static float suave(float x) {
        x = Math.max(0, Math.min(1, x));
        return 1 - (1 - x) * (1 - x) * (1 - x);
    }

    // rectangulo de esquinas redondeadas
    static void redondo(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x + 2, y, x + w - 2, y + h, c);
        g.fill(x, y + 2, x + 2, y + h - 2, c);
        g.fill(x + w - 2, y + 2, x + w, y + h - 2, c);
        g.fill(x + 1, y + 1, x + 2, y + 2, c);
        g.fill(x + 1, y + h - 2, x + 2, y + h - 1, c);
        g.fill(x + w - 2, y + 1, x + w - 1, y + 2, c);
        g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, c);
    }

    static void sombra(GuiGraphics g, int x, int y, int w, int h) {
        redondo(g, x + 1, y + 3, w + 2, h + 1, 0x40000000);
        redondo(g, x, y + 2, w, h, 0x60000000);
        redondo(g, x, y, w, h, FONDO);
    }

    private static int dibujarAviso(GuiGraphics g, Font f, Aviso aviso, long t, int y0, boolean izq) {
        int ancho = g.guiWidth();
        List<FormattedCharSequence> lineas = f.split(txt(aviso.texto()), Math.min(150, ancho / 3));
        int largo = f.width(txt(aviso.titulo()));
        for (FormattedCharSequence l : lineas) largo = Math.max(largo, f.width(l));
        int w = largo + 48, h = Math.max(30, 20 + lineas.size() * 10);

        float entra = suave(t / 350f), queda = suave((DUR_AVISO - t) / 350f);
        // como la campanita del overlay: aparece, tiembla, se expande y al final se va al lado
        float abre = suave((t - 700) / 450f);
        int actual = 30 + (int) ((w - 30) * abre);
        int fuera = (int) ((t < 1000 ? 1 - atras(t / 500f) : 1 - queda) * (w + 20));
        int x = izq ? 6 - fuera : ancho - actual - 6 + fuera;
        int y = y0;
        // latido doble con colores invertidos
        long fin = DUR_AVISO - t;
        boolean invertido = (t > 350 && t < 750 && (t - 350) / 100 % 2 == 0)
                || (fin > 350 && fin < 750 && (fin - 350) / 100 % 2 == 0);

        sombra(g, x, y, actual, h);
        redondo(g, x + 4, y + 4, 22, 22, BLANCO);
        redondo(g, x + 5, y + 5, 20, 20, invertido ? BLANCO : 0xFF222228);
        int tiembla = t < 700 ? (int) (Math.sin(t / 35.0) * 2) : 0;
        if (invertido) g.fill(x + 7, y + 7, x + 23, y + 23, 0x33FFFFFF);
        float pop = t < 700 ? 1 + 0.45f * (float) Math.sin(Math.min(1, t / 700f) * Math.PI) : 1;
        g.pose().pushPose();
        g.pose().translate(x + 15 + tiembla, y + 15, 0);
        g.pose().scale(pop, pop, 1);
        g.renderItem(aviso.icono(), -8, -8);
        g.pose().popPose();

        if (abre > 0) {
            g.enableScissor(x + 28, y, x + actual - 2, y + h);
            g.fill(x + 32, y + 4, x + 33, y + h - 4, 0x59FFFFFF);
            boolean glitch = t > 1150 && t < 1300;
            if (glitch) {
                g.drawString(f, txt(aviso.titulo()), x + 37, y + 5, 0xFF00E5FF, false);
                g.drawString(f, txt(aviso.titulo()), x + 41, y + 5, 0xFFFF0040, false);
            }
            g.drawString(f, txt(aviso.titulo()), x + 39, y + 5, BLANCO, true);
            int ly = y + 16;
            for (FormattedCharSequence l : lineas) { g.drawString(f, l, x + 39, ly, GRIS, true); ly += 10; }
            g.fill(x + 39, y + h - 3, x + 39 + (int) (largo * suave((t - 900) / 700f)), y + h - 2, BLANCO);
            g.disableScissor();
        }
        float glow = Math.max(1 - t / 700f, 1 - fin / 700f);
        if (glow > 0) {
            int a = (int) (glow * 150);
            g.renderOutline(x - 1, y - 1, actual + 2, h + 2, (a << 24) | 0xFFFFFF);
            g.renderOutline(x - 2, y - 2, actual + 4, h + 4, ((a / 3) << 24) | 0xFFFFFF);
        }
        return h;
    }
}
