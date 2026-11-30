package fr.citizen.chassewg;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/** Fichier : config/citizenchassewg-common.toml */
public final class Config {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.ConfigValue<List<? extends String>> MODS = B
            .comment("Mods dont les blocs, objets et entités passent au-dessus de WorldGuard (identifiants de mod).")
            .defineList("mods", List.of("citizenchasse"), o -> o instanceof String);

    public static final ModConfigSpec.BooleanValue UTILISER = B
            .comment("Utiliser les blocs du mod (table de boucher, table à filets, supports de canne, pièges...).")
            .define("utiliser", true);

    public static final ModConfigSpec.BooleanValue POSER = B
            .comment("Poser les blocs du mod et utiliser ses objets (appâts, couteaux, filets...).")
            .define("poser", true);

    public static final ModConfigSpec.BooleanValue CASSER = B
            .comment("Casser / ramasser les blocs du mod (récupérer sa table, son support, son piège...).")
            .define("casser", true);

    public static final ModConfigSpec.BooleanValue CARCASSES = B
            .comment("Interagir avec les entités du mod (carcasses : ramasser, découper, frapper).")
            .define("carcasses", true);

    public static final ModConfigSpec SPEC = B.build();

    static boolean on(ModConfigSpec.BooleanValue v) {
        try { return v.get(); } catch (Throwable t) { return true; }
    }

    static List<? extends String> mods() {
        try { return MODS.get(); } catch (Throwable t) { return List.of("citizenchasse"); }
    }

    private Config() { }
}
