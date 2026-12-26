package cl.notihud;

import net.minecraft.client.gui.GuiGraphics;

import java.util.*;
import java.util.function.Consumer;

/** Todas las opciones personalizables, con sus valores por defecto. La pantalla de ajustes se arma sola desde esta lista. */
public class Cfg {
    record Op(String k, String nombre, String tipo, String def, int min, int max, String[] ops, int sec) {}

    static final String[] SECCIONES = {"GENERAL", "AVISOS", "PANEL", "SEGUIMIENTO", "MUERTE Y PING", "EXTRAS", "RULETA", "CHAT"};
    static final String[] ESQ = {"der-arriba", "izq-arriba", "der-abajo", "izq-abajo", "centro-arriba"};
    static final String[] ESQ_NOMBRE = {"Derecha arriba", "Izquierda arriba", "Derecha abajo", "Izquierda abajo", "Centro arriba"};
    static final int[] PALETA = {0xFFFFFFFF, 0xFFFFC83D, 0xFFE0262B, 0xFF00E5FF, 0xFF55FF88, 0xFFB66DFF, 0xFFFF7AC8, 0xFFFF8A3D};
    static final int[] FONDOS = {0xFF0A0A0E, 0xFF0A1022, 0xFF1C0A12, 0xFF0A1A12, 0xFF15151B};
    static final List<Op> OPS = new ArrayList<>();

    private static void b(String k, String n, boolean d, int sec) { OPS.add(new Op(k, n, "b", String.valueOf(d), 0, 1, null, sec)); }
    private static void i(String k, String n, int d, int min, int max, int sec) { OPS.add(new Op(k, n, "i", String.valueOf(d), min, max, null, sec)); }
    private static void e(String k, String n, String d, String[] ops, int sec) { OPS.add(new Op(k, n, "e", d, 0, ops.length - 1, ops, sec)); }
    private static void c(String k, String n, int d, int sec) { OPS.add(new Op(k, n, "c", String.valueOf(d), 0, PALETA.length, null, sec)); }

    static {
        i("escala", "Tamaño del HUD (%)", 100, 50, 200, 0);
        b("escala_auto", "Ajustar a la resolución", true, 0);
        c("acento", "Color de acento (el último es arcoíris)", 0, 0);
        c("fondo", "Color del fondo", 0, 0);
        i("fondo_op", "Opacidad del fondo (%)", 94, 30, 100, 0);
        i("sonidos", "Volumen de sonidos (%)", 100, 0, 100, 0);
        i("margen", "Margen respecto a los bordes (px)", 14, 0, 60, 0);
        b("anim", "Animaciones suaves", true, 0);
        b("efectos3d", "Objetos 3D que giran", true, 0);

        b("avisos", "Avisos del servidor", true, 1);
        e("avisos_pos", "Posición de los avisos", "der-arriba", ESQ, 1);
        i("avisos_y", "Separación del borde (px)", 56, 0, 300, 1);
        i("avisos_dur", "Duración (segundos)", 5, 2, 12, 1);
        i("avisos_max", "Avisos a la vez", 3, 1, 5, 1);
        b("alertas_mod", "Alertas de mods con estilo NotiHUD", true, 1);
        b("chat_solo", "Dejar en el chat lo que parezca chat", true, 1);
        i("misiones_otros_min", "Misiones de otros: nivel mínimo (7 = ocultar)", 3, 1, 7, 1);
        b("ocultar_toasts", "Ocultar cartelitos originales", true, 1);

        b("panel", "Panel de día/hora/ping", true, 2);
        b("equipo", "Durabilidad del equipo", true, 2);
        e("panel_pos", "Posición del panel", "der-abajo", ESQ, 2);
        b("tab", "Lista de jugadores (Tab)", true, 2);
        b("jefes", "Barra de jefes propia", true, 2);

        b("seguir", "Mostrar misiones seguidas", true, 3);
        e("seguir_pos", "Posición del seguimiento", "izq-arriba", ESQ, 3);
        i("seguir_y", "Separación del borde (px)", 150, 0, 300, 3);
        i("seguir_max", "Misiones seguidas a la vez", 3, 1, 5, 3);

        b("muerte_tarjeta", "Tarjeta al morir alguien", true, 4);
        b("guia", "Flecha hacia tu última muerte", true, 4);
        b("guia_haz", "Haz de luz en tu muerte", true, 4);
        b("ping", "Marcar lugares (tecla V)", true, 4);
        i("ping_dur", "Duración del marcador (s)", 12, 3, 30, 4);
        b("ping_haz", "Haz de luz en los marcadores", true, 4);

        b("titulos", "Títulos de día/dimensión", true, 5);
        b("vida_baja", "Alerta de vida baja", true, 5);

        b("chat_nh", "Chat con diseño NotiHUD", true, 7);
        i("chat_ancho", "Ancho del chat (px)", 300, 160, 600, 7);
        i("chat_lineas", "Líneas visibles (cerrado)", 7, 3, 16, 7);
        i("chat_tiempo", "Segundos hasta ocultarse", 10, 3, 60, 7);
        i("chat_escala", "Tamaño del chat (%)", 100, 60, 160, 7);
        b("chat_cabezas", "Cabezas de jugadores", true, 7);
        b("chat_hora", "Mostrar la hora", false, 7);

        b("ruleta_mover", "Mover y reducir la ruleta de Dedsafio", true, 6);
        i("ruleta_x", "Posición horizontal (% de la pantalla)", 88, 0, 100, 6);
        i("ruleta_y", "Posición vertical (% de la pantalla)", 24, 0, 100, 6);
        i("ruleta_esc", "Tamaño de la ruleta (%)", 55, 20, 150, 6);
        b("ruleta_escenas", "Escenas a pantalla completa (nutria, calavera, Revill) intactas", true, 6);
        b("ruleta_mini", "Usar siempre la versión mini", false, 6);
        i("ruleta_guias", "Ruletas de guía: 0 siempre · 1 una vez · 2 nunca", 1, 0, 2, 6);
    }

