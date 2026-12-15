package dev.toxi.aurionGo.feature.integration;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;

/**
 * Читает состояние ваниша из AurionAdmin, если тот установлен.
 *
 * <p>Классы аддона грузятся через его собственный classloader, поэтому
 * жёсткая зависимость между плагинами не нужна.</p>
 */
public final class AurionAdminVanishBridge {
    private static final String API_CLASS = "dev.toxi.aurionAdmin.api.AurionAdminApi";

    private static volatile Method isVanishedMethod;

    private AurionAdminVanishBridge() {
    }

    public static boolean isVanished(Player player) {
        if (player == null) {
            return false;
        }

        Method method = isVanishedMethod();

        if (method == null) {
            return false;
        }

        try {
            Object result = method.invoke(null, player);
            return result instanceof Boolean vanished && vanished;
        } catch (ReflectiveOperationException exception) {
            return false;
        }
    }

    private static Method isVanishedMethod() {
        Method cached = isVanishedMethod;

        if (cached != null) {
            return cached;
        }

        Plugin plugin = Bukkit.getPluginManager().getPlugin("AurionAdmin");

        if (plugin == null) {
            return null;
        }

        try {
            Class<?> apiClass = plugin
                .getClass()
                .getClassLoader()
                .loadClass(API_CLASS);
            Method method = apiClass.getMethod("isVanished", Player.class);
            isVanishedMethod = method;
            return method;
        } catch (ReflectiveOperationException | LinkageError exception) {
            return null;
        }
    }
}
