package fr.citizen.chassewg;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * Citizen Chasse - WorldGuard : fait passer tout ce qui vient du mod citizenchasse (carcasses, table de boucher,
 * supports de canne, filets, pièges, appâts, couteaux) au-dessus de WorldGuard. Le reste de la protection ne change pas.
 * Mod serveur : rien à installer chez les joueurs.
 */
@Mod(CitizenChasseWG.MODID)
public final class CitizenChasseWG {
    public static final String MODID = "citizenchassewg";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CitizenChasseWG(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        LOGGER.info("Citizen Chasse - WorldGuard chargé");
    }
}
