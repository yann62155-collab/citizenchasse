package fr.citizen.chassewg;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Côté NeoForge : ces gestionnaires passent EN DERNIER (priorité LOWEST) et reçoivent aussi les actions déjà
 * annulées (WorldGuard via un serveur hybride, claims, autre mod de protection). Si l'action concerne un bloc,
 * un objet ou une entité de Citizen Chasse, l'annulation est levée. Rien d'autre n'est touché.
 */
@EventBusSubscriber(modid = CitizenChasseWG.MODID)
public final class NeoEvents {

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent e) {
        BukkitBridge.tryRegister();
    }

    // ---- Casser un bloc du mod ----
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (!e.isCanceled() || e.getLevel().isClientSide() || !Config.on(Config.CASSER)) return;
        if (e.getPlayer() instanceof ServerPlayer && Chasse.block(e.getState())) e.setCanceled(false);
    }

    // ---- Poser un bloc du mod ----
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onPlace(BlockEvent.EntityPlaceEvent e) {
        if (!e.isCanceled() || e.getLevel().isClientSide() || !Config.on(Config.POSER)) return;
        if (e.getEntity() instanceof ServerPlayer && Chasse.block(e.getPlacedBlock())) e.setCanceled(false);
    }

    // ---- Clic droit sur un bloc ----
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onRightClick(PlayerInteractEvent.RightClickBlock e) {
        if (e.getLevel().isClientSide() || !(e.getEntity() instanceof ServerPlayer sp)) return;
        boolean blocked = e.isCanceled() || e.getUseBlock() == TriState.FALSE || e.getUseItem() == TriState.FALSE;
        if (!blocked) return;
        BlockState clicked = e.getLevel().getBlockState(e.getPos());
        if (Chasse.block(clicked) && Config.on(Config.UTILISER)) {
            // Table de boucher, support de canne, piège... : on l'utilise normalement.
            e.setCanceled(false);
            e.setUseBlock(TriState.DEFAULT);
            e.setUseItem(TriState.DEFAULT);
        } else if (Chasse.item(sp.getItemInHand(e.getHand())) && Config.on(Config.POSER)) {
            // Objet du mod en main (poser une table, un appât, un filet...) : on autorise l'objet, pas le bloc cliqué.
            e.setCanceled(false);
            e.setUseBlock(TriState.FALSE);
            e.setUseItem(TriState.TRUE);
        }
    }

    // ---- Clic gauche sur un bloc du mod (commencer à le casser) ----
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock e) {
        if (e.getLevel().isClientSide() || !(e.getEntity() instanceof ServerPlayer)) return;
        if (!e.isCanceled() && e.getUseBlock() != TriState.FALSE && e.getUseItem() != TriState.FALSE) return;
        if (Config.on(Config.CASSER) && Chasse.block(e.getLevel().getBlockState(e.getPos()))) {
            e.setCanceled(false);
            e.setUseBlock(TriState.DEFAULT);
            e.setUseItem(TriState.DEFAULT);
        }
    }

    // ---- Clic droit dans le vide avec un objet du mod (filet, couteau...) ----
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem e) {
        if (!e.isCanceled() || e.getLevel().isClientSide() || !Config.on(Config.POSER)) return;
        if (e.getEntity() instanceof ServerPlayer sp && Chasse.item(sp.getItemInHand(e.getHand()))) e.setCanceled(false);
    }

    // ---- Carcasses (entités du mod) ----
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onInteractEntity(PlayerInteractEvent.EntityInteract e) {
        if (!e.isCanceled() || e.getLevel().isClientSide() || !Config.on(Config.CARCASSES)) return;
        if (e.getEntity() instanceof ServerPlayer && Chasse.entity(e.getTarget())) e.setCanceled(false);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onInteractEntityAt(PlayerInteractEvent.EntityInteractSpecific e) {
        if (!e.isCanceled() || e.getLevel().isClientSide() || !Config.on(Config.CARCASSES)) return;
        if (e.getEntity() instanceof ServerPlayer && Chasse.entity(e.getTarget())) e.setCanceled(false);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onAttack(AttackEntityEvent e) {
        if (!e.isCanceled() || e.getEntity().level().isClientSide() || !Config.on(Config.CARCASSES)) return;
        if (e.getEntity() instanceof ServerPlayer && Chasse.entity(e.getTarget())) e.setCanceled(false);
    }

    private NeoEvents() { }
}
