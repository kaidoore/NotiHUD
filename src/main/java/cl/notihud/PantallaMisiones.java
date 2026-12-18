package cl.notihud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.*;

public class PantallaMisiones extends Screen {
    private static final String[] CATS = {"LISTAS", "TODAS", "INICIO", "SUPERVIVENCIA", "COMBATE", "JEFES", "EXPLORACIÓN", "MINERÍA", "GRANJA", "OFICIOS", "MODS"};
    private record Zona(int x, int y, int w, int h, Runnable r) {
        boolean dentro(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }
    private final List<Zona> zonas = new ArrayList<>();
    private final long abierto = System.currentTimeMillis();
    private int cat = 0, scroll, ly0, ly1;
    private int tab0Count;

    PantallaMisiones() { super(Component.literal("Misiones")); }

    @Override protected void init() { Misiones.pedir(); }
    @Override public boolean isPauseScreen() { return false; }

    private List<Misiones.Mision> lista(Set<Integer> rec) {
        List<Misiones.Mision> l = new ArrayList<>();
        for (var m : Datos.TODAS) {
            if (!Misiones.disponible(m)) continue;
            boolean ok = switch (cat) {
                case 0 -> !rec.contains(m.id()) && Misiones.desbloqueada(m, rec) && Misiones.progreso(m) >= m.meta();
                case 1 -> true;
                default -> m.cat().equals(CATS[cat]);
            };
            if (ok) l.add(m);
        }
        return l;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        zonas.clear();
        long t = System.currentTimeMillis() - abierto;
        float ver = Hud.suave(t / 300f);
        g.fill(0, 0, width, height, ((int) (150 * ver) << 24));
        int pw = Math.min(520, width - 16), ph = Math.min(height - 16, 310);
        int px = (width - pw) / 2, py = (height - ph) / 2 + (int) ((1 - ver) * 14);
        Hud.sombra(g, px, py, pw, ph);
        g.renderOutline(px, py, pw, ph, 0x59FFFFFF);

        Set<Integer> rec = Misiones.reclamadas();
        int total = 0, hechas = 0;
        for (var m : Datos.TODAS) if (Misiones.disponible(m)) { total++; if (rec.contains(m.id())) hechas++; }

        g.pose().pushPose();
        g.pose().translate(px + 12, py + 7, 0);
        g.pose().scale(1.4f, 1.4f, 1);
        g.drawString(font, Hud.txt("MISIONES"), 0, 0, 0xFFFFFFFF, true);
        g.pose().popPose();
        var cuenta = Hud.txt(hechas + " / " + total + " reclamadas");
        g.drawString(font, cuenta, px + pw - 12 - font.width(cuenta), py + 9, 0xFFFFC83D, true);

        // rango y progreso hacia el siguiente
        int pts = Misiones.puntos(rec), r = Misiones.rango(pts);
        boolean max = r >= Datos.UMBRAL.length - 1;
        int desde = Datos.UMBRAL[r], hasta = max ? desde : Datos.UMBRAL[r + 1];
        var rt = Hud.txt("RANGO · " + Datos.RANGOS[r].toUpperCase(Locale.ROOT) + "   " + pts + (max ? " pts" : " / " + hasta + " pts"));
        g.drawString(font, rt, px + 12, py + 25, 0xFFFFFFFF, true);
        int bx = px + 12, bw = pw - 24;
        g.fill(bx, py + 37, bx + bw, py + 40, 0xFF2A2A32);
        float f = max ? 1f : (pts - desde) / (float) Math.max(1, hasta - desde);
        g.fill(bx, py + 37, bx + (int) (bw * Math.min(1f, f)), py + 40, 0xFFFFC83D);
        if (!max) {
            var sig = Hud.txt("Siguiente: " + Datos.RANGOS[r + 1]);
            g.drawString(font, sig, px + pw - 12 - font.width(sig), py + 25, 0xFFC8C8D2, true);
        }

        // pestañas (saltan de linea si no caben)
        int tx = px + 10, ty = py + 45;
        for (int i = 0; i < CATS.length; i++) {
            final int idx = i;
            String nombre = CATS[i] + (i == 0 && tab0Count > 0 ? " " + tab0Count : "");
            var c = Hud.txt(nombre);
            int w = font.width(c) + 12;
            if (tx + w > px + pw - 10) { tx = px + 10; ty += 16; }
            boolean sel = i == cat, hover = mx >= tx && mx < tx + w && my >= ty && my < ty + 13;
            Hud.redondo(g, tx, ty, w, 13, sel ? 0xFFFFFFFF : i == 0 && tab0Count > 0 ? 0xFF8A6A10 : hover ? 0xFF55555E : 0xFF2A2A32);
            g.drawString(font, c, tx + 6, ty + 3, sel ? 0xFF0A0A0E : 0xFFFFFFFF, false);
            zonas.add(new Zona(tx, ty, w, 13, () -> { cat = idx; scroll = 0; }));
            tx += w + 3;
        }
        // probar datapack
        var pr = Hud.txt("PROBAR DATAPACK");
        int pw2 = font.width(pr) + 12, prx = px + pw - 10 - pw2, pry = py + 7 + 0;
        boolean sobrePr = mx >= prx && mx < prx + pw2 && my >= py + 19 && my < py + 19 + 0;
        ly0 = ty + 19;
        g.fill(px + 10, ly0 - 4, px + pw - 10, ly0 - 3, 0x59FFFFFF);
        ly1 = py + ph - 8;

        int rowH = 48;
        List<Misiones.Mision> l = lista(rec);
        if (cat != 0) { // cuenta de listas para la pestaña
            int n = 0;
            for (var m : Datos.TODAS) if (Misiones.disponible(m) && !rec.contains(m.id()) && Misiones.desbloqueada(m, rec) && Misiones.progreso(m) >= m.meta()) n++;
            tab0Count = n;
        } else tab0Count = l.size();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, l.size() * rowH - (ly1 - ly0))));
        g.enableScissor(px + 4, ly0, px + pw - 4, ly1);
        for (int i = 0; i < l.size(); i++) {
            int y = ly0 + i * rowH - scroll;
            if (y + rowH < ly0 || y > ly1) continue;
            fila(g, l.get(i), px + 8, y, pw - 16, rowH - 6, mx, my, rec, t, i);
        }
        g.disableScissor();
        if (l.isEmpty()) g.drawString(font, Hud.txt(cat == 0 ? "Nada listo por ahora. ¡Sigue jugando!" : "No hay misiones aquí."), px + 14, ly0 + 6, 0xFFC8C8D2, true);
        else if (l.size() * rowH > ly1 - ly0) {
            int alto = ly1 - ly0, barra = Math.max(20, alto * alto / (l.size() * rowH));
            int by = ly0 + (alto - barra) * scroll / (l.size() * rowH - alto);
            g.fill(px + pw - 7, by, px + pw - 5, by + barra, 0x99FFFFFF);
        }
        // boton de prueba, abajo a la derecha del encabezado
        int bpx = px + pw - 10 - pw2, bpy = py + 21;
        boolean h2 = mx >= bpx && mx < bpx + pw2 && my >= bpy - 2 && my < bpy + 10;
        zonas.add(new Zona(bpx, bpy - 2, pw2, 12, Misiones::probar));
        // (se dibuja sobre la fila del rango si hay sitio)
        if (pw > 440) {
            Hud.redondo(g, bpx, bpy - 2, pw2, 12, h2 ? 0xFF55555E : 0xFF22222A);
            g.drawString(font, pr, bpx + 6, bpy, 0xFFC8C8D2, false);
        }
    }

    private void fila(GuiGraphics g, Misiones.Mision m, int x, int y, int w, int h, int mx, int my,
                      Set<Integer> rec, long t, int i) {
        float rf = Hud.suave(t / 350f - Math.min(i, 8) * 0.07f);
        if (rf <= 0) return;
        x += (int) ((1 - rf) * 40);
        long prog = Misiones.progreso(m);
        boolean listo = prog >= m.meta(), hecha = rec.contains(m.id()), libre = Misiones.desbloqueada(m, rec);
        int col = Misiones.COLOR[m.tier()];
        int pulso = (int) (150 + 100 * Math.sin(System.currentTimeMillis() / 180.0));
        int borde = hecha ? 0xFF3A3A42 : !libre ? 0xFF2A1A1A : listo ? 0xFF000000 | (pulso << 16) | ((pulso * 200 / 255) << 8) | 0x3D : 0xFF2A2A32;
        Hud.redondo(g, x, y, w, h, borde);
        Hud.redondo(g, x + 1, y + 1, w - 2, h - 2, libre ? 0xFF14141A : 0xFF0E0E12);
        Hud.redondo(g, x + 6, y + h / 2 - 13, 26, 26, hecha || !libre ? 0xFF55555B : col);
        Hud.redondo(g, x + 7, y + h / 2 - 12, 24, 24, 0xFF222228);
        g.renderItem(libre ? Misiones.icono(m) : new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BARRIER), x + 11, y + h / 2 - 8);

        int xr = x + w - 100, tx = x + 40;
        g.enableScissor(tx, y, xr - 4, y + h);
        g.drawString(font, Hud.txt(m.titulo().toUpperCase(Locale.ROOT)), tx, y + 4, hecha || !libre ? 0xFF808088 : 0xFFFFFFFF, true);
        g.drawString(font, Hud.txt(libre ? m.desc() : "Requiere: " + Misiones.requiere(m)), tx, y + 15, libre ? 0xFFC8C8D2 : 0xFFFF7777, true);
        g.drawString(font, Hud.txt("Premio: " + m.premio()), tx, y + 27, libre ? 0xFFFFC83D : 0xFF7A6A30, true);
        g.disableScissor();
        var nv = Hud.txt("NV " + m.tier());
        g.drawString(font, nv, xr - 8 - font.width(nv), y + 4, col, true);

        String etiqueta = hecha ? "RECLAMADA" : !libre ? "BLOQUEADA" : listo ? "RECLAMAR" : "EN CURSO";
        boolean activo = libre && listo && !hecha;
        boolean sobre = activo && mx >= xr && mx < xr + 92 && my >= y + 5 && my < y + 19 && my > ly0 && my < ly1;
        Hud.redondo(g, xr, y + 5, 92, 14, hecha ? 0xFF2A2A32 : activo ? (sobre ? 0xFFFFE08A : 0xFFFFC83D) : 0xFF22222A);
        var e = Hud.txt(etiqueta);
        g.drawString(font, e, xr + 46 - font.width(e) / 2, y + 8, activo ? 0xFF0A0A0E : 0xFF9A9AA2, false);
        if (activo) { final var mm = m; zonas.add(new Zona(xr, y + 5, 92, 14, () -> {
            if (my > ly0) Misiones.reclamar(mm);
        })); }

        float f = Math.min(1f, prog / (float) m.meta());
        var p = Hud.txt(Misiones.fmt(m, Math.min(prog, m.meta())) + " / " + Misiones.fmt(m, m.meta()));
        g.drawString(font, p, xr + 92 - font.width(p), y + 22, 0xFFC8C8D2, true);
        g.fill(xr, y + 34, xr + 92, y + 38, 0xFF2A2A32);
        g.fill(xr, y + 34, xr + (int) (92 * f), y + 38, hecha ? 0xFF55555B : listo ? 0xFFFFC83D : col);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        for (int i = zonas.size() - 1; i >= 0; i--)
            if (zonas.get(i).dentro(mx, my)) { zonas.get(i).r().run(); return true; }
        return super.mouseClicked(mx, my, b);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll -= (int) (delta * 28);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mod) {
        if (Misiones.TECLA.matches(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mod);
    }
}
