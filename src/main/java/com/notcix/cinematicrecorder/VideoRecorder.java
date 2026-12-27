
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

    private static final int FPS = 30;

    private static final BlockingQueue<Picture> FRAMES =
        new ArrayBlockingQueue<>(4);

    private static volatile boolean recording = false;
    private static long lastFrameTime = 0;
    private static Thread encoderThread;

    public static boolean isRecording() {
        return recording;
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
            lastFrameTime = 0;
            recording = true;

            encoderThread = new Thread(() -> {

                try {
                    SequenceEncoder encoder =
                        SequenceEncoder.createSequenceEncoder(
                            output, FPS
                        );

                    while (recording || !FRAMES.isEmpty()) {

                        Picture frame = FRAMES.poll(
                            100, TimeUnit.MILLISECONDS
                        );

                        if (frame != null) {
                            encoder.encodeNativeFrame(frame);
                        }
                    }

                    encoder.finish();

                } catch (Exception e) {
                    e.printStackTrace();

                } finally {
                    recording = false;
                }

            }, "CinematicRecorder-Encoder");

            encoderThread.start();

        } catch (Exception e) {
            recording = false;
            e.printStackTrace();
        }
    }

    public static void stop() {
        recording = false;
    }

    public static void captureFrame() {

        if (!recording) return;

        long now = System.nanoTime();

        if (now - lastFrameTime < 1_000_000_000L / FPS) {
            return;
        }

        lastFrameTime = now;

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

            // JCodec RGB uses ONE packed plane:
            // R, G, B, R, G, B...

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

            FRAMES.offer(picture);

        } catch (Exception e) {
            e.printStackTrace();

        } finally {
            image.close();
        }
    }
}
