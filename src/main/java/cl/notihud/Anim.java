package cl.notihud;

import net.minecraft.Util;

import java.util.HashMap;
import java.util.Map;

/** Valores animados por nombre (hover, pulsaciones...). Se actualiza una vez por cuadro con tick(). */
final class Anim {
    private final Map<String, Float> v = new HashMap<>();
    private long ult = Util.getMillis();
    float dt = 0.016f;

    void tick() {
        long n = Util.getMillis();
        dt = Math.min(0.1f, (n - ult) / 1000f);
        ult = n;
    }

    float to(String k, float objetivo, float vel) {
        float a = v.getOrDefault(k, objetivo);
        a = Cfg.b("anim") ? a + (objetivo - a) * Math.min(1f, vel * dt) : objetivo;
        v.put(k, a);
        return a;
    }

    float hover(String k, boolean on) { return to(k, on ? 1f : 0f, 14f); }

    void set(String k, float x) { v.put(k, x); }
}
