package cl.notihud;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.util.*;

/** Ajustes del HUD: se arman solos a partir de la lista de opciones de Cfg. Los cambios se ven al instante. */
public class AjustesPantalla extends PantallaBase {
    static final KeyMapping TECLA = new KeyMapping("key.notihud.ajustes", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, "key.categories.notihud");
    private record Zona(int x, int y, int w, int h, Runnable r) {
        boolean dentro(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }
    private final List<Zona> zonas = new ArrayList<>();
    private final Map<String, Float> anim = new HashMap<>();
    private int sec = 0, arrastra = -1, ly0, ly1, sx0, sw;
    private float scroll;
    private List<Cfg.Op> filas = List.of();

    AjustesPantalla() { super(Component.literal("Ajustes")); }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void removed() { Extras.flush(); }

    private List<Cfg.Op> deSeccion() {
        List<Cfg.Op> l = new ArrayList<>();
        for (Cfg.Op o : Cfg.OPS) if (o.sec() == sec) l.add(o);
        return l;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        zonas.clear();
        float ver = ver();
        int pw = Math.min(500, width - 16), ph = Math.min(height - 16, 350);
        int px = (width - pw) / 2, py = (height - ph) / 2 + (int) ((1 - ver) * 14);
        g.fill(0, 0, width, height, ((int) (110 * ver) << 24));
        Hud.sombra(g, px, py, pw, ph);
        g.fillGradient(px + 2, py + 2, px + pw - 2, py + 40, Cfg.acento(0x30), 0x00000000);
        g.renderOutline(px, py, pw, ph, Cfg.acento(0x66));
        ambiente(g, px, py, pw, ph, Util.getMillis(), ver);
        g.pose().pushPose();
        g.pose().translate(px + 12, py + 8, 0);
        g.pose().scale(1.4f, 1.4f, 1);
        g.drawString(font, Hud.txt("AJUSTES DEL HUD"), 0, 0, 0xFFFFFFFF, true);
        g.pose().popPose();
        var sub = Hud.txt("Todo se aplica al instante · se guarda al cerrar");
        g.drawString(font, sub, px + pw - 12 - font.width(sub), py + 12, 0xFFC8C8D2, true);

        // pestañas
        int tx = px + 10, ty = py + 30;
        for (int i = 0; i < Cfg.SECCIONES.length; i++) {
            final int idx = i;
            var c = Hud.txt(Cfg.SECCIONES[i]);
            int w = font.width(c) + 12;
            boolean sel = i == sec, hov = mx >= tx && mx < tx + w && my >= ty && my < ty + 14;
            Hud.redondo(g, tx, ty, w, 14, sel ? Cfg.acento() : Cfg.mezcla(0xFF2A2A32, 0xFF55555E, anim.hover("t" + i, hov)));
            g.drawString(font, c, tx + 6, ty + 3, sel ? 0xFF0A0A0E : 0xFFFFFFFF, false);
            zonas.add(new Zona(tx, ty, w, 14, () -> { sec = idx; scroll = 0; }));
            tx += w + 3;
        }
        g.fill(px + 10, py + 49, px + pw - 10, py + 50, 0x59FFFFFF);

        ly0 = py + 56;
        ly1 = py + ph - 30;
        filas = deSeccion();
        int rowH = 26, maxS = Math.max(0, filas.size() * rowH - (ly1 - ly0));
        scroll = Math.max(0, Math.min(scroll, maxS));
        sx0 = px + pw - 214;
        sw = 190;
        Cfg.sc2(g, px + 4, ly0, px + pw - 4, ly1);
        for (int i = 0; i < filas.size(); i++) {
            int y = ly0 + i * rowH - (int) scroll;
            if (y + rowH < ly0 || y > ly1) continue;
            fila(g, filas.get(i), i, px + 12, y, pw - 24, mx, my);
        }
        g.disableScissor();

        // botones inferiores
        int by = py + ph - 24, bx = px + 12;
        bx = boton(g, "AVISO", bx, by, mx, my, () -> {
            Hud.aviso("PRUEBA", "Así se ve un aviso del servidor", new ItemStack(Items.BELL));
            Cliente.sonar(SoundEvents.NOTE_BLOCK_BELL.value(), 1.4f, 0.2f);
        });
        bx = boton(g, "MARCADOR", bx, by, mx, my, Guia::demo);
        bx = boton(g, "MISIONES", bx, by, mx, my, Misiones::probar);
        bx = boton(g, "RESTABLECER", bx, by, mx, my, () -> { for (Cfg.Op o : deSeccion()) Cfg.set(o.k(), o.def()); });
        var cerrar = Hud.txt("CERRAR");
        int cw = font.width(cerrar) + 16, cx = px + pw - 12 - cw;
        boolean hc = mx >= cx && mx < cx + cw && my >= by && my < by + 16;
        Hud.redondo(g, cx, by, cw, 16, hc ? 0xFFFFE08A : Cfg.acento());
        g.drawString(font, cerrar, cx + 8, by + 4, 0xFF0A0A0E, false);
        zonas.add(new Zona(cx, by, cw, 16, this::onClose));
    }

    private int boton(GuiGraphics g, String t, int x, int y, int mx, int my, Runnable r) {
        var c = Hud.txt(t);
        int w = font.width(c) + 14;
        boolean hov = mx >= x && mx < x + w && my >= y && my < y + 16;
        Hud.redondo(g, x, y, w, 16, Cfg.mezcla(0xFF2A2A32, 0xFF55555E, anim.hover("b" + t, hov)));
        g.drawString(font, c, x + 7, y + 4, 0xFFFFFFFF, false);
        zonas.add(new Zona(x, y, w, 16, r));
        return x + w + 4;
    }

