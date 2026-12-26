package cl.notihud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.Util;

import java.util.*;

/** Misiones que el jugador decide seguir: aparecen en pantalla con su progreso, sin abrir el menú. */
public class Tracker {
    private static final Map<Integer, Float> suave = new HashMap<>();

    static List<Integer> ids() {
        List<Integer> l = new ArrayList<>();
        for (String x : Extras.get("seguidas", "").split(",")) if (!x.isBlank()) l.add(Integer.parseInt(x.trim()));
        return l;
    }

    static boolean sigue(int id) { return ids().contains(id); }

    static void alternar(int id) {
        List<Integer> l = ids();
        if (!l.remove((Integer) id)) {
            l.add(id);
            while (l.size() > Cfg.i("seguir_max")) l.remove(0);
        }
        Extras.set("seguidas", String.join(",", l.stream().map(String::valueOf).toList()));
        Misiones.pedir(); // refresca ya el progreso
        Cliente.sonar(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.6f, 0.4f);
    }

    static void dibujar(GuiGraphics g) {
        if (!Cfg.b("seguir")) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.options.renderDebug) return;
        Set<Integer> rec = Misiones.reclamadas();
        List<Misiones.Mision> l = new ArrayList<>();
        for (int id : ids())
            for (var m : Datos.TODAS) if (m.id() == id && !rec.contains(id) && Misiones.disponible(m)) l.add(m);
        if (l.isEmpty()) return;
        Font f = mc.font;
        int vw = Cfg.w(g), vh = Cfg.h(g), an = 156, alto = 34, sep = 4;
        int[] xy = Cfg.pos(Cfg.s("seguir_pos"), an, l.size() * (alto + sep) - sep, Cfg.i("seguir_y"), vw, vh);
        long ahora = Util.getMillis();
        for (int i = 0; i < l.size(); i++) {
            var m = l.get(i);
            int x = xy[0], y = xy[1] + i * (alto + sep);
            long prog = Misiones.progreso(m);
            boolean lista = prog >= m.meta();
            float objetivo = Math.min(1f, prog / (float) m.meta());
            float v = suave.merge(m.id(), 0f, (a, b) -> a);
            v += (objetivo - v) * (Cfg.b("anim") ? 0.12f : 1f);
            suave.put(m.id(), v);
            int pulso = lista ? (int) (150 + 100 * Math.sin(ahora / 160.0)) : 0;
            int borde = lista ? 0xFF000000 | (pulso << 16) | ((pulso * 200 / 255) << 8) | 0x3D : Cfg.acento(0x66);
            Hud.sombra(g, x, y, an, alto);
            g.renderOutline(x, y, an, alto, borde);
            g.fill(x, y + 3, x + 2, y + alto - 3, lista ? 0xFFFFC83D : Cfg.acento());
            Efectos.item3d(g, Misiones.icono(m), x + 18, y + 17, 8, (float) Math.sin(ahora / 700.0 + i) * 30f, 12f);
            Cfg.sc(g, x + 32, y, x + an - 4, y + alto);
            g.drawString(f, Hud.txt(m.titulo().toUpperCase(Locale.ROOT)), x + 34, y + 4, 0xFFFFFFFF, true);
            Cfg.sc(g, x + 32, y, x + an - 4, y + alto);
            var txt = Hud.txt(lista ? "¡LISTA!  ·  abre el menú" : Misiones.fmt(m, Math.min(prog, m.meta())) + " / " + Misiones.fmt(m, m.meta()));
            g.drawString(f, txt, x + 34, y + 14, lista ? 0xFFFFC83D : 0xFFC8C8D2, true);
            g.disableScissor();
            g.disableScissor();
            int bx = x + 34, bw = an - 42;
            g.fill(bx, y + 26, bx + bw, y + 29, 0xFF2A2A32);
            g.fill(bx, y + 26, bx + (int) (bw * v), y + 29, lista ? 0xFFFFC83D : Cfg.acento());
            if (!lista && Cfg.b("anim")) { // brillo que recorre la barra
                int brillo = bx + (int) ((ahora / 15 % (bw + 20)) - 10);
                g.fill(Math.max(bx, brillo), y + 26, Math.min(bx + (int) (bw * v), brillo + 8), y + 29, 0x66FFFFFF);
            }
        }
    }
}
