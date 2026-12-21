package cl.notihud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.event.TickEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;

/**
 * Compatibilidad con el mod "Dedsafio Recreation" (customgear), sin modificar ni copiar su código:
 * todo se hace por reflexión y solo si el mod está instalado. Permite mover y reducir la ruleta de dificultad
 * y evitar que las ruletas de guía se repitan.
 */
final class RuletaCompat {
    private static final String BASE = "com.abner.customgear.client.";
    private static final String ID_RULETA = "customgear:difficulty_roulette";
    private static final String[] CLAVES_GUIA = {"enciclopedia", "mapa", "hermandad", "emotes", "misiones"};

    private static Boolean ok;
    private static Field fMini, fQueue, fCurrent, fPend;
    private static Method mArea, mFinish, mAnuncio, mChallenge, mTitulo;
    private static boolean empujado;
    private static final Set<Integer> aprobadas = new HashSet<>();
    private static Set<String> titulosGuia = new HashSet<>();
    private static int tic;

    static void iniciar() {
        var bus = MinecraftForge.EVENT_BUS;
        bus.addListener(EventPriority.LOWEST, false, RenderGuiOverlayEvent.Pre.class, e -> Cliente.seguro(() -> pre(e)));
        bus.addListener(EventPriority.HIGHEST, false, RenderGuiOverlayEvent.Post.class, e -> Cliente.seguro(() -> post(e)));
        bus.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) Cliente.seguro(RuletaCompat::tick);
        });
    }

    private static boolean listo() {
        if (ok != null) return ok;
        try {
            ClassLoader cl = RuletaCompat.class.getClassLoader();
            Class<?> dr = Class.forName(BASE + "DifficultyRoulette", false, cl);
            Class<?> ent = Class.forName(BASE + "DifficultyRoulette$Entry", false, cl);
            Class<?> adm = Class.forName(BASE + "anuncio.AnuncioAdminCliente", false, cl);
            Class<?> pkt = Class.forName("com.abner.customgear.anuncio.MostrarAnuncioPacket", false, cl);
            fMini = campo(dr, "mini");
            fQueue = campo(dr, "QUEUE");
            fCurrent = campo(dr, "current");
            fPend = campo(adm, "PEND");
            mArea = metodo(dr, "areaMini");
            mFinish = metodo(dr, "finish");
            mAnuncio = metodo(ent, "anuncio");
            mChallenge = metodo(ent, "challenge");
            mTitulo = metodo(pkt, "titulo");
            ok = true;
        } catch (Throwable t) {
            ok = false; // el mod no está instalado o cambió por dentro: no se hace nada
        }
        return ok;
    }

    private static Field campo(Class<?> c, String n) throws Exception { Field f = c.getDeclaredField(n); f.setAccessible(true); return f; }
    private static Method metodo(Class<?> c, String n) throws Exception { Method m = c.getDeclaredMethod(n); m.setAccessible(true); return m; }

    // ---------- posición y tamaño ----------
    private static void pre(RenderGuiOverlayEvent.Pre e) {
        if (e.isCanceled() || !e.getOverlay().id().toString().equals(ID_RULETA)) return;
        if (!Cfg.b("ruleta_mover") && !Cfg.b("ruleta_mini")) return;
        if (!listo()) return;
        try {
            if (fCurrent.get(null) == null) return;
            if (Cfg.b("ruleta_mini") && !fMini.getBoolean(null)) fMini.setBoolean(null, true);
            boolean mini = fMini.getBoolean(null);
            if (!Cfg.b("ruleta_mover")) return;
            GuiGraphics g = e.getGuiGraphics();
            int w = g.guiWidth(), h = g.guiHeight();
            float cx = w / 2f, cy = h / 2f;
            if (mini) { float[] a = (float[]) mArea.invoke(null); cx = a[0]; cy = a[1]; }
            float esc = Cfg.i("ruleta_esc") / 100f;
            float s = mini ? esc / 0.55f : esc; // la versión mini ya viene pequeña
            float tx = w * Cfg.i("ruleta_x") / 100f, ty = h * Cfg.i("ruleta_y") / 100f;
            g.pose().pushPose();
            g.pose().translate(tx, ty, 0);
            g.pose().scale(s, s, 1f);
            g.pose().translate(-cx, -cy, 0);
            empujado = true;
        } catch (Throwable t) { empujado = false; }
    }

    private static void post(RenderGuiOverlayEvent.Post e) {
        if (!empujado || !e.getOverlay().id().toString().equals(ID_RULETA)) return;
        e.getGuiGraphics().pose().popPose();
        empujado = false;
    }

    // ---------- ruletas de guía ----------
    private static boolean esGuia(String t) {
        return t != null && (t.startsWith("@guia.customgear.") || titulosGuia.contains(t));
    }

    private static String clave(String titulo) { return titulo.replace(',', ' ').replace('=', ' '); }

    private static void tick() {
        int modo = Cfg.i("ruleta_guias");
        if (modo == 0 || !listo()) return;
        if (tic++ % 200 == 0) { // los títulos traducidos pueden cambiar con el idioma
            Set<String> s = new HashSet<>();
            for (String k : CLAVES_GUIA) s.add(I18n.get("guia.customgear." + k));
            titulosGuia = s;
        }
        try {
            @SuppressWarnings("unchecked") Map<Integer, Object> pend = (Map<Integer, Object>) fPend.get(null);
            if (pend == null || pend.isEmpty()) return;
            @SuppressWarnings("unchecked") Deque<Object> cola = (Deque<Object>) fQueue.get(null);
            for (Iterator<Map.Entry<Integer, Object>> it = pend.entrySet().iterator(); it.hasNext(); ) {
                var en = it.next();
                int id = en.getKey();
                String titulo = (String) mTitulo.invoke(en.getValue());
                if (!esGuia(titulo)) continue;
                String vistas = Extras.get("ruleta.vistas", "");
                boolean vista = Arrays.asList(vistas.split(",")).contains(clave(titulo));
                if (modo == 1 && (!vista || aprobadas.contains(id))) { // primera vez: se deja pasar
                    if (!vista) Extras.set("ruleta.vistas", vistas.isEmpty() ? clave(titulo) : vistas + "," + clave(titulo));
                    aprobadas.add(id);
                    continue;
                }
                it.remove(); // sin datos, "mostrar" no hace nada al terminar
                final int fid = id;
                cola.removeIf(x -> esDeAnuncio(x, fid));
                Object cur = fCurrent.get(null);
                if (cur != null && esDeAnuncio(cur, fid)) {
                    mFinish.invoke(null);
                    var snd = idSonido(); // corta solo el sonido de la ruleta
                    if (snd != null) Minecraft.getInstance().getSoundManager().stop(snd, null);
                }
            }
        } catch (Throwable t) { /* mejor no hacer nada que romper el juego */ }
    }

    private static net.minecraft.resources.ResourceLocation idSonido() {
        try {
            Class<?> ms = Class.forName("com.abner.customgear.registry.ModSounds", false, RuletaCompat.class.getClassLoader());
            Object ro = ms.getField("ROULETTE").get(null);
            return (net.minecraft.resources.ResourceLocation) ro.getClass().getMethod("getId").invoke(ro);
        } catch (Throwable t) { return null; }
    }

    private static boolean esDeAnuncio(Object entrada, int id) {
        try { return (boolean) mAnuncio.invoke(entrada) && (int) mChallenge.invoke(entrada) == id; }
        catch (Throwable t) { return false; }
    }
}
