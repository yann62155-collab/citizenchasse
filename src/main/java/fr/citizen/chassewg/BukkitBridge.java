package fr.citizen.chassewg;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.function.Consumer;

/**
 * Serveur hybride (NeoForge + plugins Bukkit : Arclight, Mohist, Youer…) : WorldGuard annule les événements Bukkit.
 * On écoute ces événements en priorité HIGHEST, donc APRÈS WorldGuard, et on lève l'annulation quand l'action
 * concerne un bloc, un objet ou une entité de Citizen Chasse. Tout passe par réflexion : sans Bukkit, rien ne se passe.
 */
final class BukkitBridge {
    private static boolean registered;

    static void tryRegister() {
        if (registered) return;
        ClassLoader cl = findBukkitLoader();
        if (cl == null) {
            CitizenChasseWG.LOGGER.info("Citizen Chasse - WorldGuard : pas de plugins Bukkit détectés, mode NeoForge uniquement.");
            return;
        }
        try {
            Class<?> bukkit = Class.forName("org.bukkit.Bukkit", true, cl);
            Object pm = bukkit.getMethod("getPluginManager").invoke(null);
            Object plugin = pickPlugin(pm);
            if (plugin == null) {
                CitizenChasseWG.LOGGER.warn("Citizen Chasse - WorldGuard : aucun plugin Bukkit actif pour accrocher l'écouteur.");
                return;
            }
            Class<?> listenerI = Class.forName("org.bukkit.event.Listener", true, cl);
            Class<?> executorI = Class.forName("org.bukkit.plugin.EventExecutor", true, cl);
            Class<?> priorityE = Class.forName("org.bukkit.event.EventPriority", true, cl);
            Class<?> pluginI = Class.forName("org.bukkit.plugin.Plugin", true, cl);
            Object highest = enumValue(priorityE, "HIGHEST");
            Object listener = Proxy.newProxyInstance(cl, new Class<?>[]{listenerI}, BukkitBridge::objectMethods);
            Method register = pm.getClass().getMethod("registerEvent", Class.class, listenerI, priorityE, executorI, pluginI, boolean.class);

            int n = 0;
            n += hook(cl, register, pm, listener, highest, executorI, plugin, "org.bukkit.event.block.BlockBreakEvent", BukkitBridge::onBreak);
            n += hook(cl, register, pm, listener, highest, executorI, plugin, "org.bukkit.event.block.BlockPlaceEvent", BukkitBridge::onPlace);
            n += hook(cl, register, pm, listener, highest, executorI, plugin, "org.bukkit.event.player.PlayerInteractEvent", BukkitBridge::onInteract);
            n += hook(cl, register, pm, listener, highest, executorI, plugin, "org.bukkit.event.player.PlayerInteractEntityEvent", BukkitBridge::onInteractEntity);
            n += hook(cl, register, pm, listener, highest, executorI, plugin, "org.bukkit.event.player.PlayerInteractAtEntityEvent", BukkitBridge::onInteractEntity);
            n += hook(cl, register, pm, listener, highest, executorI, plugin, "org.bukkit.event.entity.EntityDamageByEntityEvent", BukkitBridge::onDamage);
            registered = n > 0;
            CitizenChasseWG.LOGGER.info("Citizen Chasse - WorldGuard : {} écouteur(s) Bukkit actifs (après WorldGuard), via le plugin {}.",
                    n, call(plugin, "getName"));
        } catch (Throwable t) {
            CitizenChasseWG.LOGGER.error("Citizen Chasse - WorldGuard : impossible de s'accrocher aux événements Bukkit", t);
        }
    }

    private static int hook(ClassLoader cl, Method register, Object pm, Object listener, Object priority, Class<?> executorI,
                            Object plugin, String eventClass, Consumer<Object> handler) {
        try {
            Class<?> ev = Class.forName(eventClass, true, cl);
            InvocationHandler h = (proxy, m, args) -> {
                if (m.getName().equals("execute") && args != null && args.length == 2) {
                    Object event = args[1];
                    if (ev.isInstance(event)) {
                        try { handler.accept(event); }
                        catch (Throwable t) { CitizenChasseWG.LOGGER.warn("Citizen Chasse - WorldGuard : erreur sur {}", eventClass, t); }
                    }
                    return null;
                }
                return objectMethods(proxy, m, args);
            };
            Object executor = Proxy.newProxyInstance(cl, new Class<?>[]{executorI}, h);
            register.invoke(pm, ev, listener, priority, executor, plugin, false);
            return 1;
        } catch (Throwable t) {
            CitizenChasseWG.LOGGER.warn("Citizen Chasse - WorldGuard : événement {} non accroché ({})", eventClass, t.toString());
            return 0;
        }
    }

    // ---------------------------------------------------------------- gestionnaires

    private static void onBreak(Object e) {
        if (!cancelled(e) || !Config.on(Config.CASSER)) return;
        if (Chasse.block(state(call(e, "getBlock")))) setCancelled(e, false);
    }

    private static void onPlace(Object e) {
        if (!Config.on(Config.POSER)) return;
        if (!cancelled(e) && !Boolean.FALSE.equals(call(e, "canBuild"))) return;
        Object block = call(e, "getBlockPlaced");
        if (block == null) block = call(e, "getBlock");
        ServerPlayer sp = player(call(e, "getPlayer"));
        boolean chasse = Chasse.block(state(block)) || (sp != null && Chasse.holding(sp));
        if (!chasse) return;
        setCancelled(e, false);
        invoke(e, "setBuild", boolean.class, true);
    }

