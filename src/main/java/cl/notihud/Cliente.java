package cl.notihud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;

import java.nio.file.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Cliente {
    private static final List<Pattern> EN_CHAT = new ArrayList<>();

    private static boolean avisado;

    // un error del HUD nunca debe cerrar el juego: se registra una vez y se sigue
    static void seguro(Runnable r) {
        try { r.run(); } catch (Throwable t) {
            if (!avisado) { avisado = true; t.printStackTrace(); }
        }
    }

    static void iniciar() {
        cargarFiltros();
        Extras.iniciar();
        RuletaCompat.iniciar();
        ChatNH.iniciar();
        Mas.iniciar();
        Lista.iniciar();
        FMLJavaModLoadingContext.get().getModEventBus().addListener((RegisterKeyMappingsEvent e) -> { e.register(Misiones.TECLA); e.register(Guia.TECLA_PING); e.register(AjustesPantalla.TECLA); e.register(NovedadesPantalla.TECLA); });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) { seguro(Misiones::tick); seguro(Guia::tick); }
        });
        MinecraftForge.EVENT_BUS.addListener((ClientChatReceivedEvent.System e) -> {
            if (e.isOverlay()) { // barra de acción de otros mods → pastilla con estilo NotiHUD
                if (Cfg.b("alertas_mod")) { Alertas.accion(e.getMessage()); e.setCanceled(true); }
            } else if (alHud(e.getMessage())) e.setCanceled(true);
        });
        MinecraftForge.EVENT_BUS.addListener((ClientChatReceivedEvent.Player e) -> {
            if (Guia.recibir(e.getMessage().getString(), e.getSender())) e.setCanceled(true);
        });
        MinecraftForge.EVENT_BUS.addListener((RenderLevelStageEvent e) -> seguro(() -> Guia.mundo(e)));
        MinecraftForge.EVENT_BUS.addListener((RenderGuiEvent.Post e) -> seguro(() -> Cfg.escalado(e.getGuiGraphics(), g -> {
            Hud.dibujar(g); Tracker.dibujar(g); Guia.dibujar(g); Alertas.dibujar(g);
        })));
    }

    // config/notihud.txt: una expresion regular por linea; lo que coincida se queda en el chat
    private static void cargarFiltros() {
        Path f = FMLPaths.CONFIGDIR.get().resolve("notihud.txt");
        try {
            if (!Files.exists(f)) Files.writeString(f, "# Lo que coincida se queda en el chat\n^<\n»\n");
            for (String l : Files.readAllLines(f))
                if (!l.isBlank() && !l.startsWith("#")) EN_CHAT.add(Pattern.compile(l));
        } catch (Exception e) {
            java.lang.System.err.println("NotiHUD: error en notihud.txt: " + e.getMessage());
        }
    }

    private static final Pattern MISION = Pattern.compile("^(.+?) completó la misión «(.+)» \\(NV (\\d)\\)$");
    private static final Pattern RANGO = Pattern.compile("^(.+?) alcanzó el rango (.+)$");
    private static final Pattern CHAT_RE = Pattern.compile("^((?:\\[[^\\]]{1,24}\\]\\s*)*)([^\\s:»>\\[\\]]{1,24})\\s?[:»>]\\s");
    private static final Pattern ETIQUETA_CHAT = Pattern.compile("(?i)hermandad|team|equipo|clan|guild|global|local|chat|mp|pm|susurro");

    private static boolean esDedsafio(Component c) {
        if (c.getContents() instanceof TranslatableContents t) {
            if (t.getKey().contains("customgear")) return true;
            for (Object a : t.getArgs()) if (a instanceof Component x && esDedsafio(x)) return true;
        }
        for (Component h : c.getSiblings()) if (esDedsafio(h)) return true;
        return false;
    }

    /** ¿Parece el mensaje de un jugador (chat normal, de hermandad o de equipo)? */
    private static boolean pareceChat(String s) {
        if (s.startsWith("<")) return true;
        Matcher m = CHAT_RE.matcher(s);
        if (!m.find()) return false;
        if (ETIQUETA_CHAT.matcher(m.group(1)).find()) return true;
        var red = Minecraft.getInstance().getConnection();
        if (red != null) for (PlayerInfo p : red.getOnlinePlayers()) if (p.getProfile().getName().equalsIgnoreCase(m.group(2))) return true;
        return false;
    }

    private static void misionCompletada(String quien, String titulo, int tier) {
        var yo = Minecraft.getInstance().player;
        boolean propio = yo != null && yo.getGameProfile().getName().equals(quien);
        if (!propio && tier < Cfg.i("misiones_otros_min")) return;
        var mi = Misiones.porTitulo(titulo);
        ItemStack ic = mi != null ? Misiones.icono(mi) : new ItemStack(Items.WRITABLE_BOOK);
        if (tier >= 5) Hud.epico(propio ? "¡MISIÓN COMPLETADA!" : quien.toUpperCase() + " COMPLETÓ", titulo, ic);
        else Hud.aviso(propio ? "MISIÓN COMPLETADA" : "MISIÓN DEL SERVIDOR", propio ? titulo + "  ·  NV " + tier : quien + " completó «" + titulo + "»", ic);
        sonar(SoundEvents.PLAYER_LEVELUP, propio ? 1f : 1.4f, propio ? 0.5f : 0.25f);
    }

    private static void rangoSubido(String quien, String rango) {
        var yo = Minecraft.getInstance().player;
        boolean propio = yo != null && yo.getGameProfile().getName().equals(quien);
        if (propio) Hud.epico("¡NUEVO RANGO!", rango, new ItemStack(Items.NETHER_STAR));
        else Hud.aviso("NUEVO RANGO", quien + " alcanzó el rango " + rango, new ItemStack(Items.NETHER_STAR));
        sonar(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.7f);
    }

    private static boolean alHud(Component msg) {
        String s = msg.getString().replaceAll("§.", "").trim();
        TranslatableContents t = msg.getContents() instanceof TranslatableContents c ? c : null;
        String key = t == null ? "" : t.getKey();
        if (key.equals("arguments.objective.notFound") || key.startsWith("commands.trigger.failed")) { Misiones.fallo(key); return true; }

        // avisos a operadores por el datapack de misiones: "[Admin: Se ha activado el desencadenante [nq_claim]...]"
        if (s.contains("nq_claim")) return true;
        Matcher mq = MISION.matcher(s);
        if (mq.matches()) { misionCompletada(mq.group(1), mq.group(2), Integer.parseInt(mq.group(3))); return true; }
        Matcher mr = RANGO.matcher(s);
        if (mr.matches()) { rangoSubido(mr.group(1), mr.group(2)); return true; }
        if (Guia.recibir(s, null)) return true;
        if (key.startsWith("death.")) {
            if (!Cfg.b("muerte_tarjeta")) return false;
            Object[] a = t.getArgs();
            String victima = a.length == 0 ? "???" : a[0] instanceof Component x ? x.getString() : String.valueOf(a[0]);
            int n = Extras.contarMuerte(victima);
            Hud.muerte(victima, s + "  ·  muerte n.º " + n, cara(victima));
            sonar(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8f, 0.6f);
            return true;
        }
        if (!Cfg.b("avisos")) return false;
        // chat de jugadores y respuestas largas (/help, listas) se quedan en el chat
        boolean dedsafio = esDedsafio(msg);
        if (!dedsafio) {
            if (Cfg.b("chat_solo") && pareceChat(s)) return false;
            if (s.isEmpty() || s.length() > 160 || s.contains("\n")) return false;
            for (Pattern p : EN_CHAT) if (p.matcher(s).find()) return false;
        } else if (!s.isEmpty()) Novedades.agregar("SERVIDOR", "Dedsafio", s);
        if (s.isEmpty()) return false;
        String corto = s.length() > 220 ? s.substring(0, 217) + "…" : s;

        if (key.startsWith("chat.type.advancement")) { Logros.recibir(key, t.getArgs(), s); return true; }
        else if (key.startsWith("multiplayer.player.joined")) Hud.aviso("SE CONECTÓ", s, new ItemStack(Items.EMERALD));
        else if (key.startsWith("multiplayer.player.left")) Hud.aviso("SE FUE", s, new ItemStack(Items.OAK_DOOR));
        else if (dedsafio) Hud.aviso("DEDSAFIO", corto, new ItemStack(Items.TOTEM_OF_UNDYING));
        else Hud.aviso("SERVIDOR", corto, new ItemStack(Items.BELL));
        sonar(SoundEvents.NOTE_BLOCK_BELL.value(), 1.4f, 0.2f);
        return true;
    }

    private static ResourceLocation cara(String nombre) {
        var red = Minecraft.getInstance().getConnection();
        if (red == null) return null;
        for (PlayerInfo p : red.getOnlinePlayers())
            if (nombre.contains(p.getProfile().getName())) return p.getSkinLocation();
        return null;
    }

    static void sonar(SoundEvent s, float tono, float volumen) {
        if (Cfg.volumen() > 0) Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(s, tono, volumen * Cfg.volumen()));
    }
}
