package com.example.stackbeacons;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class Magnetism implements ModInitializer {
    private static final RegistryKey<Enchantment> KEY = RegistryKey.of(
            RegistryKeys.ENCHANTMENT, Identifier.of("stackbeacons", "magnetismo"));

    // Jugadores que apagaron el imán
    private static final Set<UUID> DISABLED = new HashSet<>();

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(
                CommandManager.literal("iman")
                        .then(CommandManager.literal("on").executes(ctx -> set(ctx.getSource(), true)))
                        .then(CommandManager.literal("off").executes(ctx -> set(ctx.getSource(), false)))));

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                DISABLED.remove(handler.player.getUuid()));

        ServerTickEvents.END_WORLD_TICK.register(world ->
                world.getPlayers().forEach(player -> pull(world, player)));
    }

    private int set(ServerCommandSource source, boolean on) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        if (on) DISABLED.remove(player.getUuid());
        else DISABLED.add(player.getUuid());
        player.sendMessage(Text.literal(on ? "Imán activado" : "Imán desactivado"), true);
        return 1;
    }

    // ¿Cabe al menos una parte de este item en el inventario?
    private boolean hasRoom(ServerPlayerEntity player, ItemStack stack) {
        PlayerInventory inventory = player.getInventory();
        return inventory.getEmptySlot() != -1 || inventory.getOccupiedSlotWithRoomForStack(stack) != -1;
    }

    private void pull(ServerWorld world, ServerPlayerEntity player) {
        // Agachado se desactiva
        if (player.isSpectator() || !player.isAlive() || player.isSneaking()
                || DISABLED.contains(player.getUuid())) return;

        var entry = world.getRegistryManager().get(RegistryKeys.ENCHANTMENT).getEntry(KEY);
        if (entry.isEmpty()) return;

        int level = EnchantmentHelper.getLevel(entry.get(), player.getEquippedStack(EquipmentSlot.LEGS));
        if (level <= 0) return;

        double range = 2 + level * 3; // 5, 8 y 11 bloques
        Vec3d target = player.getPos().add(0, 0.5, 0);

        for (ItemEntity item : world.getEntitiesByClass(ItemEntity.class,
                player.getBoundingBox().expand(range), i -> !i.cannotPickup() && hasRoom(player, i.getStack()))) {
            item.setVelocity(target.subtract(item.getPos()).normalize().multiply(0.35));
            item.velocityModified = true;
        }
    }
}
