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
import java.util.concurrent.atomic.AtomicReference;

public class VideoRecorder {

    private static volatile int targetFPS = 60;
    private static volatile int sessionFPS = 60;

    private static volatile boolean recording = false;

    private static volatile Thread encoderThread;

    private static final AtomicReference<Picture> latestFrame =
        new AtomicReference<>();

    private static volatile long recordingStartNanos;
    private static volatile long finalFrameCount;
    private static volatile long lastCaptureNanos;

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

            latestFrame.set(null);

            sessionFPS = targetFPS;
            recordingStartNanos = System.nanoTime();
            lastCaptureNanos = 0;
            finalFrameCount = 0;

            recording = true;

            encoderThread = new Thread(() -> {

                try {
                    SequenceEncoder encoder =
                        SequenceEncoder.createSequenceEncoder(
                            output, sessionFPS
                        );

                    long encodedFrames = 0;

                    while (true) {

                        long dueFrames;

                        if (recording) {
                            long elapsed =
                                System.nanoTime() - recordingStartNanos;

                            dueFrames =
                                (elapsed * sessionFPS
                                    / 1_000_000_000L) + 1;
                        } else {
                            dueFrames = finalFrameCount;
                        }

                        if (encodedFrames >= dueFrames) {
                            if (!recording) break;

                            Thread.sleep(1);
                            continue;
                        }

                        Picture frame = latestFrame.get();

                        if (frame == null) {
                            Thread.sleep(1);
                            continue;
                        }

                        encoder.encodeNativeFrame(frame);
                        encodedFrames++;
                    }

                    encoder.finish();

                } catch (Exception e) {
                    e.printStackTrace();

                } finally {
                    recording = false;
                    latestFrame.set(null);
                    encoderThread = null;
                }

            }, "CinematicRecorder-Encoder");

            encoderThread.start();

        } catch (Exception e) {
            recording = false;
            e.printStackTrace();
        }
    }

    public static void stop() {

        if (!recording) return;

        long elapsed = System.nanoTime() - recordingStartNanos;

        finalFrameCount = Math.max(
            1,
            (elapsed * sessionFPS / 1_000_000_000L) + 1
        );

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
                if (!recording) return;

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

                latestFrame.set(picture);

            } finally {
                image.close();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
