package ru.shopmod;

import com.mojang.brigadier.arguments.LongArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class ShopMod implements ModInitializer {
    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            Prices.load();
            Economy.load(server);
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> {
            dispatcher.register(Commands.literal("shop").executes(c -> {
                ShopMenu.open(c.getSource().getPlayerOrException());
                return 1;
            }));

            dispatcher.register(Commands.literal("balance").executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                p.sendSystemMessage(Component.literal("§aБаланс: " + Economy.get(p.getUUID()) + "$"));
                return 1;
            }));

            dispatcher.register(Commands.literal("sell")
                .then(Commands.literal("hand").executes(c -> {
                    Trade.sellHand(c.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("all").executes(c -> {
                    Trade.sellAll(c.getSource().getPlayerOrException(), null);
                    return 1;
                })));

            dispatcher.register(Commands.literal("pay")
                .then(Commands.argument("player", EntityArgument.player())
                .then(Commands.argument("amount", LongArgumentType.longArg(1)).executes(c -> {
                    ServerPlayer from = c.getSource().getPlayerOrException();
                    ServerPlayer to = EntityArgument.getPlayer(c, "player");
                    long amount = LongArgumentType.getLong(c, "amount");
                    if (from == to || !Economy.take(from.getUUID(), amount)) {
                        from.sendSystemMessage(Component.literal("§cПеревод невозможен"));
                        return 0;
                    }
                    Economy.add(to.getUUID(), amount);
                    from.sendSystemMessage(Component.literal("§aОтправлено " + amount + "$"));
                    to.sendSystemMessage(Component.literal("§aПолучено " + amount + "$"));
                    return 1;
                }))));
        });
    }
}
