package dev.toxi.aurionGo.feature.spectral;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.BrewingRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.plugin.Plugin;

/**
 * Registers the custom brewing recipes.
 *
 * <p>Paper 26.3 removed {@code PotionMix} / {@code PotionBrewer} in favour of the
 * data-driven {@link BrewingRecipe}, which is a regular {@link org.bukkit.inventory.Recipe}
 * registered through {@link Bukkit#addRecipe(org.bukkit.inventory.Recipe)}.</p>
 */
public final class SpectralBrewingService {

    private static final String MIX_MURKY = "murky_potion";
    private static final String MIX_SPECTRAL = "spectral_potion";
    private static final String MIX_SPECTRAL_LINGERING = "spectral_potion_lingering";

    private final Plugin plugin;
    private final SpectralItems items;
    private final SpectralSettings settings;
    private final List<NamespacedKey> registeredKeys = new ArrayList<>();

    public SpectralBrewingService(
        Plugin plugin,
        SpectralItems items,
        SpectralSettings settings
    ) {
        this.plugin = plugin;
        this.items = items;
        this.settings = settings;
    }

    public void register() {
        unregister();

        if (!this.settings.brewingEnabled()) {
            return;
        }

        addMix(
            MIX_MURKY,
            this.items.createMurky(),
            RecipeChoice.predicateChoice(
                this.items::isPlainWaterBottle,
                ItemStack.of(Material.POTION)
            ),
            new RecipeChoice.MaterialChoice(this.settings.murkyIngredient())
        );
        addMix(
            MIX_SPECTRAL,
            this.items.createSpectralSplash(),
            RecipeChoice.predicateChoice(
                this.items::isMurky,
                this.items.createMurky()
            ),
            new RecipeChoice.MaterialChoice(this.settings.spectralIngredient())
        );

        if (!this.settings.lingeringEnabled()) {
            return;
        }

        addMix(
            MIX_SPECTRAL_LINGERING,
            this.items.createSpectralLingering(),
            RecipeChoice.predicateChoice(
                this.items::isSpectralSplash,
                this.items.createSpectralSplash()
            ),
            new RecipeChoice.MaterialChoice(this.settings.lingeringIngredient())
        );
    }

    public void unregister() {
        List<NamespacedKey> keys = this.registeredKeys.isEmpty()
            ? knownKeys()
            : new ArrayList<>(this.registeredKeys);

        for (NamespacedKey key : keys) {
            removeMix(key);
        }

        this.registeredKeys.clear();
    }

    private List<NamespacedKey> knownKeys() {
        return List.of(
            new NamespacedKey(this.plugin, MIX_MURKY),
            new NamespacedKey(this.plugin, MIX_SPECTRAL),
            new NamespacedKey(this.plugin, MIX_SPECTRAL_LINGERING)
        );
    }

    private void addMix(
        String id,
        ItemStack result,
        RecipeChoice input,
        RecipeChoice ingredient
    ) {
        NamespacedKey key = new NamespacedKey(this.plugin, id);

        try {
            if (Bukkit.addRecipe(new BrewingRecipe(key, result, input, ingredient))) {
                this.registeredKeys.add(key);
            } else {
                this.plugin
                    .getLogger()
                    .warning(
                        "Не удалось зарегистрировать рецепт зельеварки " + key
                    );
            }
        } catch (Exception exception) {
            this.plugin
                .getLogger()
                .warning(
                    "Не удалось зарегистрировать рецепт зельеварки " +
                    key +
                    ": " +
                    exception.getMessage()
                );
        }
    }

    private void removeMix(NamespacedKey key) {
        try {
            Bukkit.removeRecipe(key);
        } catch (Exception exception) {
            this.plugin
                .getLogger()
                .warning(
                    "Не удалось снять рецепт зельеварки " +
                    key +
                    ": " +
                    exception.getMessage()
                );
        }
    }
}
