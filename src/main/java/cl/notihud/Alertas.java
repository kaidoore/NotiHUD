package cl.notihud;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Mensajes de la barra de acción de otros mods, mostrados como una pastilla con el estilo del HUD. */
public class Alertas {
    private static String plano = "";
    private static long t0, ultimo;

    static void accion(Component c) {
        String s = c.getString().replaceAll("§.", "").trim();
        if (s.isEmpty()) return;
        long ahora = Util.getMillis();
        if (!s.equals(plano) || ahora - ultimo > 2600) { plano = s; t0 = ahora; }
        ultimo = ahora;
    }

    static void dibujar(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (plano.isEmpty() || !Cfg.b("alertas_mod") || mc.options.hideGui) return;
        long ahora = Util.getMillis(), vivo = ahora - ultimo;
        if (vivo > 2600) { plano = ""; return; }
        float entra = Hud.atras((ahora - t0) / 450f), sale = Hud.suave((2600 - vivo) / 350f);
        var f = mc.font;
        var t = Hud.txt(plano);
        int an = f.width(t) + 40, alto = 20;
        int vw = Cfg.w(g), vh = Cfg.h(g);
        int x = (vw - an) / 2, y = vh - 74 + (int) ((1 - entra) * 16) + (int) ((1 - sale) * 10);
        Hud.sombra(g, x, y, an, alto);
        g.fill(x, y + 3, x + 2, y + alto - 3, Cfg.acento());
        g.renderOutline(x, y, an, alto, Cfg.acento((int) (0x55 * sale)));
        Efectos.item3d(g, new ItemStack(Items.BELL), x + 14, y + 10, 5, (ahora / 9) % 360, 12);
        g.drawString(f, t, x + 28, y + 6, 0xFFFFFFFF, true);
    }
}
