package com.notcix.cinematicrecorder;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class CinematicRecorder implements ClientModInitializer {

    public static KeyBinding OPEN_MENU_KEY;

    @Override
    public void onInitializeClient() {

        OPEN_MENU_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyBinding(
                "key.cinematic_recorder.open",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_F8,
                "category.cinematic_recorder"
            )
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (OPEN_MENU_KEY.wasPressed()) {
                client.setScreen(new RecorderScreen());
            }
        });

        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            VideoRecorder.captureFrame();
        });

        ScreenEvents.AFTER_INIT.register(
            (client, screen, scaledWidth, scaledHeight) -> {
                if (screen instanceof TitleScreen) {

                    ButtonWidget recordingsButton =
                        ButtonWidget.builder(
                            Text.literal("Recordings"),
                            button -> client.setScreen(
                                new RecordingsScreen(screen)
                            )
                        )
                        .dimensions(
                            scaledWidth / 2 - 100,
                            scaledHeight / 2 + 75,
                            200,
                            20
                        )
                        .build();

                    Screens.getButtons(screen).add(recordingsButton);
                }
            }
        );
    }
}
