package cl.notihud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;

import java.text.SimpleDateFormat;
import java.util.*;

/** Chat con el diseño de NotiHUD: burbujas con cabeza del jugador, entrada animada y desvanecido. */
final class ChatNH {
    private record Msg(Component texto, long t, UUID quien, boolean sistema) {}

    private static final List<Msg> L = new ArrayList<>();
    private static float scroll;
    private static final SimpleDateFormat HORA = new SimpleDateFormat("HH:mm");

    static void iniciar() {
        var bus = MinecraftForge.EVENT_BUS;
        // al final de la cadena: solo llegan los mensajes que nadie más ha desviado a un aviso
        bus.addListener(EventPriority.LOWEST, false, ClientChatReceivedEvent.Player.class,
                e -> add(e.getMessage(), e.getSender(), false));
        bus.addListener(EventPriority.LOWEST, false, ClientChatReceivedEvent.System.class,
                e -> { if (!e.isOverlay()) add(e.getMessage(), null, true); });
        bus.addListener(EventPriority.HIGHEST, false, RenderGuiOverlayEvent.Pre.class, e -> Cliente.seguro(() -> {
            if (Cfg.b("chat_nh") && e.getOverlay().id().equals(VanillaGuiOverlay.CHAT_PANEL.id())) {
                e.setCanceled(true);
                dibujar(e.getGuiGraphics());
            }
        }));
        bus.addListener((ScreenEvent.MouseScrolled.Pre e) -> {
            if (Cfg.b("chat_nh") && e.getScreen() instanceof ChatScreen) {
                scroll += (float) e.getScrollDelta() * 2;
                e.setCanceled(true);
            }
        });
    }

    private static void add(Component c, UUID q, boolean sis) {
        if (c == null || c.getString().isBlank()) return;
        L.add(new Msg(c, System.currentTimeMillis(), q, sis));
        if (L.size() > 300) L.remove(0);
        if (scroll > 0) scroll += 1;
    }

    private static void dibujar(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;
        Font f = mc.font;
        boolean abierto = mc.screen instanceof ChatScreen;
        if (!abierto) scroll = 0;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, L.size() - 1)));
        float es = Cfg.i("chat_escala") / 100f;
        int vh = (int) (g.guiHeight() / es);
        int an = Cfg.i("chat_ancho"), m = Cfg.i("margen");
        boolean cab = Cfg.b("chat_cabezas");
        int tx = cab ? 22 : 10;
        long ahora = System.currentTimeMillis(), vis = Cfg.i("chat_tiempo") * 1000L;
        int maxLin = abierto ? Math.max(14, Cfg.i("chat_lineas") * 2) : Cfg.i("chat_lineas");
        int y = vh - 46 - (abierto ? 4 : 0), lineas = 0;
        int ac = Cfg.acento();
        g.pose().pushPose();
        g.pose().scale(es, es, 1f);
        if (abierto) { // marco suave detrás del historial
            Hud.redondo(g, m - 4, vh - 46 - maxLin * 11 - 8, an + 8, maxLin * 11 + 12, Cfg.alfa(0xFF000000, 0.18f));
        }
        for (int i = L.size() - 1 - (abierto ? (int) scroll : 0); i >= 0; i--) {
            Msg mg = L.get(i);
            long edad = ahora - mg.t();
            float a = 1f;
            if (!abierto) {
                if (edad > vis) break;
                a = Math.min(1f, (vis - edad) / 800f);
            }
            float ent = Cfg.b("anim") ? Hud.suave(edad / 260f) : 1f;
            List<FormattedCharSequence> ls = f.split(mg.texto(), an - tx - (Cfg.b("chat_hora") ? 36 : 8));
            if (lineas > 0 && lineas + ls.size() > maxLin) break;
            lineas += ls.size();
            int h = ls.size() * 10 + 6;
            y -= h + 2;
            int x = m - (int) ((1 - ent) * 22);
            float al = a * ent;
            int col = mg.sistema() ? 0xFFFFC83D : ac;
            Hud.redondo(g, x + 1, y + 2, an, h, Cfg.alfa(0x66000000, al));
            Hud.redondo(g, x, y, an, h, Cfg.alfa(Cfg.fondo(), al));
            g.fill(x + 1, y + 3, x + 3, y + h - 3, Cfg.alfa(col, al));
            if (cab) {
                var info = mg.quien() == null || mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mg.quien());
                if (info != null) PlayerFaceRenderer.draw(g, info.getSkinLocation(), x + 6, y + (h - 12) / 2, 12);
                else g.drawString(f, Hud.txt(mg.sistema() ? "•" : "›"), x + 9, y + (h - 9) / 2, Cfg.alfa(col, al), true);
            }
            for (int k = 0; k < ls.size(); k++)
                g.drawString(f, ls.get(k), x + tx, y + 3 + k * 10, Cfg.alfa(0xFFFFFFFF, al), true);
            if (Cfg.b("chat_hora")) {
                var hr = Hud.txt(HORA.format(new Date(mg.t())));
                g.drawString(f, hr, x + an - 6 - f.width(hr), y + 3, Cfg.alfa(0xFF8A8A94, al), true);
            }
        }
        if (abierto && scroll > 0) {
            var t = Hud.txt("▲  " + (int) scroll + " mensajes más arriba  ·  rueda para bajar");
            g.drawString(f, t, m + 4, vh - 46 - maxLin * 11 - 20, Cfg.alfa(ac, 0.9f), true);
        }
        g.pose().popPose();
    }
}
