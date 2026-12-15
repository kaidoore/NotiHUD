package cl.notihud;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class Logros {
    static void recibir(String key, Object[] args, String texto) {
        Component nombre = args.length > 1 && args[1] instanceof Component c ? c : Component.literal(texto);
        String id = clave(nombre);
        ItemStack icono = icono(nombre.getString(), id);
        boolean especial = key.endsWith("challenge") || id.contains("kill_dragon") || id.contains("enter_the_end")
                || id.contains("summon_wither") || id.contains("enter_the_nether") || id.contains("mine_diamond");
        if (especial) {
            Hud.epico(key.endsWith("challenge") ? "¡DESAFÍO SUPERADO!" : "¡LOGRO IMPORTANTE!", texto, icono);
            Cliente.sonar(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.8f);
        } else {
            boolean meta = key.endsWith("goal");
            Hud.aviso(meta ? "META CUMPLIDA" : "LOGRO", texto, icono);
            Cliente.sonar(meta ? SoundEvents.PLAYER_LEVELUP : SoundEvents.EXPERIENCE_ORB_PICKUP, 1f, 0.6f);
        }
    }

    private static String clave(Component c) {
        if (c.getContents() instanceof TranslatableContents t) {
            if (t.getKey().startsWith("advancements.")) return t.getKey();
            for (Object a : t.getArgs()) if (a instanceof Component x) {
                String k = clave(x);
                if (!k.isEmpty()) return k;
            }
        }
        for (Component h : c.getSiblings()) {
            String k = clave(h);
            if (!k.isEmpty()) return k;
        }
        return "";
    }

    // primero el icono real del logro; si el cliente no lo conoce, uno segun su id
    private static ItemStack icono(String nombre, String id) {
        var red = Minecraft.getInstance().getConnection();
        if (red != null)
            for (Advancement a : red.getAdvancements().getAdvancements().getAllAdvancements())
                if (a.getDisplay() != null && a.getChatComponent().getString().equals(nombre))
                    return a.getDisplay().getIcon();
        Item i = id.contains("diamond") ? Items.DIAMOND
                : id.contains("iron") ? Items.IRON_INGOT
                : id.contains("kill") ? Items.IRON_SWORD
                : id.contains("nether") ? Items.NETHERRACK
                : id.contains(".end.") ? Items.END_STONE
                : id.contains("husbandry") ? Items.WHEAT
                : id.contains("adventure") ? Items.FILLED_MAP
                : id.contains("story") ? Items.GRASS_BLOCK
                : Items.NETHER_STAR;
        return new ItemStack(i);
    }
}