    private static void onInteract(Object e) {
        String action = String.valueOf(call(e, "getAction"));
        boolean rightBlock = "RIGHT_CLICK_BLOCK".equals(action), leftBlock = "LEFT_CLICK_BLOCK".equals(action);
        boolean rightAir = "RIGHT_CLICK_AIR".equals(action);
        if (!rightBlock && !leftBlock && !rightAir) return;
        boolean blocked = cancelled(e) || "DENY".equals(String.valueOf(call(e, "useItemInHand")))
                || "DENY".equals(String.valueOf(call(e, "useInteractedBlock")));
        if (!blocked) return;
        ServerPlayer sp = player(call(e, "getPlayer"));
        if (sp == null) return;

        Object clicked = call(e, "getClickedBlock");
        boolean blockChasse = clicked != null && Chasse.block(state(clicked));
        if (blockChasse && ((rightBlock && Config.on(Config.UTILISER)) || (leftBlock && Config.on(Config.CASSER)))) {
            setCancelled(e, false);
            setResult(e, "setUseInteractedBlock", "DEFAULT");
            setResult(e, "setUseItemInHand", "DEFAULT");
            return;
        }
        if ((rightBlock || rightAir) && Config.on(Config.POSER) && Chasse.holding(sp)) {
            // Objet du mod en main : on autorise l'objet, pas le bloc cliqué (s'il n'est pas du mod).
            setCancelled(e, false);
            if (rightBlock) setResult(e, "setUseInteractedBlock", "DENY");
            setResult(e, "setUseItemInHand", "ALLOW");
        }
    }

    private static void onInteractEntity(Object e) {
        if (!cancelled(e) || !Config.on(Config.CARCASSES)) return;
        if (Chasse.entity(entity(call(e, "getRightClicked")))) setCancelled(e, false);
    }

    private static void onDamage(Object e) {
        if (!cancelled(e) || !Config.on(Config.CARCASSES)) return;
        if (!(entity(call(e, "getDamager")) instanceof ServerPlayer)) return;
        if (Chasse.entity(entity(call(e, "getEntity")))) setCancelled(e, false);
    }

    // ---------------------------------------------------------------- conversion Bukkit -> Minecraft

    /** Bloc Bukkit -> état du bloc côté Minecraft (via le monde du serveur). */
    private static BlockState state(Object block) {
        if (block == null) return null;
        Object world = call(block, "getWorld");
        Object level = call(world, "getHandle");
        Object x = call(block, "getX"), y = call(block, "getY"), z = call(block, "getZ");
        if (level instanceof ServerLevel sl && x instanceof Integer bx && y instanceof Integer by && z instanceof Integer bz)
            return sl.getBlockState(new BlockPos(bx, by, bz));
        return null;
    }

    private static ServerPlayer player(Object bukkitPlayer) {
        return entity(bukkitPlayer) instanceof ServerPlayer sp ? sp : null;
    }

    private static Entity entity(Object bukkitEntity) {
        Object handle = call(bukkitEntity, "getHandle");
        return handle instanceof Entity en ? en : null;
    }

    // ---------------------------------------------------------------- outils

    private static boolean cancelled(Object e) { return Boolean.TRUE.equals(call(e, "isCancelled")); }

    private static void setCancelled(Object e, boolean v) { invoke(e, "setCancelled", boolean.class, v); }

    private static void setResult(Object e, String setter, String value) {
        try {
            for (Method m : e.getClass().getMethods()) {
                if (m.getName().equals(setter) && m.getParameterCount() == 1 && m.getParameterTypes()[0].isEnum()) {
                    m.invoke(e, enumValue(m.getParameterTypes()[0], value));
                    return;
                }
            }
        } catch (Throwable ignored) { }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object enumValue(Class<?> type, String name) { return Enum.valueOf((Class) type, name); }

    private static Object call(Object o, String method) {
        if (o == null) return null;
        try { return o.getClass().getMethod(method).invoke(o); } catch (Throwable t) { return null; }
    }

    private static Object invoke(Object o, String method, Class<?> argType, Object arg) {
        if (o == null) return null;
        try {
            for (Method m : o.getClass().getMethods()) {
                if (m.getName().equals(method) && m.getParameterCount() == 1 && m.getParameterTypes()[0].isAssignableFrom(argType))
                    return m.invoke(o, arg);
            }
        } catch (Throwable ignored) { }
        return null;
    }

    private static Object pickPlugin(Object pm) {
        Object wg = invoke(pm, "getPlugin", String.class, "WorldGuard");
        if (wg != null && Boolean.TRUE.equals(call(wg, "isEnabled"))) return wg;
        Object arr = call(pm, "getPlugins");
        if (arr instanceof Object[] plugins) for (Object p : plugins) if (Boolean.TRUE.equals(call(p, "isEnabled"))) return p;
        return null;
    }

    private static ClassLoader findBukkitLoader() {
        ClassLoader[] candidates = {BukkitBridge.class.getClassLoader(), Thread.currentThread().getContextClassLoader(),
                MinecraftServer.class.getClassLoader(), ClassLoader.getSystemClassLoader()};
        for (ClassLoader cl : candidates) {
            if (cl == null) continue;
            try { Class.forName("org.bukkit.Bukkit", false, cl); return cl; } catch (Throwable ignored) { }
        }
        return null;
    }

    private static Object objectMethods(Object proxy, Method m, Object[] args) {
        return switch (m.getName()) {
            case "equals" -> proxy == args[0];
            case "hashCode" -> System.identityHashCode(proxy);
            case "toString" -> "CitizenChasseWGListener";
            default -> null;
        };
    }

    private BukkitBridge() { }
}
