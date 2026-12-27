package com.notcix.cinematicrecorder;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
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
    }
}
