package cl.notihud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.*;

public class PantallaMisiones extends Screen {
    private static final String[] CATS = {"TODAS", "SUPERVIVENCIA", "COMBATE", "JEFES", "EXPLORACIÓN", "OFICIOS"};
    private record Zona(int x, int y, int w, int h, Runnable r) {
        boolean dentro(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }
    private final List<Zona> zonas = new ArrayList<>();
    private final long abierto = System.currentTimeMillis();
    private int cat, scroll, ly0, ly1;

    PantallaMisiones() { super(Component.literal("Misiones")); }

    @Override protected void init() { Misiones.pedir(); }
    @Override public boolean isPauseScreen() { return false; }

    private List<Misiones.Mision> lista() {
        List<Misiones.Mision> l = new ArrayList<>();
        for (var m : Datos.TODAS) if (Misiones.disponible(m) && (cat == 0 || m.cat().equals(CATS[cat]))) l.add(m);
        return l;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        zonas.clear();
        long t = System.currentTimeMillis() - abierto;
        float ver = Hud.suave(t / 300f);
        g.fill(0, 0, width, height, ((int) (150 * ver) << 24));
        int pw = Math.min(390, width - 16), ph = Math.min(height - 16, 270);
        int px = (width - pw) / 2, py = (height - ph) / 2 + (int) ((1 - ver) * 14);
        Hud.sombra(g, px, py, pw, ph);
        g.renderOutline(px, py, pw, ph, 0x59FFFFFF);

        Set<Integer> rec = Misiones.reclamadas();
        int total = 0, hechas = 0;
        for (var m : Datos.TODAS) if (Misiones.disponible(m)) { total++; if (rec.contains(m.id())) hechas++; }
        g.pose().pushPose();
        g.pose().translate(px + 12, py + 8, 0);
        g.pose().scale(1.4f, 1.4f, 1);
        g.drawString(font, Hud.txt("MISIONES"), 0, 0, 0xFFFFFFFF, true);
        g.pose().popPose();
        var cuenta = Hud.txt(hechas + " / " + total + " reclamadas");
        g.drawString(font, cuenta, px + pw - 12 - font.width(cuenta), py + 12, 0xFFFFC83D, true);

        int tx = px + 10;
        for (int i = 0; i < CATS.length; i++) {
            final int idx = i;
            var c = Hud.txt(CATS[i]);
            int w = font.width(c) + 14;
            boolean sel = i == cat, hover = mx >= tx && mx < tx + w && my >= py + 28 && my < py + 42;
            Hud.redondo(g, tx, py + 28, w, 14, sel ? 0xFFFFFFFF : hover ? 0xFF55555E : 0xFF2A2A32);
            g.drawString(font, c, tx + 7, py + 31, sel ? 0xFF0A0A0E : 0xFFFFFFFF, false);
            zonas.add(new Zona(tx, py + 28, w, 14, () -> { cat = idx; scroll = 0; }));
            tx += w + 4;
        }
        g.fill(px + 10, py + 46, px + pw - 10, py + 47, 0x59FFFFFF);

        ly0 = py + 51;
        ly1 = py + ph - 8;
        int rowH = 48;
        List<Misiones.Mision> l = lista();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, l.size() * rowH - (ly1 - ly0))));
        g.enableScissor(px + 4, ly0, px + pw - 4, ly1);
        for (int i = 0; i < l.size(); i++) {
            int y = ly0 + i * rowH - scroll;
            if (y + rowH < ly0 || y > ly1) continue;
            fila(g, l.get(i), px + 8, y, pw - 16, rowH - 6, mx, my, rec, t, i);
        }
        g.disableScissor();
        if (l.isEmpty()) g.drawString(font, Hud.txt("No hay misiones aquí."), px + 14, ly0 + 6, 0xFFC8C8D2, true);
        else if (l.size() * rowH > ly1 - ly0) { // barra de scroll
            int alto = (ly1 - ly0), barra = Math.max(20, alto * alto / (l.size() * rowH));
            int by = ly0 + (alto - barra) * scroll / (l.size() * rowH - alto);
            g.fill(px + pw - 7, by, px + pw - 5, by + barra, 0x99FFFFFF);
        }
    }

    private void fila(GuiGraphics g, Misiones.Mision m, int x, int y, int w, int h, int mx, int my,
                      Set<Integer> rec, long t, int i) {
        float rf = Hud.suave(t / 350f - i * 0.07f);
        if (rf <= 0) return;
        x += (int) ((1 - rf) * 40);
        long prog = Misiones.progreso(m);
        boolean listo = prog >= m.meta(), hecha = rec.contains(m.id());
        int pulso = (int) (150 + 100 * Math.sin(System.currentTimeMillis() / 180.0));
        int borde = hecha ? 0xFF3A3A42 : listo ? 0xFF000000 | (pulso << 16) | ((pulso * 200 / 255) << 8) | 0x3D : 0xFF2A2A32;
        Hud.redondo(g, x, y, w, h, borde);
        Hud.redondo(g, x + 1, y + 1, w - 2, h - 2, 0xFF14141A);
        Hud.redondo(g, x + 6, y + h / 2 - 13, 26, 26, hecha ? 0xFF55555B : 0xFFFFFFFF);
        Hud.redondo(g, x + 7, y + h / 2 - 12, 24, 24, 0xFF222228);
        g.renderItem(Misiones.icono(m), x + 11, y + h / 2 - 8);

        int xr = x + w - 100, tx = x + 40;
        g.enableScissor(tx, y, xr - 4, y + h);
        g.drawString(font, Hud.txt(m.titulo().toUpperCase(Locale.ROOT)), tx, y + 4, hecha ? 0xFF808088 : 0xFFFFFFFF, true);
        g.drawString(font, Hud.txt(m.desc()), tx, y + 15, 0xFFC8C8D2, true);
        g.drawString(font, Hud.txt("Premio: " + m.premio()), tx, y + 27, 0xFFFFC83D, true);
        g.disableScissor();

        String etiqueta = hecha ? "RECLAMADA" : listo ? "RECLAMAR" : "EN CURSO";
        boolean sobre = listo && !hecha && mx >= xr && mx < xr + 92 && my >= y + 5 && my < y + 19 && my > ly0 && my < ly1;
        Hud.redondo(g, xr, y + 5, 92, 14, hecha ? 0xFF2A2A32 : listo ? (sobre ? 0xFFFFE08A : 0xFFFFC83D) : 0xFF22222A);
        var e = Hud.txt(etiqueta);
        g.drawString(font, e, xr + 46 - font.width(e) / 2, y + 8, listo && !hecha ? 0xFF0A0A0E : 0xFF9A9AA2, false);
        if (listo && !hecha) { final var mm = m; zonas.add(new Zona(xr, y + 5, 92, 14, () -> {
            if (my > ly0) Misiones.reclamar(mm);
        })); }

        float f = Math.min(1f, prog / (float) m.meta());
        var p = Hud.txt(Misiones.fmt(m, Math.min(prog, m.meta())) + " / " + Misiones.fmt(m, m.meta()));
        g.drawString(font, p, xr + 92 - font.width(p), y + 22, 0xFFC8C8D2, true);
        g.fill(xr, y + 34, xr + 92, y + 38, 0xFF2A2A32);
        g.fill(xr, y + 34, xr + (int) (92 * f), y + 38, hecha ? 0xFF55555B : listo ? 0xFFFFC83D : 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        for (int i = zonas.size() - 1; i >= 0; i--)
            if (zonas.get(i).dentro(mx, my)) { zonas.get(i).r().run(); return true; }
        return super.mouseClicked(mx, my, b);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll -= (int) (delta * 24);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mod) {
        if (Misiones.TECLA.matches(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mod);
    }
}
