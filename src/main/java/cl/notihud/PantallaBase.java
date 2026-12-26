package cl.notihud;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Base de los menús: animación de apertura y de cierre, y adornos de ambiente en reposo. */
abstract class PantallaBase extends Screen {
    protected final long abierto = Util.getMillis();
    protected boolean cerrando;
    protected long tCierre;
    protected final Anim anim = new Anim();

    protected PantallaBase(Component t) { super(t); }

    /** 0..1: sube al abrir, baja al cerrar. Llamar una vez por cuadro al empezar a dibujar. */
    protected float ver() {
        anim.tick();
        long n = Util.getMillis();
        float a = Hud.suave((n - abierto) / 320f);
        if (cerrando) {
            float k = Math.min(1f, (n - tCierre) / 200f);
            a *= 1f - k * k;
            if (k >= 1f) minecraft.setScreen(null);
        }
        return a;
    }

    @Override
    public void onClose() {
        if (!Cfg.b("anim")) { super.onClose(); return; }
        if (!cerrando) { cerrando = true; tCierre = Util.getMillis(); }
    }

    /** Motas de luz que suben, borde con brillo que recorre el panel y esquinas con acento. */
    protected void ambiente(GuiGraphics g, int px, int py, int pw, int ph, long ahora, float ver) {
        if (!Cfg.b("anim")) return;
        for (int i = 0; i < 20; i++) {
            float vel = 0.010f + (i % 5) * 0.004f;
            float fx = ((i * 37 % 100) / 100f + (float) Math.sin(ahora / 2400.0 + i) * 0.02f + 1f) % 1f;
            float fy = 1f - (((i * 53 % 100) / 100f) + ahora * vel / 1000f) % 1f;
            int x = px + 4 + (int) (fx * (pw - 8)), y = py + 4 + (int) (fy * (ph - 8));
            int a = (int) ((50 + 40 * Math.sin(ahora / 420.0 + i)) * ver);
            g.fill(x, y, x + 2, y + 2, Cfg.acento(Math.max(0, a)));
        }
        int hx = px + (int) ((ahora / 6) % (pw + 120)) - 60;
        int x0 = Math.max(px, hx), x1 = Math.min(px + pw, hx + 60);
        if (x1 > x0) g.fill(x0, py, x1, py + 1, Cfg.acento(0xCC));
        int bx = px + pw - (int) ((ahora / 7) % (pw + 120)) + 60;
        int y0 = Math.max(px, bx - 60), y1 = Math.min(px + pw, bx);
        if (y1 > y0) g.fill(y0, py + ph - 1, y1, py + ph, Cfg.acento(0x99));
        int len = 8 + (int) (3 * Math.sin(ahora / 500.0));
        g.fill(px, py, px + len, py + 1, Cfg.acento()); g.fill(px, py, px + 1, py + len, Cfg.acento());
        g.fill(px + pw - len, py + ph - 1, px + pw, py + ph, Cfg.acento()); g.fill(px + pw - 1, py + ph - len, px + pw, py + ph, Cfg.acento());
    }
}
