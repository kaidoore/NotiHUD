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
    record Mision(int id, String cat, String titulo, String desc, String tipo, String obj, long meta,
                  String icono, String premio, String items, int req, int tier) {}

    static final int[] PTS = {0, 1, 2, 4, 7, 12, 20};
    static final int[] COLOR = {0xFF9A9AA2, 0xFFFFFFFF, 0xFF55FF88, 0xFF55C8FF, 0xFFB070FF, 0xFFFFC83D, 0xFFFF5566};
    static final KeyMapping TECLA = new KeyMapping("key.notihud.misiones", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.notihud");
    private static final Map<Integer, Mision> POR_ID = new HashMap<>();
    private static final Map<Integer, Boolean> DISP = new HashMap<>();
    private static final Set<Integer> avisadas = new HashSet<>();
    private static boolean base;
    private static int tic, ultimo = -1;

    static { for (Mision m : Datos.TODAS) POR_ID.put(m.id(), m); }

    // si falta el mod de una mision, se oculta
    static boolean disponible(Mision m) {
        return DISP.computeIfAbsent(m.id(), k -> {
            try {
                ResourceLocation r = new ResourceLocation(m.obj());
                return switch (m.tipo()) {
                    case "kill" -> ForgeRegistries.ENTITY_TYPES.containsKey(r);
                    case "mine" -> ForgeRegistries.BLOCKS.containsKey(r);
                    case "craft", "use" -> ForgeRegistries.ITEMS.containsKey(r);
                    default -> BuiltInRegistries.CUSTOM_STAT.containsKey(r);
                };
            } catch (Throwable t) { return false; }
        });
    }

    static boolean desbloqueada(Mision m, Set<Integer> rec) {
        if (m.req() == 0) return true;
        Mision p = POR_ID.get(m.req());
        return p == null || !disponible(p) || rec.contains(p.id());
    }

    static String requiere(Mision m) {
        Mision p = POR_ID.get(m.req());
        return p == null ? "" : p.titulo();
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
        String o = m.obj();
        if (o.endsWith("_one_cm")) return v >= 100000 ? String.format("%.1f km", v / 100000.0) : (v / 100) + " m";
        if (o.endsWith("time_since_death") || o.endsWith("play_time"))
            return v >= 72000 ? String.format("%.1f h", v / 72000.0) : (v / 1200) + " min";
        if (o.contains("damage")) return String.valueOf(v / 10);
        return String.valueOf(v);
    }

    private static Map<String, Mision> porTitulo;

    static Mision porTitulo(String t) {
        if (porTitulo == null) { porTitulo = new HashMap<>(); for (Mision m : Datos.TODAS) porTitulo.putIfAbsent(m.titulo(), m); }
        return porTitulo.get(t);
    }

    static ItemStack icono(Mision m) {
        ResourceLocation r = new ResourceLocation(m.icono());
        return ForgeRegistries.ITEMS.containsKey(r) ? new ItemStack(ForgeRegistries.ITEMS.getValue(r)) : new ItemStack(Items.PAPER);
    }

    static String clave() {
        var s = Minecraft.getInstance().getCurrentServer();
        return "misiones6." + (s == null ? "local" : s.ip.replace(':', '_'));
    }

    static Set<Integer> reclamadas() {
        Set<Integer> r = new HashSet<>();
        for (String x : Extras.get(clave(), "").split(",")) if (!x.isBlank()) r.add(Integer.parseInt(x.trim()));
        return r;
    }

    private static void guardar(Set<Integer> r) {
        Extras.set(clave(), String.join(",", r.stream().map(String::valueOf).toList()));
    }

    static int puntos(Set<Integer> rec) {
        int p = 0;
        for (int id : rec) { Mision m = POR_ID.get(id); if (m != null) p += PTS[m.tier()]; }
        return p;
    }

    static int rango(int pts) {
        int r = 0;
        for (int i = 0; i < Datos.UMBRAL.length; i++) if (pts >= Datos.UMBRAL[i]) r = i;
        return r;
    }

    // el servidor (datapack) revisa que no se repita; aqui solo se pide y se recuerda
    static void reclamar(Mision m) {
        Set<Integer> r = reclamadas();
        if (r.contains(m.id()) || !desbloqueada(m, r) || progreso(m) < m.meta()) return;
        int antes = rango(puntos(r));
        r.add(m.id());
        guardar(r);
        ultimo = m.id();
        if (Tracker.sigue(m.id())) Tracker.alternar(m.id());
        Minecraft.getInstance().player.connection.sendCommand("trigger nq_claim set " + m.id());
        Cliente.sonar(SoundEvents.PLAYER_LEVELUP, 1f, 0.7f);
        if (rango(puntos(r)) > antes)
            Hud.epico("¡NUEVO RANGO!", Datos.RANGOS[rango(puntos(r))], new ItemStack(Items.NETHER_STAR));
    }

    // si el servidor rechaza el canje (datapack ausente o aun no habilitado), se deshace
    static void fallo(String key) {
        if (ultimo > 0) { Set<Integer> r = reclamadas(); r.remove(ultimo); guardar(r); ultimo = -1; }
        String t = key.equals("arguments.objective.notFound")
                ? "El servidor no tiene el datapack de misiones (carpeta del mundo > datapacks)"
                : "Espera un momento y vuelve a intentarlo";
        Hud.aviso("MISIONES", t, new ItemStack(Items.BARRIER));
    }

    static void probar() {
        var p = Minecraft.getInstance().player;
        if (p != null) p.connection.sendCommand("trigger nq_claim set 999");
    }

    static void pedir() {
        var c = Minecraft.getInstance().getConnection();
        if (c != null) c.send(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.REQUEST_STATS));
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) { avisadas.clear(); base = false; tic = 0; return; }
        while (TECLA.consumeClick()) if (mc.screen == null) mc.setScreen(new PantallaMisiones());
        while (AjustesPantalla.TECLA.consumeClick()) if (mc.screen == null) mc.setScreen(new AjustesPantalla());
        tic++;
        if (tic % 600 == 1 || (tic % 40 == 5 && !Tracker.ids().isEmpty())) pedir();
        if (tic % 600 == 40) {
            Set<Integer> rec = reclamadas();
            List<Mision> nuevas = new ArrayList<>();
            for (Mision m : Datos.TODAS) {
                if (!disponible(m) || rec.contains(m.id()) || !desbloqueada(m, rec) || progreso(m) < m.meta()) continue;
                // la primera pasada solo memoriza lo que ya estaba cumplido
                if (avisadas.add(m.id()) && base) nuevas.add(m);
            }
            base = true;
            if (nuevas.size() > 3) {
                Hud.aviso("MISIONES LISTAS", nuevas.size() + " misiones esperan su recompensa  ·  J", new ItemStack(Items.WRITABLE_BOOK));
                Cliente.sonar(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            } else for (Mision m : nuevas) {
                if (m.tier() >= 5) Hud.epico("¡MISIÓN LISTA!", m.titulo() + "  ·  J para reclamar", icono(m));
                else Hud.aviso("MISIÓN LISTA", m.titulo() + "  ·  J para reclamar", icono(m));
                Cliente.sonar(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            }
        }
    }
}
