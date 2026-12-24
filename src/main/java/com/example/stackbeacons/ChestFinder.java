package com.example.stackbeacons;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ChestFinder implements ModInitializer {
    private static final String TAG = "cofres_marca";
    private int ticksLeft = 0;
    private ServerCommandSource lastSource;

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(
                CommandManager.literal("cofres")
                        .executes(ctx -> scan(ctx.getSource(), 64))
                        .then(CommandManager.literal("quitar")
                                .executes(ctx -> {
                                    clear(ctx.getSource());
                                    return 1;
                                }))
                        .then(CommandManager.argument("radio", IntegerArgumentType.integer(8, 128))
                                .executes(ctx -> scan(ctx.getSource(),
                                        IntegerArgumentType.getInteger(ctx, "radio"))))));

        // Las marcas desaparecen solas después de 60 segundos
        ServerTickEvents.END_SERVER_TICK.register((MinecraftServer server) -> {
            if (ticksLeft > 0 && --ticksLeft == 0) clear(lastSource);
        });
    }

    private int scan(ServerCommandSource source, int radius) {
        clear(source);
        BlockPos center = BlockPos.ofFloored(source.getPosition());
        List<BlockPos> found = new ArrayList<>();

        for (int cx = (center.getX() - radius) >> 4; cx <= (center.getX() + radius) >> 4; cx++) {
            for (int cz = (center.getZ() - radius) >> 4; cz <= (center.getZ() + radius) >> 4; cz++) {
                WorldChunk chunk = source.getWorld().getChunkManager().getWorldChunk(cx, cz);
                if (chunk == null) continue; // chunk sin cargar
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof ChestBlockEntity && be.getPos().isWithinDistance(center, radius)) {
                        found.add(be.getPos());
                    }
                }
            }
        }

        found.sort(Comparator.comparingDouble(p -> p.getSquaredDistance(center)));
        source.sendFeedback(() -> Text.literal("Cofres encontrados: " + found.size()), false);

        for (BlockPos p : found) {
            int distance = (int) Math.sqrt(p.getSquaredDistance(center));
            source.sendFeedback(() -> Text.literal(
                    "X " + p.getX() + "  Y " + p.getY() + "  Z " + p.getZ() + "  (" + distance + " bloques)"), false);
            run(source, "summon minecraft:block_display " + p.getX() + " " + p.getY() + " " + p.getZ()
                    + " {Tags:[\"" + TAG + "\"],Glowing:1b,block_state:{Name:\"minecraft:gold_block\"},"
                    + "transformation:{translation:[0.25f,0.25f,0.25f],scale:[0.5f,0.5f,0.5f],"
                    + "left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}");
        }

        lastSource = source;
        ticksLeft = 20 * 60;
        return found.size();
    }

    private void clear(ServerCommandSource source) {
        run(source, "kill @e[type=minecraft:block_display,tag=" + TAG + "]");
    }

    private void run(ServerCommandSource source, String command) {
        source.getServer().getCommandManager()
                .executeWithPrefix(source.withLevel(2).withSilent(), command);
    }
}
