package com.notcix.cinematicrecorder;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.util.ScreenshotRecorder;

import org.jcodec.api.SequenceEncoder;
import org.jcodec.common.model.ColorSpace;
import org.jcodec.common.model.Picture;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public class VideoRecorder {

    private static volatile int targetFPS = 60;
    private static volatile int sessionFPS = 60;

    private static volatile boolean recording = false;
    private static volatile Thread encoderThread;

    private static final BlockingQueue<Picture> FRAMES =
        new ArrayBlockingQueue<>(8);

    private static volatile long lastCaptureNanos = 0;

    public static boolean isRecording() {
        return recording;
    }

    public static int getFPS() {
        return targetFPS;
    }

    public static void setFPS(int fps) {
        if (fps == 60 || fps == 120 || fps == 240) {
            targetFPS = fps;
        }
    }

    public static synchronized void start() {

        if (recording) return;

        if (encoderThread != null && encoderThread.isAlive()) {
            return;
        }

        try {
            Path folder = FabricLoader.getInstance()
                .getGameDir()
                .resolve("CinematicRecorder");

            Files.createDirectories(folder);

            File output = folder.resolve(
                "Recording_" + System.currentTimeMillis() + ".mp4"
            ).toFile();

            FRAMES.clear();

            sessionFPS = targetFPS;
            lastCaptureNanos = 0;
            recording = true;

            encoderThread = new Thread(() -> {

                SequenceEncoder encoder = null;

                try {
                    encoder = SequenceEncoder.createSequenceEncoder(
                        output, sessionFPS
                    );

                    while (recording || !FRAMES.isEmpty()) {

                        Picture frame = FRAMES.poll(
                            100, TimeUnit.MILLISECONDS
                        );

                        if (frame != null) {
                            encoder.encodeNativeFrame(frame);
                        }
                    }

                } catch (Exception e) {
                    e.printStackTrace();

                } finally {

                    if (encoder != null) {
                        try {
                            encoder.finish();
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }

                    FRAMES.clear();
                    recording = false;
                    encoderThread = null;
                }

            }, "CinematicRecorder-Encoder");

            encoderThread.start();

        } catch (Exception e) {
            recording = false;
            encoderThread = null;
            e.printStackTrace();
        }
    }

    public static void stop() {
        recording = false;
    }

    public static void captureFrame() {

        if (!recording) return;

        try {
            long now = System.nanoTime();
            long interval = 1_000_000_000L / sessionFPS;

            if (lastCaptureNanos != 0 &&
                now - lastCaptureNanos < interval) {
                return;
            }

            lastCaptureNanos = now;

            MinecraftClient client = MinecraftClient.getInstance();

            NativeImage image = ScreenshotRecorder.takeScreenshot(
                client.getFramebuffer()
            );

            try {
                int width = image.getWidth() & ~1;
                int height = image.getHeight() & ~1;

                if (width < 2 || height < 2) return;

                Picture picture = Picture.create(
                    width,
                    height,
                    ColorSpace.RGB
                );

                byte[] rgb = picture.getPlaneData(0);
                int index = 0;

                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {

                        int color = image.getColorArgb(x, y);

                        rgb[index++] =
                            (byte) (((color >> 16) & 255) - 128);

                        rgb[index++] =
                            (byte) (((color >> 8) & 255) - 128);

                        rgb[index++] =
                            (byte) ((color & 255) - 128);
                    }
                }

                // Never block Minecraft's render thread.
                FRAMES.offer(picture);

            } finally {
                image.close();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

