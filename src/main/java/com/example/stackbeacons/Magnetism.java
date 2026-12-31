package com.example.stackbeacons;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public class Magnetism implements ModInitializer {
    private static final RegistryKey<Enchantment> KEY = RegistryKey.of(
            RegistryKeys.ENCHANTMENT, Identifier.of("stackbeacons", "magnetismo"));

    @Override
    public void onInitialize() {
        ServerTickEvents.END_WORLD_TICK.register(world ->
                world.getPlayers().forEach(player -> pull(world, player)));
    }

    private void pull(ServerWorld world, ServerPlayerEntity player) {
        // Agachado se desactiva
        if (player.isSpectator() || !player.isAlive() || player.isSneaking()) return;

        var entry = world.getRegistryManager().get(RegistryKeys.ENCHANTMENT).getEntry(KEY);
        if (entry.isEmpty()) return;

        int level = EnchantmentHelper.getLevel(entry.get(), player.getEquippedStack(EquipmentSlot.LEGS));
        if (level <= 0) return;

        double range = 2 + level * 3; // 5, 8 y 11 bloques
        Vec3d target = player.getPos().add(0, 0.5, 0);

        for (ItemEntity item : world.getEntitiesByClass(ItemEntity.class,
                player.getBoundingBox().expand(range), i -> !i.cannotPickup())) {
            item.setVelocity(target.subtract(item.getPos()).normalize().multiply(0.35));
            item.velocityModified = true;
        }
    }
}
