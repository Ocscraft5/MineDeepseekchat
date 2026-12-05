package chat.deepseek.neoforge;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/** Builds held item / recipe context from the local recipe manager (1.20.1 API). */
public final class Recipes {

    private static final int MAX_RECIPES = 3;
    private static final RecipeType<?>[] TYPES = {
            RecipeType.CRAFTING, RecipeType.SMELTING, RecipeType.BLASTING,
            RecipeType.SMOKING, RecipeType.STONECUTTING
    };

    private Recipes() {
    }

    /** Prompt block describing the main-hand item and its recipes, or null. */
    public static String context(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("[\u624b\u6301] \u4e3b\u624b: ").append(name(stack)).append(" x").append(stack.getCount())
                .append(" (").append(id(stack)).append(")");
        List<Recipe<?>> recipes = find(player, stack);
        if (recipes.isEmpty()) {
            sb.append("\n[\u914d\u65b9] \u672c\u5730\u914d\u65b9\u91cc\u6ca1\u6709\u627e\u5230\u8fd9\u4e2a\u7269\u54c1\u7684\u6765\u6e90\u3002");
            return sb.toString();
        }
        int shown = 0;
        for (Recipe<?> recipe : recipes) {
            if (shown++ >= MAX_RECIPES) {
                break;
            }
            sb.append("\n[\u914d\u65b9] ").append(describe(player, recipe));
        }
        return sb.toString();
    }

    /** Chat lines for /d recipe: one recipe plus the material list for the requested amount. */
    public static List<String> lines(ServerPlayer player, int items) {
        List<String> out = new ArrayList<>();
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            out.add("[\u914d\u65b9] \u4e3b\u624b\u6ca1\u6709\u7269\u54c1\uff0c\u5148\u62ff\u5728\u624b\u4e0a\u518d\u95ee\u3002");
            return out;
        }
        List<Recipe<?>> recipes = find(player, stack);
        if (recipes.isEmpty()) {
            out.add("[\u914d\u65b9] \u672c\u5730\u914d\u65b9\u91cc\u6ca1\u6709\u627e\u5230 " + name(stack) + " \u7684\u6765\u6e90\u3002");
            return out;
        }
        Recipe<?> recipe = recipes.get(0);
        out.add("[\u914d\u65b9] " + describe(player, recipe));
        int target = Math.max(0, Math.min(9999, items));
        if (target == 0 || player.getServer() == null) {
            return out;
        }
        ItemStack result = recipe.getResultItem(player.getServer().registryAccess());
        int per = Math.max(1, result.getCount());
        int batches = (target + per - 1) / per;
        out.add("[\u6750\u6599] \u505a " + target + " \u4e2a " + name(stack) + " \u9700\u8981 " + batches + " \u6b21\u5408\u6210:");
        for (var entry : aggregate(recipe, batches).entrySet()) {
            out.add("- " + entry.getValue() + "x " + entry.getKey());
        }
        return out;
    }

    private static List<Recipe<?>> find(ServerPlayer player, ItemStack target) {
        List<Recipe<?>> out = new ArrayList<>();
        if (player.getServer() == null) {
            return out;
        }
        var access = player.getServer().registryAccess();
        for (var holder : player.getServer().getRecipeManager().getRecipes()) {
            Recipe<?> recipe = holder.value();
            if (!wanted(recipe.getType())) {
                continue;
            }
            ItemStack result = recipe.getResultItem(access);
            if (!result.isEmpty() && ItemStack.isSameItem(result, target)) {
                out.add(recipe);
            }
        }
        return out;
    }

    private static boolean wanted(RecipeType<?> type) {
        for (RecipeType<?> candidate : TYPES) {
            if (candidate == type) {
                return true;
            }
        }
        return false;
    }

    private static String describe(ServerPlayer player, Recipe<?> recipe) {
        var access = player.getServer().registryAccess();
        ItemStack result = recipe.getResultItem(access);
        StringBuilder sb = new StringBuilder();
        sb.append(typeName(recipe)).append(": ");
        boolean first = true;
        for (Ingredient ingredient : recipe.getIngredients()) {
            ItemStack[] options = ingredient.getItems();
            if (options.length == 0) {
                continue;
            }
            if (!first) {
                sb.append(" + ");
            }
            first = false;
            sb.append("1x ").append(name(options[0]));
            if (options.length > 1) {
                sb.append("(\u6216\u540c\u7c7b)");
            }
        }
        sb.append(" -> ").append(result.getCount()).append("x ").append(name(result));
        return sb.toString();
    }

    private static LinkedHashMap<String, Integer> aggregate(Recipe<?> recipe, int batches) {
        LinkedHashMap<String, Integer> counts = new LinkedHashMap<>();
        for (Ingredient ingredient : recipe.getIngredients()) {
            ItemStack[] options = ingredient.getItems();
            if (options.length == 0) {
                continue;
            }
            counts.merge(name(options[0]), batches, Integer::sum);
        }
        return counts;
    }

    private static String typeName(Recipe<?> recipe) {
        var key = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType());
        return key == null ? "recipe" : key.getPath();
    }

    private static String name(ItemStack stack) {
        return stack.getHoverName().getString();
    }

    private static String id(ItemStack stack) {
        var key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key == null ? "?" : key.toString();
    }
}