package com.example.stackbeacons;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;

import java.util.HashMap;
import java.util.Map;

public class StackBeacons implements ModInitializer {
    /** Nivel máximo acumulado (10 = X). */
    private static final int MAX_LEVEL = 10;
    /** Resistencia V da casi inmunidad total, por eso se limita a IV. */
    private static final int MAX_RESISTANCE = 4;

    private record Total(int levels, int duration) {
        Total add(Total other) {
            return new Total(levels + other.levels, Math.max(duration, other.duration));
        }
    }

    // Aportes de todos los beacons durante el tick actual
    private static final Map<PlayerEntity, Map<RegistryEntry<StatusEffect>, Total>> PENDING = new HashMap<>();

    public static void add(PlayerEntity player, RegistryEntry<StatusEffect> effect, int levels, int duration) {
        PENDING.computeIfAbsent(player, p -> new HashMap<>())
               .merge(effect, new Total(levels, duration), Total::add);
    }

    @Override
    public void onInitialize() {
        // Los beacons actúan cada 80 ticks, todos en el mismo tick.
        // Al terminar el tick del mundo se aplica la suma.
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            PENDING.forEach((player, effects) -> effects.forEach((effect, total) -> {
                int max = effect.equals(StatusEffects.RESISTANCE) ? MAX_RESISTANCE : MAX_LEVEL;
                int amplifier = Math.min(total.levels(), max) - 1;
                player.addStatusEffect(new StatusEffectInstance(effect, total.duration(), amplifier, true, true));
            }));
            PENDING.clear();
        });
    }
}
