package ru.shopmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class Prices {
    public static final class Price {
        long buy;   // 0 = нельзя купить
        long sell;  // 0 = нельзя продать
        Price(long buy, long sell) { this.buy = buy; this.sell = sell; }
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Set<String> HIDDEN = Set.of(
            "bedrock", "barrier", "command_block", "chain_command_block", "repeating_command_block",
            "command_block_minecart", "structure_block", "structure_void", "jigsaw", "light",
            "debug_stick", "knowledge_book", "end_portal_frame", "spawner", "trial_spawner", "vault",
            "reinforced_deepslate", "budding_amethyst", "petrified_oak_slab", "test_block",
            "test_instance_block", "potion", "splash_potion", "lingering_potion", "tipped_arrow",
            "enchanted_book", "written_book", "filled_map");

    private static Map<String, Price> prices = new TreeMap<>();

    static Price get(Item item) {
        return prices.get(BuiltInRegistries.ITEM.getKey(item).toString());
    }

    static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("shopmod_prices.json");
        try {
            if (Files.exists(file)) {
                prices = GSON.fromJson(Files.readString(file),
                        new TypeToken<TreeMap<String, Price>>() {}.getType());
            } else {
                prices = defaults();
                Files.writeString(file, GSON.toJson(prices));
            }
        } catch (IOException e) {
            throw new RuntimeException("Не удалось загрузить цены", e);
        }
    }

    private static Map<String, Price> defaults() {
        // Продаются только предметы из этой таблицы (за 25% цены),
        // чтобы нельзя было фармить деньги через крафт.
        Map<String, Long> base = new HashMap<>();
        put(base, 4, "cobblestone", "dirt", "sand", "gravel", "netherrack", "cobbled_deepslate");
        put(base, 8, "stone", "wheat", "carrot", "potato", "sugar_cane", "redstone", "glowstone_dust");
        put(base, 12, "oak_log", "spruce_log", "birch_log", "jungle_log", "acacia_log",
                "dark_oak_log", "mangrove_log", "cherry_log", "pale_oak_log");
        put(base, 16, "coal", "copper_ingot", "rotten_flesh", "bone", "string", "lapis_lazuli",
                "quartz", "amethyst_shard");
        put(base, 8, "raw_copper");
        put(base, 32, "raw_iron", "gunpowder", "spider_eye", "slime_ball", "obsidian");
        put(base, 40, "iron_ingot");
        put(base, 80, "raw_gold", "ender_pearl");
        put(base, 120, "gold_ingot", "blaze_rod");
        put(base, 200, "diamond", "emerald");
        put(base, 2000, "netherite_ingot");

        Map<String, Long> buyOnly = new HashMap<>();
        put(buyOnly, 1000, "coal_ore", "iron_ore", "copper_ore", "gold_ore", "redstone_ore",
                "lapis_ore", "diamond_ore", "emerald_ore", "nether_gold_ore", "nether_quartz_ore",
                "deepslate_coal_ore", "deepslate_iron_ore", "deepslate_copper_ore",
                "deepslate_gold_ore", "deepslate_redstone_ore", "deepslate_lapis_ore",
                "deepslate_diamond_ore", "deepslate_emerald_ore");
        put(buyOnly, 400, "netherite_scrap");
        put(buyOnly, 2000, "ancient_debris");
        put(buyOnly, 1500, "shulker_shell");
        put(buyOnly, 5000, "totem_of_undying");
        put(buyOnly, 10000, "nether_star", "enchanted_golden_apple");
        put(buyOnly, 12000, "beacon");
        put(buyOnly, 20000, "elytra");
        put(buyOnly, 50000, "dragon_egg");

        // блоки из ресурсов = цена ресурса * количество
        String[][] packed = {
                {"coal_block", "coal", "9"}, {"iron_block", "iron_ingot", "9"},
                {"gold_block", "gold_ingot", "9"}, {"copper_block", "copper_ingot", "9"},
                {"diamond_block", "diamond", "9"}, {"emerald_block", "emerald", "9"},
                {"netherite_block", "netherite_ingot", "9"}, {"redstone_block", "redstone", "9"},
                {"lapis_block", "lapis_lazuli", "9"}, {"slime_block", "slime_ball", "9"},
                {"raw_iron_block", "raw_iron", "9"}, {"raw_gold_block", "raw_gold", "9"},
                {"raw_copper_block", "raw_copper", "9"}, {"quartz_block", "quartz", "4"},
                {"glowstone", "glowstone_dust", "4"}, {"amethyst_block", "amethyst_shard", "4"}};
        for (String[] p : packed) {
            buyOnly.put(p[0], base.get(p[1]) * Long.parseLong(p[2]));
        }

        Map<String, Price> result = new TreeMap<>();
        for (Item item : BuiltInRegistries.ITEM) {
            var id = BuiltInRegistries.ITEM.getKey(item);
            String name = id.getPath();
            if (item == Items.AIR || HIDDEN.contains(name) || name.endsWith("_spawn_egg")) continue;
            long buy = base.getOrDefault(name, buyOnly.getOrDefault(name, 100L));
            long sell = base.containsKey(name) ? Math.max(1, buy / 4) : 0;
            result.put(id.toString(), new Price(buy, sell));
        }
        return result;
    }

    private static void put(Map<String, Long> map, long price, String... names) {
        for (String n : names) map.put(n, price);
    }
}
