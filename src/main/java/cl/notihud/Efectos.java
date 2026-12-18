package cl.notihud;

import com.mojang.math.Axis;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Matrix4f;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Locale;

public class Efectos {
    /** Objeto 3D que gira de verdad (no un icono plano). Si los efectos 3D están apagados, dibuja el icono normal. */
    static void item3d(GuiGraphics g, ItemStack st, float cx, float cy, float tam, float yaw, float inclina) {
        if (st == null || st.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (!Cfg.b("efectos3d")) {
            g.pose().pushPose();
            g.pose().translate(cx, cy, 0);
            g.pose().scale(tam / 8f, tam / 8f, 1);
            g.renderItem(st, -8, -8);
            g.pose().popPose();
            return;
        }
        var modelo = mc.getItemRenderer().getModel(st, mc.level, mc.player, 0);
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(cx, cy, 150);
        ps.mulPoseMatrix(new Matrix4f().scaling(1, -1, 1));
        ps.scale(tam * 2f, tam * 2f, tam * 2f);
        ps.mulPose(Axis.XP.rotationDegrees(inclina));
        ps.mulPose(Axis.YP.rotationDegrees(yaw));
        boolean plano = !modelo.usesBlockLight();
        if (plano) Lighting.setupForFlatItems();
        mc.getItemRenderer().render(st, ItemDisplayContext.GUI, false, ps, g.bufferSource(), 15728880, OverlayTexture.NO_OVERLAY, modelo);
        g.flush();
        if (plano) Lighting.setupFor3DItems();
        ps.popPose();
    }

    // particulas sin estado: cada una sale del centro segun su indice y el tiempo
    static void chispas(GuiGraphics g, int cx, int cy, long t, int color) {
        if (t < 0 || t > 1400) return;
        for (int i = 0; i < 36; i++) {
            double ang = i * 2.399, d = (25 + i * 7 % 60) * Hud.suave(t / 900f);
            int x = cx + (int) (Math.cos(ang) * d * 1.6), y = cy + (int) (Math.sin(ang) * d + t * t / 40000.0);
            int a = (int) (255 * (1 - t / 1400f));
            g.fill(x, y, x + 2, y + 2, (a << 24) | (i % 3 == 0 ? 0xFFFFFF : color));
        }
    }

    private static void centrado(GuiGraphics g, Font f, Component c, int x, int y, float escala, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(escala, escala, 1);
        g.drawString(f, c, -f.width(c) / 2, 0, color, true);
        g.pose().popPose();
    }

    static void epico(GuiGraphics g, Font f, Hud.Epico e, long t) {
        int cx = Cfg.w(g) / 2, cy = Math.max(75, Cfg.h(g) / 4);
        float ver = Math.min(Hud.suave(t / 400f), Hud.suave((5000 - t) / 500f));
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(t / 30f));
        for (int i = 0; i < 12; i++) {
            g.pose().mulPose(Axis.ZP.rotationDegrees(30));
            g.fill(18, -2, 18 + (int) (30 * ver), 2, ((int) (90 * ver) << 24) | 0xFFC83D);
        }
        g.pose().popPose();
        chispas(g, cx, cy, t, 0xFFC83D);
        g.pose().pushPose();
        g.pose().translate(cx, cy, 100);
        float s = 2.2f * ver + (t < 600 ? (float) Math.sin(t / 600.0 * Math.PI) * 0.6f : 0);
        g.pose().scale(s, s, 1);
        item3d(g, e.icono(), 0, 0, 8, (t / 6f) % 360, 12);
        g.pose().popPose();
        if (ver < 0.4f) return;
        Component nombre = Hud.txt(e.texto());
        int w = Math.max(160, f.width(nombre) + 30);
        Hud.sombra(g, cx - w / 2, cy + 24, w, 36);
        g.renderOutline(cx - w / 2, cy + 24, w, 36, 0xFFFFC83D);
        g.enableScissor(cx - w / 2, cy + 24, cx + w / 2, cy + 60);
        int bx = cx - w / 2 - 30 + (int) ((w + 60) * Hud.suave((t - 500) / 1000f));
        for (int i = 0; i < 14; i++) g.fill(bx + i, cy + 24, bx + i + 1, cy + 60, 0x26FFFFFF);
        g.disableScissor();
        chispas(g, cx, cy, t - 1500, 0xFFFFFF);
        centrado(g, f, Hud.txt(e.titulo()), cx, cy + 29, 1, 0xFFFFC83D);
        centrado(g, f, nombre, cx, cy + 43, 1.2f, 0xFFFFFFFF);
    }

