package cl.notihud;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.StatsCounter;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.lwjgl.glfw.GLFW;

import java.util.*;

public class Misiones {
    record Mision(int id, String cat, String titulo, String desc, String tipo, String obj, long meta, String icono, String premio) {}

    static final KeyMapping TECLA = new KeyMapping("key.notihud.misiones", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.notihud");
    private static final Set<Integer> avisadas = new HashSet<>();
    private static boolean base;
    private static int tic;

    // el progreso sale de las estadisticas reales del servidor; si un mod no esta, la mision se oculta
    static boolean disponible(Mision m) {
        ResourceLocation r = new ResourceLocation(m.obj());
        return switch (m.tipo()) {
            case "kill" -> ForgeRegistries.ENTITY_TYPES.containsKey(r);
            case "mine" -> ForgeRegistries.BLOCKS.containsKey(r);
            case "craft", "use" -> ForgeRegistries.ITEMS.containsKey(r);
            default -> BuiltInRegistries.CUSTOM_STAT.containsKey(r);
        };
    }

    static long progreso(Mision m) {
        try { return leer(m); } catch (Throwable t) { return 0; }
    }

    private static long leer(Mision m) {
        var p = Minecraft.getInstance().player;
        if (p == null) return 0;
        StatsCounter s = p.getStats();
        ResourceLocation r = new ResourceLocation(m.obj());
        return switch (m.tipo()) {
            case "kill" -> s.getValue(Stats.ENTITY_KILLED, ForgeRegistries.ENTITY_TYPES.getValue(r));
            case "mine" -> s.getValue(Stats.BLOCK_MINED, ForgeRegistries.BLOCKS.getValue(r));
            case "craft" -> s.getValue(Stats.ITEM_CRAFTED, ForgeRegistries.ITEMS.getValue(r));
            case "use" -> s.getValue(Stats.ITEM_USED, ForgeRegistries.ITEMS.getValue(r));
            default -> { // el registro compara por identidad: hay que usar la instancia registrada
                ResourceLocation reg = BuiltInRegistries.CUSTOM_STAT.get(r);
                yield reg == null ? 0 : s.getValue(Stats.CUSTOM.get(reg));
            }
        };
    }

    static String fmt(Mision m, long v) {
        if (m.obj().endsWith("_one_cm")) return v >= 100000 ? String.format("%.1f km", v / 100000.0) : (v / 100) + " m";
        if (m.obj().endsWith("time_since_death") || m.obj().endsWith("play_time")) return (v / 1200) + " min";
        return String.valueOf(v);
    }

    static ItemStack icono(Mision m) {
        ResourceLocation r = new ResourceLocation(m.icono());
        return ForgeRegistries.ITEMS.containsKey(r) ? new ItemStack(ForgeRegistries.ITEMS.getValue(r)) : new ItemStack(Items.PAPER);
    }

    private static String clave() {
        var s = Minecraft.getInstance().getCurrentServer();
        return "misiones." + (s == null ? "local" : s.ip.replace(':', '_'));
    }

    static Set<Integer> reclamadas() {
        Set<Integer> r = new HashSet<>();
        for (String x : Extras.get(clave(), "").split(",")) if (!x.isBlank()) r.add(Integer.parseInt(x.trim()));
        return r;
    }

    // el servidor (datapack) revisa que no se repita; aqui solo se pide y se recuerda
    static void reclamar(Mision m) {
        Set<Integer> r = reclamadas();
        r.add(m.id());
        Extras.set(clave(), String.join(",", r.stream().map(String::valueOf).toList()));
        Minecraft.getInstance().player.connection.sendCommand("trigger nq_claim set " + m.id());
        Cliente.sonar(SoundEvents.PLAYER_LEVELUP, 1f, 0.7f);
    }

    static void pedir() {
        var c = Minecraft.getInstance().getConnection();
        if (c != null) c.send(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.REQUEST_STATS));
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) { avisadas.clear(); base = false; tic = 0; return; }
        while (TECLA.consumeClick()) if (mc.screen == null) mc.setScreen(new PantallaMisiones());
        tic++;
        if (tic % 600 == 1) pedir();
        if (tic % 600 == 40) {
            Set<Integer> rec = reclamadas();
            for (Mision m : Datos.TODAS) {
                if (!disponible(m) || rec.contains(m.id()) || progreso(m) < m.meta()) continue;
                // la primera pasada solo memoriza lo que ya estaba cumplido
                if (avisadas.add(m.id()) && base) {
                    Hud.epico("¡MISIÓN LISTA!", m.titulo() + "  ·  J para reclamar", icono(m));
                    Cliente.sonar(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
                }
            }
            base = true;
        }
    }
}
