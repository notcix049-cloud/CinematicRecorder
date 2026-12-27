
package com.notcix.cinematicrecorder;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import java.io.IOException;

public class RecordingsScreen extends Screen {

    private final Screen parent;
    private List<Path> recordings = List.of();

    public RecordingsScreen(Screen parent) {
        super(Text.literal("Recordings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        Path folder = FabricLoader.getInstance()
            .getGameDir().resolve("CinematicRecorder");

        try {
            Files.createDirectories(folder);
            try (Stream<Path> files = Files.list(folder)) {
                recordings = files
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().toLowerCase().endsWith(".mp4"))
                    .toList();
            }
        } catch (IOException e) {
            recordings = List.of();
        }

        addDrawableChild(ButtonWidget.builder(
            Text.literal("Back"),
            button -> close()
        ).dimensions(width / 2 - 100, height - 35, 200, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);

        context.drawCenteredTextWithShadow(
            textRenderer, Text.literal("MY RECORDINGS"),
            width / 2, 25, 0xFFFFFFFF
        );

        if (recordings.isEmpty()) {
            context.drawCenteredTextWithShadow(
                textRenderer, Text.literal("No recordings found yet!"),
                width / 2, height / 2, 0xFFAAAAAA
            );
        } else {
            int y = 55;
            for (Path video : recordings) {
                context.drawTextWithShadow(
                    textRenderer,
                    Text.literal(video.getFileName().toString()),
                    width / 2 - 120, y, 0xFFFFFFFF
                );
                y += 23;
            }
        }

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
