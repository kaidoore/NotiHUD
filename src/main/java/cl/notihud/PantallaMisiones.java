package cl.notihud;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

/** Menú de misiones: barra lateral, tarjetas con premios, buscador, seguimiento y rango con objeto 3D. */
public class PantallaMisiones extends PantallaBase {
    static final String[] CATS = {"LISTAS", "EN CURSO", "COMPLETADAS", "TODAS", "INICIO", "SUPERVIVENCIA", "COMBATE", "JEFES", "EXPLORACIÓN", "MINERÍA", "GRANJA", "OFICIOS", "MODS"};
    private static final String[] ICO = {"writable_book", "clock", "emerald", "compass", "wooden_pickaxe", "totem_of_undying", "iron_sword", "nether_star", "filled_map", "diamond_pickaxe", "wheat", "crafting_table", "amethyst_shard"};
    private static final int CAT0 = 4;
    private static final String[] RANGO_ITEM = {"wooden_sword", "stone_sword", "iron_sword", "golden_sword", "diamond_sword", "netherite_sword", "totem_of_undying", "enchanted_golden_apple", "beacon", "nether_star", "dragon_egg"};
    private static final Map<Integer, List<ItemStack>> CHIPS = new HashMap<>();
    private static String ultimaBusqueda = "";

    private record Zona(int x, int y, int w, int h, Runnable r) {
        boolean dentro(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }
    private final List<Zona> zonas = new ArrayList<>();
    private final List<long[]> rafagas = new ArrayList<>();
    private int cat = 0, ly0, ly1;
    private float scrollT, scrollA, selY = -1;
    private EditBox buscar;

    PantallaMisiones() { super(Component.literal("Misiones")); }

