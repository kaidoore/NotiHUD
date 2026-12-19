package cl.notihud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import org.lwjgl.glfw.GLFW;

import java.util.*;

public class Mas {
    private static LivingEntity jefe, anterior;
    private static float fantasma = 1;
    private static long jefeDesde;
    private static boolean tabla;
    private static long antes = -1, ultimaMencion;

    static void iniciar() {
        var bus = MinecraftForge.EVENT_BUS;
        bus.addListener((TickEvent.ClientTickEvent e) -> { if (e.phase == TickEvent.Phase.END) Cliente.seguro(Mas::tick); });
        bus.addListener((RenderGuiEvent.Post e) -> Cliente.seguro(() -> dibujar(e.getGuiGraphics())));
        bus.addListener((InputEvent.Key e) -> {
            if (e.getKey() == GLFW.GLFW_KEY_F7 && e.getAction() == GLFW.GLFW_PRESS
                    && Minecraft.getInstance().screen == null) tabla = !tabla;
        });
        // oculta la barra original solo del jefe que ya mostramos
        bus.addListener((CustomizeGuiOverlayEvent.BossEventProgress e) -> {
            if (jefe != null && e.getBossEvent().getName().getString().equals(jefe.getDisplayName().getString()))
                e.setCanceled(true);
        });
        bus.addListener((PlaySoundEvent e) -> {
            if (e.getName().equals("item.totem.use") && e.getSound() != null)
                totem(e.getSound().getX(), e.getSound().getY(), e.getSound().getZ());
        });
        bus.addListener((ClientChatReceivedEvent.Player e) -> {
            var yo = Minecraft.getInstance().player;
            if (yo != null && !yo.getUUID().equals(e.getSender())) mencion(e.getMessage().getString());
        });
        bus.addListener((ClientChatReceivedEvent.System e) -> {
            String s = e.getMessage().getString();
            int corte = Math.max(s.indexOf('>'), s.indexOf('»'));
            if (!e.isOverlay() && corte >= 0) mencion(s.substring(corte + 1));
        });
    }

    private static void mencion(String texto) {
        var yo = Minecraft.getInstance().player;
        long ahora = System.currentTimeMillis();
        if (yo == null || ahora - ultimaMencion < 3000) return;
        if (!texto.toLowerCase(Locale.ROOT).contains(yo.getGameProfile().getName().toLowerCase(Locale.ROOT))) return;
        ultimaMencion = ahora;
        Hud.aviso("TE MENCIONARON", texto.length() > 90 ? texto.substring(0, 90) + "…" : texto, new ItemStack(Items.NAME_TAG));
        Cliente.sonar(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.5f, 1f);
    }

    private static void totem(double x, double y, double z) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        for (AbstractClientPlayer p : level.players())
            if (p.distanceToSqr(x, y, z) < 4) {
                Hud.epico("¡SE SALVÓ!", p.getGameProfile().getName() + " usó un tótem", new ItemStack(Items.TOTEM_OF_UNDYING));
                return;
            }
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) { jefe = anterior = null; antes = -1; return; }

        jefe = null;
        for (Entity en : mc.level.entitiesForRendering())
            if ((en instanceof WitherBoss || en instanceof EnderDragon) && en.isAlive() && en.distanceTo(mc.player) < 100) {
                jefe = (LivingEntity) en;
                break;
            }
        if (jefe != null && anterior == null) jefeDesde = System.currentTimeMillis();
        if (jefe != null && anterior == null)
            Cliente.sonar(jefe instanceof WitherBoss ? SoundEvents.WITHER_SPAWN : SoundEvents.ENDER_DRAGON_GROWL, 1f, 0.7f);
        anterior = jefe;

        long hora = mc.level.getDayTime() % 24000;
        if (mc.level.dimensionType().hasSkyLight() && antes >= 0 && antes < 13000 && hora >= 13000) {
            if (mc.level.getMoonPhase() == 0) Extras.titulo("LUNA LLENA", "Esta noche no estás solo.");
            else Extras.titulo("CAE LA NOCHE", "Busca refugio.");
        }
        antes = hora;
    }

    private static void dibujar(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.options.renderDebug) return;
        var f = mc.font;
        int w = g.guiWidth(), cx = w / 2;

        if (jefe != null && Cfg.b("jefes")) {
            int an = Math.min(220, w / 2), x = cx - an / 2;
            int y = 24 - (int) ((1 - Hud.atras((System.currentTimeMillis() - jefeDesde) / 700f)) * 50);
            float vida = Math.max(0, Math.min(1, jefe.getHealth() / jefe.getMaxHealth()));
            var nombre = Hud.txt("☠ " + jefe.getDisplayName().getString().toUpperCase(Locale.ROOT) + " ☠");
            Hud.sombra(g, x - 6, y - 3, an + 12, 22);
            g.drawString(f, nombre, cx - f.width(nombre) / 2, y, 0xFFFFFFFF, true);
            fantasma = vida > fantasma ? vida : fantasma + (vida - fantasma) * 0.04f; // la barra blanca va detras
            g.fill(x, y + 11, x + an, y + 15, 0xFF3A1014);
            g.fill(x, y + 11, x + (int) (an * fantasma), y + 15, 0xCCFFFFFF);
            g.fill(x, y + 11, x + (int) (an * vida), y + 15, 0xFFE0262B);
        }

        if (tabla) {
            List<Map.Entry<String, Integer>> l = Extras.ranking();
            int filas = Math.min(10, l.size()), x = cx - 80, y = 60;
            Hud.sombra(g, x, y, 160, 24 + Math.max(1, filas) * 16);
            var t = Hud.txt("TABLA DE MUERTES");
            g.drawString(f, t, cx - f.width(t) / 2, y + 6, 0xFFFFFFFF, true);
            g.fill(x + 10, y + 17, x + 150, y + 18, 0x59FFFFFF);
            if (filas == 0) g.drawString(f, Hud.txt("Nadie ha caído... todavía."), x + 12, y + 24, 0xFFC8C8D2, true);
            for (int i = 0; i < filas; i++) {
                var e = l.get(i);
                int fy = y + 22 + i * 16, color = i == 0 ? 0xFFFFC83D : 0xFFFFFFFF;
                g.drawString(f, Hud.txt((i + 1) + "."), x + 10, fy + 2, color, true);
                for (var p : mc.getConnection().getOnlinePlayers())
                    if (p.getProfile().getName().equals(e.getKey()))
                        PlayerFaceRenderer.draw(g, p.getSkinLocation(), x + 26, fy, 12);
                g.drawString(f, Hud.txt(e.getKey()), x + 44, fy + 2, color, true);
                g.drawString(f, Hud.txt(String.valueOf(e.getValue())), x + 140, fy + 2, color, true);
            }
        }
    }
}
