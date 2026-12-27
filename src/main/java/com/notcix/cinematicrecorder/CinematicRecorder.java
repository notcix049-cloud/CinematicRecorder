package com.notcix.cinematicrecorder;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class CinematicRecorder implements ClientModInitializer {

    private static boolean recording = false;
    private static boolean keyPressed = false;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean pressed = GLFW.glfwGetKey(
                client.getWindow().getHandle(),
                GLFW.GLFW_KEY_F8
            ) == GLFW.GLFW_PRESS;

            if (pressed && !keyPressed) {
                recording = !recording;

                if (client.player != null) {
                    client.player.sendMessage(
                        Text.literal(recording
                            ? "Recording started!"
                            : "Recording stopped!"),
                        false
                    );
                }
            }

            keyPressed = pressed;
        });
    }
}
