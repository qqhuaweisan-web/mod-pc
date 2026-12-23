package com.qqhuaweisan.modpc.client;

import com.cinemamod.mcef.MCEFBrowser;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Interactive Chromium window for the in-world PC monitor. */
public final class PCBrowserScreen extends Screen {
    private static final int PAD = 10;
    private final BlockPos monitorPos;
    private MCEFBrowser browser;
    private EditBox address;
    private String status = "Chromium для PC Builder";
    private int browserTop;

    public PCBrowserScreen(BlockPos monitorPos) {
        super(Component.literal("PC Builder Browser"));
        this.monitorPos = monitorPos.immutable();
    }

    @Override
    protected void init() {
        browser = PCBrowserManager.open(monitorPos, "https://www.google.com");
        browserTop = 54;
        int left = PAD;
        int buttonY = 10;
        addRenderableWidget(Button.builder(Component.literal("←"), b -> {
            if (browser != null && browser.canGoBack()) browser.goBack();
        }).bounds(left, buttonY, 28, 20).build());
        addRenderableWidget(Button.builder(Component.literal("→"), b -> {
            if (browser != null && browser.canGoForward()) browser.goForward();
        }).bounds(left + 32, buttonY, 28, 20).build());
        addRenderableWidget(Button.builder(Component.literal("↻"), b -> {
            if (browser != null) browser.reload();
        }).bounds(left + 64, buttonY, 28, 20).build());

        address = new EditBox(font, left + 98, buttonY, Math.max(100, width - 300), 20,
                Component.literal("Адрес или поисковый запрос"));
        address.setMaxLength(2048);
        address.setValue("https://www.google.com");
        address.setResponder(value -> status = value);
        addRenderableWidget(address);
        addRenderableWidget(Button.builder(Component.literal("Перейти"), b -> navigate())
                .bounds(width - 194, buttonY, 78, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Google"), b ->
                PCBrowserManager.navigate("https://www.google.com"))
                .bounds(width - 112, buttonY, 48, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Яндекс"), b ->
                PCBrowserManager.navigate("https://ya.ru"))
                .bounds(width - 60, buttonY, 50, 20).build());

        if (browser != null) {
            browser.resize(Math.max(320, (int) Math.round((width - PAD * 2) * minecraft.getWindow().getGuiScale())),
                    Math.max(180, (int) Math.round((height - browserTop - PAD) * minecraft.getWindow().getGuiScale())));
        } else {
            status = "Chromium ещё не готов. Проверь установку MCEF и перезапусти Minecraft.";
        }
        setInitialFocus(address);
    }

    private void navigate() {
        if (browser != null) {
            PCBrowserManager.navigate(address.getValue());
            address.setFocused(false);
        }
    }

    @Override
    public void resize(Minecraft minecraft, int width, int height) {
        super.resize(minecraft, width, height);
        if (browser != null) {
            browser.resize(Math.max(320, (int) Math.round((width - PAD * 2) * minecraft.getWindow().getGuiScale())),
                    Math.max(180, (int) Math.round((height - browserTop - PAD) * minecraft.getWindow().getGuiScale())));
        }
    }

    private int browserX(double x) {
        return (int) ((x - PAD) * minecraft.getWindow().getGuiScale());
    }

    private int browserY(double y) {
        return (int) ((y - browserTop) * minecraft.getWindow().getGuiScale());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(PAD - 2, browserTop - 2, width - PAD + 2, height - PAD + 2, 0xFF20242B);
        if (browser != null && browser.getRenderer().getTextureID() != 0) {
            RenderSystem.disableDepthTest();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, browser.getRenderer().getTextureID());
            Tesselator t = Tesselator.getInstance();
            BufferBuilder buffer = t.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            buffer.addVertex(PAD, height - PAD, 0).setUv(0, 1).setColor(255, 255, 255, 255);
            buffer.addVertex(width - PAD, height - PAD, 0).setUv(1, 1).setColor(255, 255, 255, 255);
            buffer.addVertex(width - PAD, browserTop, 0).setUv(1, 0).setColor(255, 255, 255, 255);
            buffer.addVertex(PAD, browserTop, 0).setUv(0, 0).setColor(255, 255, 255, 255);
            BufferUploader.drawWithShader(buffer.buildOrThrow());
            RenderSystem.setShaderTexture(0, 0);
            RenderSystem.enableDepthTest();
        } else {
            graphics.drawCenteredString(font, status, width / 2, height / 2, 0xFFFFFFFF);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (browser != null && mouseY >= browserTop && mouseY <= height - PAD) {
            browser.sendMousePress(browserX(mouseX), browserY(mouseY), button);
            browser.setFocus(true);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (browser != null && mouseY >= browserTop && mouseY <= height - PAD) {
            browser.sendMouseRelease(browserX(mouseX), browserY(mouseY), button);
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        if (browser != null && mouseY >= browserTop) browser.sendMouseMove(browserX(mouseX), browserY(mouseY));
        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (browser != null && mouseY >= browserTop) {
            browser.sendMouseWheel(browserX(mouseX), browserY(mouseY), scrollY, 0);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER && address != null && address.isFocused()) {
            navigate();
            return true;
        }
        if (browser != null && address != null && !address.isFocused()) {
            browser.sendKeyPress(keyCode, scanCode, modifiers);
            browser.setFocus(true);
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (browser != null && address != null && !address.isFocused()) {
            browser.sendKeyRelease(keyCode, scanCode, modifiers);
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (browser != null && address != null && !address.isFocused() && codePoint != 0) {
            browser.sendKeyTyped(codePoint, modifiers);
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public void onClose() {
        // Keep the browser alive so the physical monitor continues showing the page.
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