    private void fila(GuiGraphics g, Cfg.Op o, int i, int x, int y, int w, int mx, int my) {
        boolean hov = my >= y && my < y + 24 && my > ly0 && my < ly1 && mx >= x && mx < x + w;
        Hud.redondo(g, x, y, w, 24, Cfg.mezcla(0xFF14141A, 0xFF22222C, anim.hover("r" + o.k(), hov)));
        g.drawString(font, Hud.txt(o.nombre()), x + 8, y + 8, 0xFFFFFFFF, true);
        int cx = sx0, cy = y + 5;
        switch (o.tipo()) {
            case "b" -> {
                boolean v = Cfg.b(o.k());
                float a = anim.merge(o.k(), v ? 1f : 0f, (p, n) -> p + ((v ? 1f : 0f) - p) * 0.25f);
                Hud.redondo(g, cx + sw - 40, cy, 36, 14, v ? Cfg.acento() : 0xFF3A3A42);
                Hud.redondo(g, cx + sw - 38 + (int) (a * 22), cy + 2, 12, 10, 0xFFFFFFFF);
                var t = Hud.txt(v ? "SÍ" : "NO");
                g.drawString(font, t, cx + sw - 46 - font.width(t), y + 8, v ? Cfg.acento() : 0xFF9A9AA2, true);
                zonas.add(new Zona(cx, y, sw, 24, () -> Cfg.set(o.k(), String.valueOf(!Cfg.b(o.k())))));
            }
            case "i" -> {
                int v = Cfg.i(o.k());
                float f = (v - o.min()) / (float) Math.max(1, o.max() - o.min());
                int tw = sw - 46;
                g.fill(cx, cy + 6, cx + tw, cy + 8, 0xFF3A3A42);
                g.fill(cx, cy + 6, cx + (int) (tw * f), cy + 8, Cfg.acento());
                Hud.redondo(g, cx + (int) (tw * f) - 4, cy + 1, 8, 12, 0xFFFFFFFF);
                var t = Hud.txt(String.valueOf(v));
                g.drawString(font, t, cx + sw - font.width(t), y + 8, 0xFFFFFFFF, true);
                final int idx = i;
                zonas.add(new Zona(cx - 4, y, tw + 8, 24, () -> { arrastra = idx; ajustar(mx0()); }));
            }
            case "e" -> {
                int idx = Math.max(0, Arrays.asList(o.ops()).indexOf(Cfg.s(o.k())));
                var t = Hud.txt("◀  " + Cfg.ESQ_NOMBRE[Math.min(idx, Cfg.ESQ_NOMBRE.length - 1)] + "  ▶");
                Hud.redondo(g, cx, cy, sw, 14, 0xFF2A2A32);
                g.drawString(font, t, cx + sw / 2 - font.width(t) / 2, cy + 3, 0xFFFFFFFF, false);
                zonas.add(new Zona(cx, y, sw, 24, () -> Cfg.set(o.k(), o.ops()[(Arrays.asList(o.ops()).indexOf(Cfg.s(o.k())) + 1) % o.ops().length])));
            }
            case "c" -> {
                int n = Cfg.PALETA.length + 1, sz = 14, sp = 3, ini = cx + sw - n * (sz + sp);
                for (int k = 0; k < n; k++) {
                    final int kk = k;
                    int px = ini + k * (sz + sp);
                    int col = k < Cfg.PALETA.length ? (o.k().equals("fondo") && k < Cfg.FONDOS.length ? Cfg.FONDOS[k] : Cfg.PALETA[k]) : Cfg.acento();
                    if (o.k().equals("fondo") && k >= Cfg.FONDOS.length) continue;
                    g.fill(px, cy, px + sz, cy + sz, col | 0xFF000000);
                    if (Cfg.i(o.k()) == k) g.renderOutline(px - 2, cy - 2, sz + 4, sz + 4, 0xFFFFFFFF);
                    zonas.add(new Zona(px, cy, sz, sz, () -> Cfg.set(o.k(), String.valueOf(kk))));
                }
            }
            default -> { }
        }
    }

    private int mx0 = 0;
    private int mx0() { return mx0; }

    private void ajustar(int mx) {
        if (arrastra < 0 || arrastra >= filas.size()) return;
        Cfg.Op o = filas.get(arrastra);
        int tw = sw - 46;
        float f = Math.max(0f, Math.min(1f, (mx - sx0) / (float) tw));
        Cfg.set(o.k(), String.valueOf(o.min() + Math.round(f * (o.max() - o.min()))));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        mx0 = (int) mx;
        for (int i = zonas.size() - 1; i >= 0; i--)
            if (zonas.get(i).dentro(mx, my) && (my > ly0 || zonas.get(i).y() > ly1 || zonas.get(i).y() < ly0 - 8) && (my < ly1 || zonas.get(i).y() >= ly1)) {
                zonas.get(i).r().run();
                Cliente.sonar(SoundEvents.UI_BUTTON_CLICK.value(), 1.5f, 0.3f);
                return true;
            }
        return super.mouseClicked(mx, my, b);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int b, double dx, double dy) {
        if (arrastra >= 0) { ajustar((int) mx); return true; }
        return super.mouseDragged(mx, my, b, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int b) { arrastra = -1; return super.mouseReleased(mx, my, b); }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) { scroll -= (float) (delta * 24); return true; }

    @Override
    public boolean keyPressed(int key, int scan, int mod) {
        if (TECLA.matches(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mod);
    }
}
