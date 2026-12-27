package com.notcix.cinematicrecorder;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

public class RecorderScreen extends Screen {

    private int chunks = 12;
    private int fps = 60;
    private String cameraMode = "Free";
    private String status = "Ready";

    public RecorderScreen() {
        super(Text.literal("Cinematic Recorder"));
    }

    @Override
    protected void init() {
        int center = width / 2;
        int left = center - 190;
        int right = center + 10;
        int top = height / 2 - 105;

        VideoRecorder.setFPS(fps);

        addDrawableChild(ButtonWidget.builder(
            Text.literal("▶ Start Recording"),
            button -> {
                VideoRecorder.setFPS(fps);
                VideoRecorder.start();

                status = VideoRecorder.isRecording()
                    ? "Recording..."
                    : "Could not start!";
            }
        ).dimensions(left, top, 180, 35).build());

        addDrawableChild(ButtonWidget.builder(
            Text.literal("■ Stop Recording"),
            button -> {
                VideoRecorder.stop();
                status = "Saving recording...";
            }
        ).dimensions(right, top, 180, 35).build());

        addDrawableChild(new ChunkSlider(
            center - 165, top + 85, 330, 20
        ));

        addDrawableChild(ButtonWidget.builder(
            Text.literal("FPS: " + fps + " ▼"),
            button -> {
                fps = fps == 60 ? 120 :
                      fps == 120 ? 240 : 60;

                VideoRecorder.setFPS(fps);

                button.setMessage(
                    Text.literal("FPS: " + fps + " ▼")
                );
            }
        ).dimensions(left, top + 125, 180, 30).build());

        addDrawableChild(ButtonWidget.builder(
            Text.literal("Camera: " + cameraMode + " ▼"),
            button -> {
                cameraMode = cameraMode.equals("Free")
                    ? "Follow" : "Free";

                button.setMessage(
                    Text.literal("Camera: " + cameraMode + " ▼")
                );
            }
        ).dimensions(right, top + 125, 180, 30).build());

        addDrawableChild(ButtonWidget.builder(
            Text.literal("Close"),
            button -> close()
        ).dimensions(center - 45, top + 170, 90, 25).build());
    }

    @Override
    public void render(
        DrawContext context,
        int mouseX,
        int mouseY,
        float delta
    ) {
        renderBackground(context, mouseX, mouseY, delta);

        int center = width / 2;
        int left = center - 200;
        int top = height / 2 - 130;

        context.fill(
            left, top, left + 400, top + 225, 0xEE171C29
        );

        context.fill(
            left, top, left + 400, top + 3, 0xFFAAAAAA
        );

        context.drawCenteredTextWithShadow(
            textRenderer,
            Text.literal("CINEMATIC RECORDER"),
            center, top + 13, 0xFFFFFFFF
        );

        context.drawTextWithShadow(
            textRenderer,
            Text.literal("Render Distance (Chunks): " + chunks),
            left + 25, top + 88, 0xFFFFFFFF
        );

        context.drawTextWithShadow(
            textRenderer,
            Text.literal("4"),
            left + 25, top + 119, 0xFFAAAAAA
        );

        context.drawTextWithShadow(
            textRenderer,
            Text.literal("32"),
            left + 360, top + 119, 0xFFAAAAAA
        );

        context.drawCenteredTextWithShadow(
            textRenderer,
            Text.literal(status),
            center, top + 185, 0xFF55FF55
        );

        context.drawCenteredTextWithShadow(
            textRenderer,
            Text.literal("Save: .minecraft/CinematicRecorder"),
            center, top + 205, 0xFFBBBBBB
        );

        super.render(context, mouseX, mouseY, delta);
    }

    private class ChunkSlider extends SliderWidget {

        ChunkSlider(int x, int y, int width, int height) {
            super(
                x, y, width, height,
                Text.literal(""),
                (chunks - 4) / 28.0
            );
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            chunks = 4 + (int) Math.round(value * 28);
            setMessage(Text.literal(chunks + " chunks"));
        }

        @Override
        protected void applyValue() {
            chunks = 4 + (int) Math.round(value * 28);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
