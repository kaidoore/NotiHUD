package cl.notihud;

import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Historial de lo que anuncia la ruleta de Dedsafio y el servidor, para releerlo cuando quieras. */
final class Novedades {
    record Nov(String origen, String titulo, String texto, long t) {}

    static final List<Nov> L = new ArrayList<>();
    private static boolean cargado;

    private static Path archivo() { return FMLPaths.CONFIGDIR.get().resolve("notihud_novedades.txt"); }
    private static String esc(String s) { return s.replace("\\", "\\\\").replace("\t", " ").replace("\n", "\\n"); }
    private static String unesc(String s) { return s.replace("\\n", "\n").replace("\\\\", "\\"); }

    static void cargar() {
        if (cargado) return;
        cargado = true;
        try {
            for (String l : Files.readAllLines(archivo())) {
                String[] p = l.split("\t", 4);
                if (p.length == 4) L.add(new Nov(p[0], unesc(p[1]), unesc(p[2]), Long.parseLong(p[3])));
            }
        } catch (Exception ignored) { }
    }

    static void agregar(String origen, String titulo, String texto) {
        cargar();
        if (titulo == null || titulo.isBlank()) return;
        for (int i = 0; i < Math.min(80, L.size()); i++)
            if (L.get(i).titulo().equals(titulo) && L.get(i).texto().equals(texto)) return;
        L.add(0, new Nov(origen, titulo, texto == null ? "" : texto, System.currentTimeMillis()));
        while (L.size() > 250) L.remove(L.size() - 1);
        guardar();
    }

    private static void guardar() {
        try {
            List<String> o = new ArrayList<>();
            for (Nov n : L) o.add(n.origen() + "\t" + esc(n.titulo()) + "\t" + esc(n.texto()) + "\t" + n.t());
            Files.write(archivo(), o);
        } catch (Exception ignored) { }
    }
}
