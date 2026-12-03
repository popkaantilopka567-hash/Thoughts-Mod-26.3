package ru.thoughts;

import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;

public class ThoughtsClient implements ClientModInitializer {
    static Config config;
    static ThoughtHud hud;
    private boolean openSettings;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        hud = new ThoughtHud(config);
        Triggers triggers = new Triggers(config, hud);

        // экран открывается на следующем тике, когда чат уже закрылся
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
                dispatcher.register(ClientCommands.literal("thoughts").executes(context -> {
                    openSettings = true;
                    return Command.SINGLE_SUCCESS;
                }).then(ClientCommands.literal("argue").executes(context -> {
                    triggers.argue();
                    return Command.SINGLE_SUCCESS;
                })).then(ClientCommands.literal("test").executes(context -> {
                    hud.show("Это пример текста. Здесь будет чей-то мир, полный фантазий.", false);
                    return Command.SINGLE_SUCCESS;
                }))));

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("thoughts", "box"), hud::extract);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            triggers.tick(client);
            if (!client.isPaused()) hud.tick();
            hud.sync(client.isPaused());
            if (openSettings) {
                openSettings = false;
                client.gui.setScreen(Settings.create(null));
            }
        });
    }
}
