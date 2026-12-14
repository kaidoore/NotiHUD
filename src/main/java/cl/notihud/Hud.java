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
    record Aviso(String titulo, String texto, String icono) {}
    record Muerte(String nombre, String causa, ResourceLocation cara) {}

    // colores del overlay
    private static final int FONDO = 0xFF0A0A0E, BLANCO = 0xFFFFFFFF, GRIS = 0xFFC8C8D2;
    private static final Style FUENTE = Style.EMPTY.withFont(new ResourceLocation("notihud", "hud"));
    private static final Deque<Aviso> cola = new ArrayDeque<>();
    private static final Deque<Muerte> muertes = new ArrayDeque<>();
    private static final List<Activo> activos = new ArrayList<>();
    record Activo(Aviso aviso, long inicio) {}
    static Muerte muerte;
    private static long inicioMuerte;
    private static final long DUR_AVISO = 5000, DUR_MUERTE = 6000;

    static void aviso(String t, String m, String i) { if (cola.size() < 20) cola.add(new Aviso(t, m, i)); }
    static void muerte(String n, String c, ResourceLocation cara) { muertes.add(new Muerte(n, c, cara)); }
    static Component txt(String s) { return Component.literal(s).withStyle(FUENTE); }

    static void dibujar(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;
        long ahora = Util.getMillis();
        if (muerte != null && ahora - inicioMuerte > DUR_MUERTE) muerte = null;
        if (muerte == null && !muertes.isEmpty()) { muerte = muertes.poll(); inicioMuerte = ahora; }
        activos.removeIf(x -> ahora - x.inicio() > DUR_AVISO);
        if (muerte == null && activos.size() < 3 && !cola.isEmpty()
                && (activos.isEmpty() || ahora - activos.get(activos.size() - 1).inicio() > 400))
            activos.add(new Activo(cola.poll(), ahora));

        if (muerte != null) dibujarMuerte(g, mc.font, ahora - inicioMuerte);
        boolean izq = Extras.on("izquierda");
        int y = izq ? 150 : 56; // bajo el minimapa / bajo los efectos de pocion
        for (Activo x : activos) y += dibujarAviso(g, mc.font, x.aviso(), ahora - x.inicio(), y, izq) + 6;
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
        int fuera = (int) ((1 - Math.min(entra, queda)) * (w + 20));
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
        if (aviso.icono() == null) g.renderItem(new ItemStack(Items.BELL), x + 7 + tiembla, y + 7);
        else g.drawString(f, txt(aviso.icono()), x + 15 - f.width(txt(aviso.icono())) / 2, y + 10,
                invertido ? FONDO : BLANCO, false);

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

    private static void dibujarMuerte(GuiGraphics g, Font f, long t) {
        int ancho = g.guiWidth(), alto = g.guiHeight();
        float entra = suave(t / 250f), queda = suave((DUR_MUERTE - t) / 500f);
        int franja = (int) (22 * entra * queda);
        g.fill(0, 0, ancho, franja, 0xFF000000);
        g.fill(0, alto - franja, ancho, alto, 0xFF000000);
        if (t < 500) g.fill(0, 0, ancho, alto, ((int) ((1 - t / 500f) * 140) << 24) | 0xB00000);

        Component titulo = txt(muerte.nombre().toUpperCase(Locale.ROOT) + " HA CAÍDO");
        Component causa = txt(muerte.causa());
        int w = Math.max(190, f.width(causa) + 40), h = 84, cx = ancho / 2;
        int tiembla = t < 700 ? (int) (Math.sin(t / 18.0) * 5 * (1 - t / 700f)) : 0;
        int x = cx - w / 2 + tiembla + (int) ((1 - queda) * ancho), y = Math.max(50, alto / 5), mx = x + w / 2;
        float escala = 1 + (1 - entra) * 0.8f;

        g.pose().pushPose();
        g.pose().translate(cx, y + h / 2f, 200);
        g.pose().scale(escala, escala, 1);
        g.pose().translate(-cx, -(y + h / 2f), 0);
        sombra(g, x, y, w, h);
        redondo(g, mx - 15, y + 5, 30, 30, BLANCO);
        redondo(g, mx - 14, y + 6, 28, 28, 0xFF222228);
        if (muerte.cara() != null) PlayerFaceRenderer.draw(g, muerte.cara(), mx - 12, y + 8, 24);
        else g.renderItem(new ItemStack(Items.SKELETON_SKULL), mx - 8, y + 12);

        float grande = Math.min(1.7f, (w - 12) / (float) f.width(titulo));
        g.pose().pushPose();
        g.pose().translate(mx, y + 40, 0);
        g.pose().scale(grande, grande, 1);
        int tx = -f.width(titulo) / 2;
        if (t < 600 || t % 1800 < 120) {
            g.drawString(f, titulo, tx - 2, 0, 0xFF00E5FF, false);
            g.drawString(f, titulo, tx + 2, 0, 0xFFFF0040, false);
        }
        g.drawString(f, titulo, tx, 0, BLANCO, true);
        g.pose().popPose();

        int linea = (int) ((w - 32) / 2 * suave((t - 250) / 700f));
        g.fill(mx - linea, y + 60, mx + linea, y + 61, 0xFFE0262B);
        g.drawString(f, causa, mx - f.width(causa) / 2, y + 68, GRIS, true);
        g.pose().popPose();
    }
}
