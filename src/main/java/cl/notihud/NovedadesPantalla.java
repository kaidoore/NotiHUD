package cl.notihud;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.text.SimpleDateFormat;
import java.util.*;

/** Historial de novedades: lo que dio la ruleta, las guías y los anuncios del servidor. */
public class NovedadesPantalla extends PantallaBase {
    static final KeyMapping TECLA = new KeyMapping("key.notihud.novedades", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, "key.categories.notihud");
    private static final String[] TABS = {"TODAS", "RULETA", "GUÍAS", "SERVIDOR"};
    private record Zona(int x, int y, int w, int h, Runnable r) {
        boolean dentro(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }
    private final List<Zona> zonas = new ArrayList<>();
    private final Set<Integer> abiertas = new HashSet<>();
    private int tab, ly0, ly1;
    private float scrollT, scrollA, selX = -1;

    NovedadesPantalla() { super(Component.literal("Novedades")); Novedades.cargar(); }

    @Override public boolean isPauseScreen() { return false; }

    private static int color(String o) { return o.equals("GUÍAS") ? 0xFF55C8FF : o.equals("SERVIDOR") ? 0xFFFFC83D : Cfg.acento(); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        zonas.clear();
        float ver = ver();
        long ahora = Util.getMillis();
        int ac = Cfg.acento();
        int pw = Math.min(width - 16, 560), ph = Math.min(height - 16, 370);
        int px = (width - pw) / 2, py = (height - ph) / 2 + (int) ((1 - ver) * 16);
        g.fill(0, 0, width, height, ((int) (140 * ver) << 24));
        Hud.sombra(g, px, py, pw, ph);
        g.fillGradient(px + 2, py + 2, px + pw - 2, py + 50, Cfg.acento(0x38), 0x00000000);
        g.renderOutline(px, py, pw, ph, Cfg.acento(0x66));
        ambiente(g, px, py, pw, ph, ahora, ver);

        g.pose().pushPose();
        g.pose().translate(px + 14, py + 10, 0);
        g.pose().scale(1.5f, 1.5f, 1);
        g.drawString(font, Hud.txt("NOVEDADES"), 0, 0, 0xFFFFFFFF, true);
        g.pose().popPose();
        g.drawString(font, Hud.txt("Lo que ha dado la ruleta, las guías y los anuncios del servidor"), px + 14, py + 27, 0xFFC8C8D2, true);
        Efectos.item3d(g, new ItemStack(Items.WRITABLE_BOOK), px + pw - 28, py + 24, 12, (ahora / 8) % 360, 14);

        int tx = px + 14, ty = py + 44;
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            var c = Hud.txt(TABS[i]);
            int w = font.width(c) + 16;
            boolean hov = mx >= tx && mx < tx + w && my >= ty && my < ty + 15;
            float h = anim.hover("t" + i, hov);
            if (i == tab) selX = selX < 0 ? tx : selX + (tx - selX) * (Cfg.b("anim") ? 0.3f : 1f);
            Hud.redondo(g, tx, ty, w, 15, Cfg.mezcla(0xFF22222A, 0xFF34343E, h));
            g.drawString(font, c, tx + 8, ty + 4, i == tab ? 0xFFFFFFFF : Cfg.mezcla(0xFF9A9AA2, 0xFFFFFFFF, h), false);
            zonas.add(new Zona(tx, ty, w, 15, () -> { tab = idx; scrollT = 0; abiertas.clear(); }));
            tx += w + 4;
        }
        // subrayado que se desliza hasta la pestaña activa
        int wSel = font.width(Hud.txt(TABS[tab])) + 16;
        g.fill((int) selX, ty + 15, (int) selX + wSel, ty + 17, ac);

        ly0 = py + 68;
        ly1 = py + ph - 12;
        List<Novedades.Nov> l = new ArrayList<>();
        for (var n : Novedades.L) if (tab == 0 || n.origen().equals(TABS[tab])) l.add(n);

