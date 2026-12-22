package com.example.stackbeacons.mixin;

import com.example.stackbeacons.StackBeacons;
import net.minecraft.block.entity.BeaconBlockEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Objects;

@Mixin(BeaconBlockEntity.class)
public class BeaconBlockEntityMixin {

    @Inject(method = "applyPlayerEffects", at = @At("HEAD"), cancellable = true)
    private static void stackbeacons$collect(World world, BlockPos pos, int beaconLevel,
                                             RegistryEntry<StatusEffect> primary,
                                             RegistryEntry<StatusEffect> secondary,
                                             CallbackInfo ci) {
        if (world.isClient || primary == null) return;

        // Mismo alcance y duración que vanilla
        double range = beaconLevel * 10 + 10;
        int duration = (9 + beaconLevel * 2) * 20;
        boolean same = Objects.equals(primary, secondary);
        int primaryLevels = beaconLevel >= 4 && same ? 2 : 1;
        Box box = new Box(pos).expand(range).stretch(0.0, world.getHeight(), 0.0);

        for (PlayerEntity player : world.getNonSpectatingEntities(PlayerEntity.class, box)) {
            StackBeacons.add(player, primary, primaryLevels, duration);
            if (beaconLevel >= 4 && !same && secondary != null) {
                StackBeacons.add(player, secondary, 1, duration);
            }
        }

        ci.cancel(); // evita que vanilla aplique el efecto por su cuenta
    }
}
