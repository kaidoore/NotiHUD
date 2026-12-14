package cl.notihud;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod("notihud")
public class NotiHud {
    public NotiHud() {
        if (FMLEnvironment.dist.isClient()) Cliente.iniciar();
    }
}
