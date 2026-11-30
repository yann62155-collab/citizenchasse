package fr.citizen.chassewg;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Reconnaît ce qui appartient à Citizen Chasse (ou aux mods listés dans la config). */
final class Chasse {

    static boolean block(BlockState state) {
        if (state == null || state.isAir()) return false;
        return ns(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
    }

    static boolean item(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return ns(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    static boolean entity(Entity e) {
        if (e == null) return false;
        return ns(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()));
    }

    /** Le joueur tient un objet du mod dans une de ses mains. */
    static boolean holding(Player p) {
        return p != null && (item(p.getMainHandItem()) || item(p.getOffhandItem()));
    }

    private static boolean ns(ResourceLocation id) {
        if (id == null) return false;
        String n = id.getNamespace();
        for (String m : Config.mods()) if (m != null && m.trim().equalsIgnoreCase(n)) return true;
        return false;
    }

    private Chasse() { }
}