    @Override
    protected void init() {
        buscar = new EditBox(font, 0, 0, 160, 12, Component.literal("Buscar"));
        buscar.setBordered(false);
        buscar.setMaxLength(28);
        buscar.setHint(Component.literal("Buscar misión…"));
        buscar.setValue(ultimaBusqueda);
        addRenderableWidget(buscar);
        Misiones.pedir();
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void removed() { ultimaBusqueda = buscar == null ? "" : buscar.getValue(); }

    private static List<ItemStack> chips(Misiones.Mision m) {
        return CHIPS.computeIfAbsent(m.id(), k -> {
            List<ItemStack> l = new ArrayList<>();
            for (String p : m.items().split(";")) {
                if (p.isBlank() || l.size() >= 6) continue;
                String[] a = p.split("\\*");
                ResourceLocation r = new ResourceLocation(a[0]);
                if (ForgeRegistries.ITEMS.containsKey(r)) l.add(new ItemStack(ForgeRegistries.ITEMS.getValue(r), Math.min(99, Integer.parseInt(a[1]))));
            }
            return l;
        });
    }

    private static int idxCat(String c) { for (int i = CAT0; i < CATS.length; i++) if (CATS[i].equals(c)) return i; return 3; }

    private boolean lista(Misiones.Mision m, Set<Integer> rec, boolean ocultar) {
        String q = buscar == null ? "" : buscar.getValue().toLowerCase(Locale.ROOT).trim();
        if (!q.isEmpty() && !m.titulo().toLowerCase(Locale.ROOT).contains(q) && !m.desc().toLowerCase(Locale.ROOT).contains(q)) return false;
        boolean hecha = rec.contains(m.id()), libre = Misiones.desbloqueada(m, rec);
        return switch (cat) {
            case 0 -> !hecha && libre && Misiones.progreso(m) >= m.meta();
            case 1 -> !hecha && libre && Misiones.progreso(m) < m.meta();
            case 2 -> hecha;
            case 3 -> !(ocultar && hecha);
            default -> m.cat().equals(CATS[cat]) && !(ocultar && hecha);
        };
    }

    private void clic() { Cliente.sonar(SoundEvents.UI_BUTTON_CLICK.value(), 1.6f, 0.3f); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        zonas.clear();
        float ver = ver();
        long ahora = Util.getMillis(), t = ahora - abierto;
        int ac = Cfg.acento();
        boolean ocultar = Cfg.b("misiones_ocultar");
        g.fill(0, 0, width, height, ((int) (150 * ver) << 24));
        int pw = Math.min(width - 16, 700), ph = Math.min(height - 16, 410);
        int px = (width - pw) / 2, py = (height - ph) / 2 + (int) ((1 - ver) * 18);
        Hud.sombra(g, px, py, pw, ph);
        g.fillGradient(px + 2, py + 2, px + pw - 2, py + 62, Cfg.acento(0x38), 0x00000000);
        g.renderOutline(px, py, pw, ph, Cfg.acento(0x66));
        ambiente(g, px, py, pw, ph, ahora, ver);

        Set<Integer> rec = Misiones.reclamadas();
        int[] tot = new int[CATS.length], hec = new int[CATS.length];
        int listas = 0, encurso = 0, totalTodas = 0, hechasTodas = 0;
        for (var m : Datos.TODAS) {
            if (!Misiones.disponible(m)) continue;
            int c = idxCat(m.cat());
            tot[c]++; totalTodas++;
            if (rec.contains(m.id())) { hec[c]++; hechasTodas++; }
            else if (Misiones.desbloqueada(m, rec)) { if (Misiones.progreso(m) >= m.meta()) listas++; else encurso++; }
        }

        // ---- encabezado: rango con objeto 3D ----
        int pts = Misiones.puntos(rec), r = Misiones.rango(pts);
        boolean max = r >= Datos.UMBRAL.length - 1;
        int desde = Datos.UMBRAL[r], hasta = max ? desde : Datos.UMBRAL[r + 1];
        float latido = 0.5f + 0.5f * (float) Math.sin(ahora / 500.0);
        Hud.redondo(g, px + 10, py + 10, 44, 44, Cfg.mezcla(Cfg.acento(0x99), ac, latido));
        Hud.redondo(g, px + 11, py + 11, 42, 42, 0xFF14141A);
        var itR = ForgeRegistries.ITEMS.getValue(new ResourceLocation("minecraft", RANGO_ITEM[Math.min(r, RANGO_ITEM.length - 1)]));
        Efectos.item3d(g, new ItemStack(itR), px + 32, py + 33 + (int) (Math.sin(ahora / 450.0) * 1.5), 15, (ahora / 7) % 360, 14);
        g.pose().pushPose();
        g.pose().translate(px + 64, py + 10, 0);
        g.pose().scale(1.6f, 1.6f, 1);
        g.drawString(font, Hud.txt(Datos.RANGOS[r].toUpperCase(Locale.ROOT)), 0, 0, 0xFFFFFFFF, true);
        g.pose().popPose();
        int bx = px + 64, bw = pw - 64 - 200;
        g.fill(bx, py + 32, bx + bw, py + 38, 0xFF2A2A32);
        float f = max ? 1f : (pts - desde) / (float) Math.max(1, hasta - desde);
        int rell = (int) (bw * Math.min(1f, f) * Hud.suave(t / 700f));
        g.fill(bx, py + 32, bx + rell, py + 38, ac);
        int sh = (int) ((ahora / 9) % (bw + 40)) - 20;
        int fx0 = Math.max(0, sh), fx1 = Math.min(rell, sh + 16);
        if (fx1 > fx0) g.fill(bx + fx0, py + 32, bx + fx1, py + 38, 0x66FFFFFF);
        g.drawString(font, Hud.txt(pts + (max ? " puntos · rango máximo" : " / " + hasta + " puntos · siguiente: " + Datos.RANGOS[r + 1])), bx, py + 42, 0xFFC8C8D2, true);
        var cuenta = Hud.txt(hechasTodas + " / " + totalTodas + " reclamadas");
        g.drawString(font, cuenta, px + pw - 12 - font.width(cuenta), py + 12, 0xFFFFC83D, true);
        boton(g, "AJUSTES", px + pw - 94, py + 26, 82, mx, my, () -> minecraft.setScreen(new AjustesPantalla()));
        boton(g, "NOVEDADES", px + pw - 94, py + 44, 82, mx, my, () -> minecraft.setScreen(new NovedadesPantalla()));

        // ---- barra lateral ----
        int sx = px + 8, sy = py + 68, sw = 130;
        int rowH = Math.max(16, Math.min(26, (ph - 98) / CATS.length));
        float objetivo = sy + cat * rowH;
        selY = selY < 0 ? objetivo : selY + (objetivo - selY) * (Cfg.b("anim") ? 0.3f : 1f);
        Hud.redondo(g, sx, (int) selY, sw, rowH - 2, Cfg.acento(0x55));
        g.fill(sx, (int) selY + 3, sx + 2, (int) selY + rowH - 5, ac);
        for (int i = 0; i < CATS.length; i++) {
            final int idx = i;
            int y = sy + i * rowH;
            boolean sel = i == cat, hov = mx >= sx && mx < sx + sw && my >= y && my < y + rowH;
            float hv = anim.hover("s" + i, hov);
            var ic = ForgeRegistries.ITEMS.getValue(new ResourceLocation("minecraft", ICO[i]));
            g.pose().pushPose();
            g.pose().translate(sx + 5 + hv * 2, y + (rowH - 14) / 2f - hv, 0);
            g.pose().scale(0.85f, 0.85f, 1);
            g.renderItem(new ItemStack(ic), 0, 0);
            g.pose().popPose();
            g.drawString(font, Hud.txt(CATS[i]), sx + 24 + (int) (hv * 2), y + (rowH - 9) / 2, sel ? 0xFFFFFFFF : Cfg.mezcla(0xFFA0A0AA, 0xFFFFFFFF, hv), true);
            String n = i == 0 ? (listas > 0 ? String.valueOf(listas) : "") : i == 1 ? String.valueOf(encurso) : i == 2 ? String.valueOf(hechasTodas) : i == 3 ? hechasTodas + "/" + totalTodas : hec[i] + "/" + tot[i];
            var nt = Hud.txt(n);
            int col = i == 0 ? (int) (150 + 100 * Math.sin(ahora / 180.0)) : 0;
            g.drawString(font, nt, sx + sw - 5 - font.width(nt), y + (rowH - 9) / 2, i == 0 ? 0xFF000000 | (col << 16) | ((col * 200 / 255) << 8) | 0x3D : 0xFF808088, true);
            zonas.add(new Zona(sx, y, sw, rowH, () -> { cat = idx; scrollT = 0; clic(); }));
        }

        // ---- columna principal ----
        int mx0 = px + 146, mw = pw - 154;
        Hud.redondo(g, mx0, py + 68, mw - 128, 16, 0xFF1A1A22);
        g.drawString(font, Hud.txt("⌕"), mx0 + 5, py + 72, 0xFF808088, false);
        buscar.setX(mx0 + 18);
        buscar.setY(py + 71);
        buscar.setWidth(mw - 156);
        int tgX = mx0 + mw - 122;
        boolean ht = mx >= tgX && mx < tgX + 114 && my >= py + 68 && my < py + 84;
        float hvT = anim.hover("tg", ht);
        Hud.redondo(g, tgX, py + 68, 114, 16, Cfg.mezcla(0xFF1A1A22, 0xFF2C2C36, hvT));
        Hud.redondo(g, tgX + 4, py + 72, 8, 8, ocultar ? ac : 0xFF3A3A44);
        if (ocultar) g.drawString(font, Hud.txt("✓"), tgX + 4, py + 71, 0xFF0A0A0E, false);
        g.drawString(font, Hud.txt("OCULTAR HECHAS"), tgX + 16, py + 72, Cfg.mezcla(0xFFA0A0AA, 0xFFFFFFFF, hvT), false);
        zonas.add(new Zona(tgX, py + 68, 114, 16, () -> { Cfg.set("misiones_ocultar", String.valueOf(!Cfg.b("misiones_ocultar"))); scrollT = 0; clic(); }));

        ly0 = py + 90;
        ly1 = py + ph - 24;
        int ch = 70, row = 76, cw = mw - 10;
        List<Misiones.Mision> l = new ArrayList<>();
        for (var m : Datos.TODAS) if (Misiones.disponible(m) && lista(m, rec, ocultar)) l.add(m);
        float maxS = Math.max(0, l.size() * row - (ly1 - ly0));
        scrollT = Math.max(0, Math.min(scrollT, maxS));
        scrollA += (scrollT - scrollA) * (Cfg.b("anim") ? 0.25f : 1f);
        g.enableScissor(mx0 - 2, ly0, mx0 + mw, ly1);
        for (int i = 0; i < l.size(); i++) {
            int y = ly0 + i * row - (int) scrollA;
            if (y + row < ly0 || y > ly1) continue;
            tarjeta(g, l.get(i), mx0, y, cw, ch, mx, my, rec, t, i, ahora);
        }
        g.disableScissor();
        if (l.isEmpty()) {
            Efectos.item3d(g, new ItemStack(cat == 0 ? Items.WRITABLE_BOOK : Items.COMPASS), mx0 + mw / 2, ly0 + 44 + (int) (Math.sin(ahora / 400.0) * 4), 20, (ahora / 9) % 360, 12);
            var vac = Hud.txt(cat == 0 ? "Nada listo por ahora. ¡Sigue jugando!" : cat == 2 ? "Todavía no has completado ninguna." : "No hay misiones aquí.");
            g.drawString(font, vac, mx0 + mw / 2 - font.width(vac) / 2, ly0 + 84, 0xFFC8C8D2, true);
        } else if (maxS > 0) {
            int alto = ly1 - ly0, barra = Math.max(24, (int) (alto * alto / (l.size() * (float) row)));
            int by = ly0 + (int) ((alto - barra) * (scrollA / maxS));
            g.fill(mx0 + mw - 6, ly0, mx0 + mw - 4, ly1, 0xFF22222A);
            g.fill(mx0 + mw - 6, by, mx0 + mw - 4, by + barra, ac);
        }
        g.drawString(font, Hud.txt("Rueda: desplazar  ·  ☆ Seguir: fija la misión en pantalla  ·  J: cerrar"), mx0, py + ph - 16, 0xFF808088, true);
        var sg = Hud.txt("Siguiendo " + Tracker.ids().size() + " / " + Cfg.i("seguir_max"));
        g.drawString(font, sg, px + pw - 12 - font.width(sg), py + ph - 16, ac, true);

        rafagas.removeIf(b -> ahora - b[2] > 1500);
        for (long[] b : rafagas) Efectos.chispas(g, (int) b[0], (int) b[1], ahora - b[2], ac);
        super.render(g, mx, my, pt); // dibuja el buscador
    }

    private void boton(GuiGraphics g, String t, int x, int y, int w, int mx, int my, Runnable r) {
        boolean hov = mx >= x && mx < x + w && my >= y && my < y + 14;
        float h = anim.hover("b" + t, hov);
        Hud.redondo(g, x, y, w, 14, Cfg.mezcla(0xFF22222A, 0xFF3A3A46, h));
        var c = Hud.txt(t);
        g.drawString(font, c, x + w / 2 - font.width(c) / 2, y + 3 - (int) h, Cfg.mezcla(0xFFC8C8D2, 0xFFFFFFFF, h), false);
        zonas.add(new Zona(x, y, w, 14, () -> { clic(); r.run(); }));
    }

    private void tarjeta(GuiGraphics g, Misiones.Mision m, int x, int y, int cw, int ch, int mx, int my,
                         Set<Integer> rec, long t, int i, long ahora) {
        float rf = Hud.suave(t / 380f - Math.min(i, 7) * 0.07f);
        if (rf <= 0) return;
        x += (int) ((1 - rf) * 50);
        long prog = Misiones.progreso(m);
        boolean listo = prog >= m.meta(), hecha = rec.contains(m.id()), libre = Misiones.desbloqueada(m, rec);
        boolean activo = libre && listo && !hecha;
        boolean hover = mx >= x && mx < x + cw && my >= y && my < y + ch && my > ly0 && my < ly1;
        float hv = anim.hover("c" + m.id(), hover);
        y -= Math.round(hv * 2);
        int col = Misiones.COLOR[m.tier()];
        int pulso = (int) (150 + 100 * Math.sin(ahora / 180.0));
        int base = hecha ? 0xFF3A3A42 : !libre ? 0xFF2A1A1A : activo ? 0xFF000000 | (pulso << 16) | ((pulso * 200 / 255) << 8) | 0x3D : Cfg.mezcla(0xFF2A2A32, Cfg.acento(0xCC), hv);
        Hud.redondo(g, x + 2, y + 3 + Math.round(hv * 2), cw, ch, 0x55000000);
        Hud.redondo(g, x, y, cw, ch, base);
        Hud.redondo(g, x + 1, y + 1, cw - 2, ch - 2, libre ? Cfg.mezcla(0xFF14141A, 0xFF1D1D28, hv) : 0xFF0E0E12);
        g.fill(x + 3, y + 7, x + 6, y + ch - 7, hecha || !libre ? 0xFF55555B : col);
        if (activo) { // destello que cruza la tarjeta lista
            int s0 = (int) ((ahora / 6 + i * 40) % (cw + 120)) - 60;
            int a0 = Math.max(0, s0), a1 = Math.min(cw - 2, s0 + 40);
            if (a1 > a0) g.fill(x + 1 + a0, y + 1, x + 1 + a1, y + 3, 0x66FFE08A);
        }

        // icono grande (3D): gira al pasar el ratón y flota si está lista
        Hud.redondo(g, x + 10, y + 13, 42, 42, Cfg.mezcla(0xFF1C1C24, 0xFF262632, hv));
        ItemStack ic = libre ? Misiones.icono(m) : new ItemStack(Items.BARRIER);
        int bob = activo ? (int) Math.round(Math.sin(ahora / 260.0 + i) * 2) : 0;
        float yaw = hover ? (ahora / 6) % 360 : activo ? 25 + (float) Math.sin(ahora / 500.0 + i) * 30 : 25;
        Efectos.item3d(g, ic, x + 31, y + 34 + bob, 12 + hv * 2, yaw, 12);

        int bx = x + 60, derecha = x + cw - 122;
        g.drawString(font, Hud.txt(m.titulo().toUpperCase(Locale.ROOT)), bx + (int) (hv * 2), y + 6, hecha || !libre ? 0xFF808088 : 0xFFFFFFFF, true);
        var nv = Hud.txt("NV " + m.tier());
        g.drawString(font, nv, derecha - 6 - font.width(nv), y + 6, col, true);
        g.drawString(font, Hud.txt(libre ? m.desc() : "Requiere: " + Misiones.requiere(m)), bx, y + 18, libre ? 0xFFC8C8D2 : 0xFFFF7777, true);

        int bw = Math.max(60, derecha - bx - 80), by = y + 32;
        float f = Math.min(1f, prog / (float) m.meta());
        g.fill(bx, by, bx + bw, by + 6, 0xFF2A2A32);
        int rellena = (int) (bw * f * Hud.suave(t / 600f - i * 0.05f));
        g.fill(bx, by, bx + rellena, by + 6, hecha ? 0xFF55555B : listo ? 0xFFFFC83D : col);
        if (!hecha && rellena > 4) {
            int s0 = (int) ((ahora / 10 + i * 13) % (rellena + 30)) - 12;
            int a0 = Math.max(0, s0), a1 = Math.min(rellena, s0 + 12);
            if (a1 > a0) g.fill(bx + a0, by, bx + a1, by + 6, 0x55FFFFFF);
        }
        var pt = Hud.txt(Misiones.fmt(m, Math.min(prog, m.meta())) + " / " + Misiones.fmt(m, m.meta()));
        g.drawString(font, pt, bx + bw + 6, by - 1, 0xFFC8C8D2, true);

        List<ItemStack> ch2 = chips(m);
        int cx = bx;
        for (int k = 0; k < ch2.size(); k++) {
            ItemStack st = ch2.get(k);
            int dy = hover ? (int) Math.round(Math.sin(ahora / 150.0 + k * 0.8) * 1.5) : 0;
            g.fill(cx - 1, y + 46, cx + 17, y + 64, 0xFF1C1C24);
            g.renderItem(st, cx, y + 47 + dy);
            g.renderItemDecorations(font, st, cx, y + 47 + dy);
            cx += 20;
        }
        if (m.premio().contains("niv. XP")) {
            var xp = Hud.txt("+" + m.premio().replaceAll(".*?(\\d+) niv\\. XP.*", "$1") + " niv. XP");
            g.drawString(font, xp, cx + 2, y + 52, 0xFF55FF88, true);
        }

        // botones
        int rx = x + cw - 114;
        String et = hecha ? "RECLAMADA" : !libre ? "BLOQUEADA" : listo ? "RECLAMAR" : "EN CURSO";
        boolean sobre = activo && mx >= rx && mx < rx + 106 && my >= y + 8 && my < y + 26 && my > ly0 && my < ly1;
        float hb = anim.hover("r" + m.id(), sobre);
        float pr = anim.to("p" + m.id(), 0f, 9f);
        int ins = (int) (pr * 3);
        Hud.redondo(g, rx + ins, y + 8 + ins, 106 - ins * 2, 18 - ins * 2, hecha ? 0xFF2A2A32 : activo ? Cfg.mezcla(0xFFFFC83D, 0xFFFFE9A8, hb) : 0xFF22222A);
        var e = Hud.txt(et);
        g.drawString(font, e, rx + 53 - font.width(e) / 2, y + 13, activo ? 0xFF0A0A0E : 0xFF9A9AA2, false);
        if (activo) {
            final int cxr = rx + 53, cyr = y + 17;
            zonas.add(new Zona(rx, y + 8, 106, 18, () -> {
                if (my > ly0) { anim.set("p" + m.id(), 1f); Misiones.reclamar(m); rafagas.add(new long[]{cxr, cyr, Util.getMillis()}); }
            }));
        }
        if (!hecha && libre) {
            boolean sig = Tracker.sigue(m.id());
            boolean sb = mx >= rx && mx < rx + 106 && my >= y + 32 && my < y + 48 && my > ly0 && my < ly1;
            float hs = anim.hover("sg" + m.id(), sb);
            Hud.redondo(g, rx, y + 32, 106, 16, sig ? Cfg.mezcla(Cfg.acento(0xCC), ac(), hs) : Cfg.mezcla(0xFF22222A, 0xFF3A3A44, hs));
            var s = Hud.txt(sig ? "★ SIGUIENDO" : "☆ SEGUIR");
            g.drawString(font, s, rx + 53 - font.width(s) / 2, y + 36, sig ? 0xFF0A0A0E : Cfg.mezcla(0xFFC8C8D2, 0xFFFFFFFF, hs), false);
            zonas.add(new Zona(rx, y + 32, 106, 16, () -> { if (my > ly0) { Tracker.alternar(m.id()); clic(); } }));
        }
        var cat = Hud.txt(m.cat());
        g.drawString(font, cat, rx + 53 - font.width(cat) / 2, y + 54, 0xFF60606A, false);
    }

    private static int ac() { return Cfg.acento(); }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        for (int i = zonas.size() - 1; i >= 0; i--)
            if (zonas.get(i).dentro(mx, my)) { zonas.get(i).r().run(); return true; }
        return super.mouseClicked(mx, my, b);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scrollT -= (float) (delta * 44);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mod) {
        if (Misiones.TECLA.matches(key, scan) && !(buscar != null && buscar.isFocused())) { onClose(); return true; }
        return super.keyPressed(key, scan, mod);
    }
}