    static void dia(GuiGraphics g, Font f, String titulo, String frase, long t) {
        int cx = Cfg.w(g) / 2, y = Cfg.h(g) / 4;
        float ver = Math.min(Hud.suave(t / 500f), Hud.suave((4500 - t) / 600f));
        int alto = (int) (28 * ver);
        for (int i = 0; i < 20; i++) // banda oscura que se desvanece a los lados
            g.fill(cx - 200 + i * 10, y + 14 - alto, cx + 200 - i * 10, y + 14 + alto, 0x0A000000);
        int medio = (int) (110 * ver);
        g.fill(cx - medio, y - 9, cx + medio, y - 8, 0xFFFFFFFF);
        g.fill(cx - medio, y + 35, cx + medio, y + 36, 0xFFFFFFFF);
        if (ver < 0.3f) return;
        item3d(g, new ItemStack(Items.CLOCK), cx, y - 20, 9, (t / 5f) % 360, 10);
        float escala = 2.6f;
        int x = -(int) (f.width(Hud.txt(titulo)) * escala) / 2;
        for (int i = 0; i < titulo.length(); i++) { // letras que caen una a una
            Component letra = Hud.txt(String.valueOf(titulo.charAt(i)));
            float caida = Hud.suave((t - i * 90) / 300f);
            if (caida > 0) {
                g.pose().pushPose();
                g.pose().translate(cx + x, y - 2 - (1 - caida) * 25, 0);
                g.pose().scale(escala, escala, 1);
                g.drawString(f, letra, 0, 0, 0xFFFFFFFF, true);
                g.pose().popPose();
            }
            x += (int) (f.width(letra) * escala);
        }
        if (t > 900) centrado(g, f, Hud.txt(frase), cx, y + 23, 1, 0xFFC8C8D2);
        chispas(g, cx, y + 10, t - 700, 0xC8C8D2);
    }

    // tarjeta compacta bajo Jade: se nota sin tapar la vista
    static void muerte(GuiGraphics g, Font f, Hud.Muerte m, long t) {
        int w = Cfg.w(g), h = Cfg.h(g);
        if (t < 900) {
            int a = (int) (150 * (1 - t / 900f));
            for (int i = 0; i < 8; i++)
                g.renderOutline(i * 2, i * 2, w - i * 4, h - i * 4, ((a * (8 - i) / 8) << 24) | 0xE0262B);
        }
        Component titulo = Hud.txt(m.nombre().toUpperCase(Locale.ROOT) + " HA CAÍDO");
        Component causa = Hud.txt(m.causa());
        int an = Math.max((int) (f.width(titulo) * 1.3f), f.width(causa)) + 50;
        float ver = Math.min(Hud.suave(t / 300f), Hud.suave((6000 - t) / 500f));
        int tiembla = t < 600 ? (int) (Math.sin(t / 18.0) * 4 * (1 - t / 600f)) : 0;
        int x = w / 2 - an / 2 + tiembla, y = 46 - (int) ((1 - ver) * 90);
        Hud.sombra(g, x, y, an, 34);
        g.fill(x, y + 3, x + 2, y + 31, 0xFFE0262B);
        if (m.cara() != null) PlayerFaceRenderer.draw(g, m.cara(), x + 8, y + 5, 24);
        else item3d(g, new ItemStack(Items.SKELETON_SKULL), x + 20, y + 17, 11, (t / 4f) % 360, 12);
        if (t > 700) g.fill(x + 8, y + 5, x + 32, y + 29, 0x66700000);
        int tx = x + 40;
        g.pose().pushPose();
        g.pose().translate(tx, y + 5, 0);
        g.pose().scale(1.3f, 1.3f, 1);
        if (t < 600 || t % 1800 < 120) {
            g.drawString(f, titulo, -1, 0, 0xFF00E5FF, false);
            g.drawString(f, titulo, 1, 0, 0xFFFF0040, false);
        }
        g.drawString(f, titulo, 0, 0, 0xFFFFFFFF, true);
        g.pose().popPose();
        g.drawString(f, causa, tx, y + 21, 0xFFC8C8D2, true);
        g.fill(x, y + 33, x + (int) (an * (1 - t / 6000f)), y + 34, 0xFFE0262B);
        chispas(g, x + 20, y + 17, t, 0xE0262B);
    }
}
