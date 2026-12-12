package ru.shopmod;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class Trade {
    static void buy(ServerPlayer player, Item item, int count) {
        Prices.Price price = Prices.get(item);
        if (price == null || price.buy <= 0) return;
        long total = price.buy * count;
        if (!Economy.take(player.getUUID(), total)) {
            msg(player, "§cНедостаточно денег, нужно " + total + "$");
            return;
        }
        ItemStack stack = new ItemStack(item, count);
        player.getInventory().add(stack);
        if (!stack.isEmpty()) player.drop(stack, false);
        msg(player, "§aКуплено x" + count + " за " + total + "$. Баланс: " + Economy.get(player.getUUID()) + "$");
    }

    static void sellHand(ServerPlayer player) {
        long total = sellStack(player.getMainHandItem());
        finish(player, total);
    }

    /** filter == null: продать всё из инвентаря (без брони и левой руки). */
    static void sellAll(ServerPlayer player, Item filter) {
        long total = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (filter == null || stack.is(filter)) total += sellStack(stack);
        }
        finish(player, total);
    }

    private static long sellStack(ItemStack stack) {
        // зачарованные, переименованные, повреждённые и т.п. не продаются
        if (stack.isEmpty() || !stack.getComponentsPatch().isEmpty()) return 0;
        Prices.Price price = Prices.get(stack.getItem());
        if (price == null || price.sell <= 0) return 0;
        long total = price.sell * stack.getCount();
        stack.setCount(0);
        return total;
    }

    private static void finish(ServerPlayer player, long total) {
        if (total == 0) {
            msg(player, "§cНечего продавать");
            return;
        }
        Economy.add(player.getUUID(), total);
        player.containerMenu.broadcastChanges();
        msg(player, "§aПродано на " + total + "$. Баланс: " + Economy.get(player.getUUID()) + "$");
    }

    private static void msg(ServerPlayer player, String text) {
        player.sendSystemMessage(Component.literal(text));
    }
}