        int cw = pw - 28, y = ly0 - (int) scrollA, total = 0;
        var fmt = new SimpleDateFormat("dd/MM  HH:mm");
        g.enableScissor(px + 6, ly0, px + pw - 6, ly1);
        for (int i = 0; i < l.size(); i++) {
            var n = l.get(i);
            boolean ab = abiertas.contains(i);
            List<FormattedCharSequence> ls = font.split(Hud.txt(n.texto()), cw - 40);
            float hObj = ab ? 40 + ls.size() * 10 : 40;
            int h = Math.round(anim.to("h" + i, hObj, 12f));
            float rf = Hud.suave((ahora - abierto) / 380f - Math.min(i, 8) * 0.06f);
            if (rf > 0 && y + h > ly0 && y < ly1) {
                int x = px + 14 + (int) ((1 - rf) * 40);
                boolean hov = mx >= x && mx < x + cw && my >= y && my < y + h && my > ly0 && my < ly1;
                float hv = anim.hover("n" + i, hov);
                int col = color(n.origen());
                Hud.redondo(g, x + 2, y + 3, cw, h, 0x55000000);
                Hud.redondo(g, x, y, cw, h, Cfg.mezcla(0xFF2A2A32, Cfg.alfa(col, 0.7f), hv));
                Hud.redondo(g, x + 1, y + 1, cw - 2, h - 2, Cfg.mezcla(0xFF14141A, 0xFF1C1C26, hv));
                g.fill(x + 3, y + 6, x + 6, y + Math.min(h, 40) - 6, col);
                ItemStack ic = new ItemStack(n.origen().equals("GUÍAS") ? Items.BOOK : n.origen().equals("SERVIDOR") ? Items.BELL : Items.NETHER_STAR);
                Efectos.item3d(g, ic, x + 24, y + 20, hov ? 11 : 9, hov ? (ahora / 6) % 360 : 25, 12);
                g.drawString(font, Hud.txt(n.titulo().toUpperCase(Locale.ROOT)), x + 44, y + 7, 0xFFFFFFFF, true);
                g.drawString(font, Hud.txt(n.origen() + "  ·  " + fmt.format(new Date(n.t()))), x + 44, y + 21, 0xFF8A8A94, true);
                var fl = Hud.txt(ab ? "▼" : "▶");
                g.drawString(font, fl, x + cw - 18 + (hov && !ab ? (int) (Math.sin(ahora / 120.0) * 2) : 0), y + 14, col, true);
                if (h > 46) {
                    Cfg.sc2(g, x, y + 36, x + cw, y + h);
                    for (int k = 0; k < ls.size(); k++) g.drawString(font, ls.get(k), x + 12, y + 38 + k * 10, 0xFFC8C8D2, true);
                    g.disableScissor();
                    g.enableScissor(px + 6, ly0, px + pw - 6, ly1);
                }
                final int fi = i;
                zonas.add(new Zona(x, y, cw, h, () -> { if (abiertas.contains(fi)) abiertas.remove(fi); else abiertas.add(fi); }));
            }
            y += h + 6;
            total += h + 6;
        }
        g.disableScissor();
        float maxS = Math.max(0, total - (ly1 - ly0));
        scrollT = Math.max(0, Math.min(scrollT, maxS));
        scrollA += (scrollT - scrollA) * (Cfg.b("anim") ? 0.25f : 1f);
        if (l.isEmpty()) {
            Efectos.item3d(g, new ItemStack(Items.BOOK), px + pw / 2, ly0 + 40 + (int) (Math.sin(ahora / 400.0) * 4), 22, (ahora / 9) % 360, 12);
            var vac = Hud.txt("Aún no hay novedades. Aparecerán cuando la ruleta o el servidor anuncien algo.");
            g.drawString(font, vac, px + pw / 2 - font.width(vac) / 2, ly0 + 80, 0xFFC8C8D2, true);
        } else if (maxS > 0) {
            int alto = ly1 - ly0, barra = Math.max(24, (int) (alto * alto / (float) total));
            int by = ly0 + (int) ((alto - barra) * (scrollA / maxS));
            g.fill(px + pw - 9, ly0, px + pw - 7, ly1, 0xFF22222A);
            g.fill(px + pw - 9, by, px + pw - 7, by + barra, ac);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        for (int i = zonas.size() - 1; i >= 0; i--)
            if (zonas.get(i).dentro(mx, my) && (zonas.get(i).y() < ly0 - 4 || (my > ly0 && my < ly1))) {
                zonas.get(i).r().run();
                Cliente.sonar(SoundEvents.UI_BUTTON_CLICK.value(), 1.6f, 0.3f);
                return true;
            }
        return super.mouseClicked(mx, my, b);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) { scrollT -= (float) (delta * 36); return true; }

    @Override
    public boolean keyPressed(int key, int scan, int mod) {
        if (TECLA.matches(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mod);
    }
}
