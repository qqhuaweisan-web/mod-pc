package io.github.qqhuaweisan.gamevision.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class GameVisionScreen extends Screen {
    private static final int PANEL_WIDTH = 300;
    private static final int PANEL_HEIGHT = 218;

    public GameVisionScreen() {
        super(Component.literal("GameVision"));
    }

    @Override
    protected void init() {
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;

        addRenderableWidget(Button.builder(toggleText("Training dummy ESP", GameVisionConfig.dummyEspEnabled), button -> {
            GameVisionConfig.dummyEspEnabled = !GameVisionConfig.dummyEspEnabled;
            button.setMessage(toggleText("Training dummy ESP", GameVisionConfig.dummyEspEnabled));
        }).bounds(left + 18, top + 66, PANEL_WIDTH - 36, 24).build());

        addRenderableWidget(Button.builder(toggleText("Training FOV ring", GameVisionConfig.showTrainingRing), button -> {
            GameVisionConfig.showTrainingRing = !GameVisionConfig.showTrainingRing;
            button.setMessage(toggleText("Training FOV ring", GameVisionConfig.showTrainingRing));
        }).bounds(left + 18, top + 98, PANEL_WIDTH - 36, 24).build());

        addRenderableWidget(Button.builder(Component.literal("Distance: " + (int) GameVisionConfig.maxDummyDistance + " blocks"), button -> {
            GameVisionConfig.maxDummyDistance = GameVisionConfig.maxDummyDistance >= 96.0 ? 16.0 : GameVisionConfig.maxDummyDistance + 16.0;
            button.setMessage(Component.literal("Distance: " + (int) GameVisionConfig.maxDummyDistance + " blocks"));
        }).bounds(left + 18, top + 130, PANEL_WIDTH - 36, 24).build());

        addRenderableWidget(Button.builder(Component.literal("Close"), button -> onClose())
                .bounds(left + 18, top + 174, PANEL_WIDTH - 36, 24).build());
    }

    private static Component toggleText(String name, boolean enabled) {
        return Component.literal(name + ": " + (enabled ? "ON" : "OFF"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;

        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xF014171D);
        graphics.fill(left, top, left + PANEL_WIDTH, top + 3, 0xFF39A9FF);
        graphics.drawString(this.font, "GAMEVISION", left + 18, top + 18, 0xFFFFFFFF, false);
        graphics.drawString(this.font, "LOCAL TRAINING VISUALIZER", left + 18, top + 36, 0xFF9AA7B5, false);
        graphics.drawString(this.font, "Only named training dummies are highlighted.", left + 18, top + 154, 0xFF9AA7B5, false);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
