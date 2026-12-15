package cl.notihud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;

import java.util.*;

public class Lista {
    private static long abierta = -1;

    static void iniciar() {
        MinecraftForge.EVENT_BUS.addListener((RenderGuiOverlayEvent.Pre e) -> {
            if (!Extras.on("tab") || !e.getOverlay().id().equals(VanillaGuiOverlay.PLAYER_LIST.id())) return;
            Minecraft mc = Minecraft.getInstance();
            if (!mc.options.keyPlayerList.isDown() || mc.getConnection() == null) { abierta = -1; return; }
            e.setCanceled(true);
            if (abierta < 0) abierta = System.currentTimeMillis();
            dibujar(e.getGuiGraphics(), mc, Hud.suave((System.currentTimeMillis() - abierta) / 250f));
        });
    }

    private static void dibujar(GuiGraphics g, Minecraft mc, float ver) {
        var f = mc.font;
        List<PlayerInfo> l = new ArrayList<>(mc.getConnection().getListedOnlinePlayers());
        l.sort(Comparator.comparing(p -> p.getProfile().getName(), String.CASE_INSENSITIVE_ORDER));
        Map<String, Integer> muertes = new HashMap<>();
        for (var e : Extras.ranking()) muertes.put(e.getKey(), e.getValue());

        int total = Math.min(60, l.size());
        int columnas = Math.max(1, (total + 14) / 15), filas = Math.min(15, Math.max(1, total));
        int col = Math.min(180, (g.guiWidth() - 20) / columnas);
        int w = columnas * col + 8, h = 30 + filas * 18;
        int x = (g.guiWidth() - w) / 2, y = 14 - (int) ((1 - ver) * 20);

        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        Hud.sombra(g, x, y, w, h);
        g.renderOutline(x, y, w, h, 0x59FFFFFF);
        var titulo = Hud.txt("JUGADORES  ·  " + l.size() + " EN LÍNEA");
        g.drawString(f, titulo, g.guiWidth() / 2 - f.width(titulo) / 2, y + 7, 0xFFFFFFFF, true);
        int medio = (int) ((w / 2 - 10) * ver);
        g.fill(g.guiWidth() / 2 - medio, y + 20, g.guiWidth() / 2 + medio, y + 21, 0xFFFFFFFF);

        for (int i = 0; i < total; i++) {
            PlayerInfo p = l.get(i);
            int px = x + 4 + (i / 15) * col, py = y + 26 + (i % 15) * 18;
            boolean espectador = p.getGameMode() == GameType.SPECTATOR;
            Hud.redondo(g, px + 2, py, col - 4, 16, 0xFF18181E);
            Hud.redondo(g, px + 4, py + 1, 14, 14, 0xFFFFFFFF);
            PlayerFaceRenderer.draw(g, p.getSkinLocation(), px + 5, py + 2, 12);
            // conserva prefijos y colores que pongan los plugins
            Component nombre = p.getTabListDisplayName() != null ? p.getTabListDisplayName()
                    : Hud.txt(p.getProfile().getName());
            int ping = p.getLatency();
            int color = ping < 100 ? 0xFF55FF88 : ping < 250 ? 0xFFFFC83D : 0xFFFF5555;
            g.enableScissor(px + 22, py, px + col - 62, py + 16);
            g.drawString(f, nombre, px + 22, py + 4, espectador ? 0xFF808088 : 0xFFFFFFFF, true);
            g.disableScissor();
            g.drawString(f, Hud.txt("☠ " + muertes.getOrDefault(p.getProfile().getName(), 0)), px + col - 58, py + 4, 0xFFC8C8D2, true);
            var ms = Hud.txt(ping + " ms");
            g.drawString(f, ms, px + col - 7 - f.width(ms), py + 4, color, true);
        }
        g.pose().popPose();
    }
}