    static String def(String k) { for (Op o : OPS) if (o.k().equals(k)) return o.def(); return ""; }
    static String s(String k) { return Extras.get(k, def(k)); }
    static boolean b(String k) { return Boolean.parseBoolean(s(k)); }
    static int i(String k) { try { return Integer.parseInt(s(k)); } catch (Exception e) { return Integer.parseInt(def(k)); } }
    static void set(String k, String v) { Extras.setRapido(k, v); }

    static int acento() {
        int idx = i("acento");
        if (idx >= PALETA.length) { // arcoíris
            float h = (System.currentTimeMillis() % 6000) / 6000f;
            return 0xFF000000 | net.minecraft.util.Mth.hsvToRgb(h, 0.6f, 1f);
        }
        return PALETA[Math.max(0, idx)];
    }

    static int acento(int alfa) { return (alfa << 24) | (acento() & 0xFFFFFF); }

    static int fondo() {
        int c = FONDOS[Math.max(0, Math.min(FONDOS.length - 1, i("fondo")))];
        return ((int) (i("fondo_op") * 2.55f) << 24) | (c & 0xFFFFFF);
    }

    static float volumen() { return i("sonidos") / 100f; }

    // ----- ajuste a resolución: todo el HUD se dibuja en una "pantalla virtual" escalada -----
    static float escala(GuiGraphics g) {
        float auto = b("escala_auto") ? Math.max(0.75f, Math.min(1.3f, g.guiHeight() / 480f)) : 1f;
        return Math.max(0.3f, i("escala") / 100f * auto);
    }
    static int w(GuiGraphics g) { return (int) (g.guiWidth() / escala(g)); }
    static int h(GuiGraphics g) { return (int) (g.guiHeight() / escala(g)); }

    /** Recorte (scissor) correcto aunque el HUD esté escalado. */
    static void sc(GuiGraphics g, int x0, int y0, int x1, int y1) {
        var m = g.pose().last().pose();
        var a = m.transformPosition(new org.joml.Vector3f(x0, y0, 0));
        var b = m.transformPosition(new org.joml.Vector3f(x1, y1, 0));
        g.enableScissor(Math.round(a.x), Math.round(a.y), Math.round(b.x), Math.round(b.y));
    }

    /** Recorte en coordenadas normales de pantalla (sin escala del HUD). */
    static void sc2(GuiGraphics g, int x0, int y0, int x1, int y1) { g.enableScissor(x0, y0, x1, y1); }

    static void escalado(GuiGraphics g, Consumer<GuiGraphics> dibujo) {
        float es = escala(g);
        g.pose().pushPose();
        g.pose().scale(es, es, 1f);
        try { dibujo.accept(g); } finally { g.pose().popPose(); }
    }

    /** Esquina → coordenadas. off es la separación vertical desde el borde (arriba o abajo). */
    static int alfa(int color, float a) { return (((int) ((color >>> 24) * Math.max(0f, Math.min(1f, a)))) << 24) | (color & 0xFFFFFF); }

    static int mezcla(int c1, int c2, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a = (int) ((c1 >>> 24) + ((c2 >>> 24) - (c1 >>> 24)) * t), r = (int) (((c1 >> 16) & 255) + (((c2 >> 16) & 255) - ((c1 >> 16) & 255)) * t);
        int g = (int) (((c1 >> 8) & 255) + (((c2 >> 8) & 255) - ((c1 >> 8) & 255)) * t), b = (int) ((c1 & 255) + ((c2 & 255) - (c1 & 255)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    static int[] pos(String pos, int ancho, int alto, int off, int vw, int vh) {
        int m = i("margen"), ex = Math.max(0, off - 6);
        int x = pos.startsWith("izq") ? m : pos.startsWith("centro") ? (vw - ancho) / 2 : vw - ancho - m;
        int y = pos.endsWith("abajo") ? vh - alto - Math.min(m + ex, vh / 3) : Math.min(m + ex, Math.max(0, vh - alto));
        return new int[]{x, y};
    }
}
