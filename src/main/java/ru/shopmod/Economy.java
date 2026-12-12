package ru.shopmod;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Economy {
    private static final long START = 100;
    private static final Gson GSON = new Gson();
    private static Map<String, Long> balances = new HashMap<>();
    private static Path file;

    static void load(MinecraftServer server) {
        file = server.getWorldPath(LevelResource.ROOT).resolve("shop_balances.json");
        balances = new HashMap<>();
        if (!Files.exists(file)) return;
        try {
            Map<String, Long> data = GSON.fromJson(Files.readString(file),
                    new TypeToken<HashMap<String, Long>>() {}.getType());
            if (data != null) balances = data;
        } catch (IOException e) {
            throw new RuntimeException("Не удалось прочитать балансы", e);
        }
    }

    static long get(UUID id) {
        return balances.getOrDefault(id.toString(), START);
    }

    static void add(UUID id, long amount) {
        balances.put(id.toString(), get(id) + amount);
        save();
    }

    static boolean take(UUID id, long amount) {
        if (get(id) < amount) return false;
        add(id, -amount);
        return true;
    }

    private static void save() {
        try {
            Path tmp = file.resolveSibling("shop_balances.tmp");
            Files.writeString(tmp, GSON.toJson(balances));
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
