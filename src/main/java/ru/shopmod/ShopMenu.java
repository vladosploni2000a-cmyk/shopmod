package ru.shopmod;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class ShopMenu extends ChestMenu {
    private static final int PAGE = 45;
    private static final Set<String> RESOURCES = Set.of(
            "coal", "charcoal", "raw_iron", "raw_gold", "raw_copper", "iron_ingot", "gold_ingot",
            "copper_ingot", "netherite_ingot", "netherite_scrap", "diamond", "emerald", "redstone",
            "lapis_lazuli", "quartz", "amethyst_shard", "glowstone_dust", "iron_nugget",
            "gold_nugget", "flint", "stick", "string", "bone", "gunpowder", "slime_ball",
            "ender_pearl", "blaze_rod", "leather", "feather", "clay_ball", "brick");

    private enum Category {
        BLOCKS("Блоки", Items.GRASS_BLOCK),
        RESOURCES_("Ресурсы", Items.DIAMOND),
        GEAR("Инструменты и броня", Items.IRON_PICKAXE),
        FOOD("Еда", Items.BREAD),
        OTHER("Разное", Items.ENDER_CHEST);

        final String title;
        final Item icon;
        Category(String title, Item icon) { this.title = title; this.icon = icon; }
    }

    private final SimpleContainer view;
    private Category category;   // null = главное меню
    private int page;

    private ShopMenu(int id, Inventory inventory, SimpleContainer view) {
        super(MenuType.GENERIC_9x6, id, inventory, view, 6);
        this.view = view;
        render();
    }

    static void open(ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider(
                (id, inv, p) -> new ShopMenu(id, inv, new SimpleContainer(54)),
                Component.literal("Магазин")));
    }

    private static Category categoryOf(ItemStack stack) {
        Item item = stack.getItem();
        if (stack.has(DataComponents.FOOD)) return Category.FOOD;
        if (RESOURCES.contains(BuiltInRegistries.ITEM.getKey(item).getPath())) return Category.RESOURCES_;
        if (stack.isDamageableItem()) return Category.GEAR;
        if (item instanceof BlockItem) return Category.BLOCKS;
        return Category.OTHER;
    }

    private List<Item> items() {
        List<Item> list = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            Prices.Price p = Prices.get(item);
            if (p != null && p.buy > 0 && categoryOf(new ItemStack(item)) == category) list.add(item);
        }
        return list;
    }

    private void render() {
        view.clearContent();
        if (category == null) {
            for (Category c : Category.values()) {
                view.setItem(20 + c.ordinal(), button(c.icon, c.title));
            }
            view.setItem(40, button(Items.GOLD_INGOT, "Продать всё из инвентаря"));
            return;
        }
        List<Item> list = items();
        for (int i = 0; i < PAGE && page * PAGE + i < list.size(); i++) {
            Item item = list.get(page * PAGE + i);
            Prices.Price p = Prices.get(item);
            ItemStack stack = new ItemStack(item);
            List<Component> lore = new ArrayList<>();
            lore.add(Component.literal("§aКупить: " + p.buy + "$"));
            lore.add(Component.literal(p.sell > 0 ? "§6Продать: " + p.sell + "$" : "§7Не продаётся"));
            lore.add(Component.literal("§7ЛКМ: 1 шт, ПКМ: стак"));
            lore.add(Component.literal("§7Shift+клик: продать все такие"));
            stack.set(DataComponents.LORE, new ItemLore(lore));
            view.setItem(i, stack);
        }
        if (page > 0) view.setItem(45, button(Items.ARROW, "Назад"));
        view.setItem(49, button(Items.BARRIER, "В главное меню"));
        if ((page + 1) * PAGE < list.size()) view.setItem(53, button(Items.ARROW, "Вперёд"));
    }

    private static ItemStack button(Item icon, String name) {
        ItemStack stack = new ItemStack(icon);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("§e" + name));
        return stack;
    }

    @Override
    public void clicked(int slot, int mouse, ClickType type, Player player) {
        // super не вызываем: из магазина нельзя ничего вытащить
        if (player instanceof ServerPlayer sp && slot >= 0 && slot < 54
                && (type == ClickType.PICKUP || type == ClickType.QUICK_MOVE)) {
            handle(sp, slot, mouse, type);
        }
        sendAllDataToRemote();
    }

    private void handle(ServerPlayer player, int slot, int mouse, ClickType type) {
        if (category == null) {
            if (slot == 40) Trade.sellAll(player, null);
            int index = slot - 20;
            if (index >= 0 && index < Category.values().length) {
                category = Category.values()[index];
                page = 0;
                render();
            }
            return;
        }
        ItemStack clicked = view.getItem(slot);
        if (clicked.isEmpty()) return;
        if (slot >= PAGE) {
            if (slot == 45) page--;
            else if (slot == 53) page++;
            else if (slot == 49) category = null;
            render();
            return;
        }
        Item item = clicked.getItem();
        if (type == ClickType.QUICK_MOVE) Trade.sellAll(player, item);
        else Trade.buy(player, item, mouse == 1 ? new ItemStack(item).getMaxStackSize() : 1);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
