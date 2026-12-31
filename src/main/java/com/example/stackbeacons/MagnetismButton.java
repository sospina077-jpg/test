package com.example.stackbeacons;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.ingame.AbstractInventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class MagnetismButton implements ClientModInitializer {
    private static boolean on = true;

    @Override
    public void onInitializeClient() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> on = true);

        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof AbstractInventoryScreen<?>)) return;

            // Botón en la esquina superior izquierda del inventario
            Screens.getButtons(screen).add(ButtonWidget.builder(label(), button -> {
                if (client.player == null) return;
                on = !on;
                client.player.networkHandler.sendChatCommand(on ? "iman on" : "iman off");
                button.setMessage(label());
            }).dimensions(5, 5, 80, 20).build());
        });
    }

    private static Text label() {
        return Text.literal(on ? "Imán: ON" : "Imán: OFF");
    }
}
