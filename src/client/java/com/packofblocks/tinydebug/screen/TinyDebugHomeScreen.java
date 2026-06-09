package com.packofblocks.tinydebug.screen;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import com.packofblocks.tinydebug.TinyDebugClient;
import com.packofblocks.tinydebug.config.TinyDebugConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public final class TinyDebugHomeScreen extends Screen {
    private static final int BUTTON_WIDTH = 130;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BUTTON_GAP = 10;

    private static final int TITLE_COLOR = 0xFFFFFFFF;
    private static final int SUBTITLE_COLOR = 0xFFBDBDBD;
    private static final int DIM_TEXT = 0xFF8F8F8F;
    private static final int AUTHOR_COLOR = 0xFFE4E4E4;
    private static final int AUTHOR_HOVER_COLOR = 0xFFFFFFFF;
    private static final int SIGNAL_BLUE = 0xFF72F7FF;
    private static final int SIGNAL_SOFT = 0xFF8AB8FF;
    private static final int PANEL_BG_BASE = 0x99060B10;
    private static final int PANEL_BORDER_BASE = 0x8872F7FF;

    private final Screen parent;

    private float ticks;
    private float authorHoverProgress;
    private int authorX;
    private int authorY;
    private int authorWidth;
    private int authorHeight;

    public TinyDebugHomeScreen(Screen parent) {
        super(Component.translatable("screen.tinydebug.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int centerX = width / 2;
        int centerY = height / 2;
        int topRowY = centerY - 10;
        int secondRowY = centerY + 20;

        addRenderableWidget(Button.builder(Component.translatable("screen.tinydebug.overlay_settings"), button -> {
            TinyDebugConfig config = config();
            config.enabled = !config.enabled;
            config.save();
            button.setMessage(Component.literal(config.enabled ? "Overlay: On" : "Overlay: Off"));
        }).bounds(centerX - BUTTON_WIDTH - BUTTON_GAP / 2, topRowY, BUTTON_WIDTH, BUTTON_HEIGHT).build());

        addRenderableWidget(Button.builder(Component.translatable("screen.tinydebug.cycle_preset"), button -> {
            TinyDebugConfig config = config();
            config.cyclePreset();
            config.save();
            button.setMessage(Component.literal("Preset: " + config.presetName));
        }).bounds(centerX + BUTTON_GAP / 2, topRowY, BUTTON_WIDTH, BUTTON_HEIGHT).build());

        addRenderableWidget(Button.builder(Component.translatable("screen.tinydebug.compact_layout"), button -> {
            TinyDebugConfig config = config();
            config.compactSingleLine = !config.compactSingleLine;
            config.presetName = "Custom";
            config.save();
            button.setMessage(Component.literal(config.compactSingleLine ? "Compact: On" : "Compact: Off"));
        }).bounds(centerX - BUTTON_WIDTH / 2, secondRowY, BUTTON_WIDTH, BUTTON_HEIGHT).build());

        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(centerX - 50, secondRowY + 30, 100, BUTTON_HEIGHT)
                .build());

        String author = normalAuthorText(false);
        authorWidth = font.width(author);
        authorHeight = 14;
        authorX = centerX - authorWidth / 2;
        authorY = (int) (height * 0.90F) - 5;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        float delta = Minecraft.getInstance().getDeltaTracker().getRealtimeDeltaTicks();
        ticks += delta;

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        renderTitle(graphics);
        renderAuthorSignalLock(graphics, mouseX, mouseY, delta);
    }

    private TinyDebugConfig config() {
        if (TinyDebugClient.CONFIG == null) {
            TinyDebugClient.CONFIG = TinyDebugConfig.load();
        }
        return TinyDebugClient.CONFIG;
    }

    private void renderTitle(GuiGraphicsExtractor graphics) {
        String title = Component.translatable("screen.tinydebug.title").getString();
        String subtitle = Component.translatable("screen.tinydebug.subtitle").getString();

        float titleScale = 2.0F;
        int titleWidth = font.width(title);
        int x = (int) (width / 2.0F - titleWidth * titleScale / 2.0F);
        int y = height / 4 - 22;

        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(titleScale);
        graphics.text(font, title, 0, 0, TITLE_COLOR);
        graphics.pose().popMatrix();

        int subtitleWidth = font.width(subtitle);
        graphics.text(font, subtitle, width / 2 - subtitleWidth / 2, y + 30, SUBTITLE_COLOR);

        String status = "Overlay " + (config().enabled ? "On" : "Off") + "  |  Preset " + config().presetName;
        int statusWidth = font.width(status);
        graphics.text(font, status, width / 2 - statusWidth / 2, y + 43, DIM_TEXT);
    }

    private void renderAuthorSignalLock(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        boolean hovered = isAuthorHovered(mouseX, mouseY);
        float target = hovered ? 1.0F : 0.0F;
        authorHoverProgress += (target - authorHoverProgress) * Math.min(1.0F, delta * 0.20F);

        if (hovered) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
        }

        String text = normalAuthorText(authorHoverProgress > 0.35F);
        int textWidth = font.width(text);
        int centerX = width / 2;
        int textX = centerX - textWidth / 2;
        authorWidth = textWidth;
        authorX = textX;

        int padX = 7;
        int padY = 4;
        int boxX = textX - padX;
        int boxY = authorY - padY;
        int boxWidth = textWidth + padX * 2;
        int boxHeight = authorHeight + padY * 2;

        if (authorHoverProgress > 0.01F) {
            int bgAlpha = (int) Mth.lerp(authorHoverProgress, 0.0F, 150.0F);
            int borderAlpha = (int) Mth.lerp(authorHoverProgress, 0.0F, 190.0F);
            int bg = (bgAlpha << 24) | (PANEL_BG_BASE & 0x00FFFFFF);
            int border = (borderAlpha << 24) | (PANEL_BORDER_BASE & 0x00FFFFFF);

            graphics.fill(boxX, boxY, boxX + boxWidth, boxY + boxHeight, bg);
            graphics.outline(boxX, boxY, boxWidth, boxHeight, border);

            renderSignalBars(graphics, boxX, boxY, boxWidth, boxHeight);
            renderScanline(graphics, boxX, boxY, boxWidth, boxHeight);
            renderCoordinatePings(graphics, boxX, boxY, boxWidth, boxHeight);
        }

        int alpha = (int) Mth.lerp(authorHoverProgress, 155.0F, 255.0F);
        int baseColor = authorHoverProgress > 0.08F ? AUTHOR_HOVER_COLOR : AUTHOR_COLOR;
        int color = (alpha << 24) | (baseColor & 0x00FFFFFF);
        float scale = 1.0F + authorHoverProgress * 0.035F;

        graphics.pose().pushMatrix();
        graphics.pose().translate(centerX, authorY);
        graphics.pose().scale(scale);
        graphics.pose().translate(-textWidth / 2.0F, 0.0F);
        graphics.text(font, text, 0, 0, color);
        graphics.pose().popMatrix();
    }

    private void renderSignalBars(GuiGraphicsExtractor graphics, int boxX, int boxY, int boxWidth, int boxHeight) {
        float progress = authorHoverProgress;
        int baseY = boxY + boxHeight / 2;
        for (int i = 0; i < 3; i++) {
            float wave = 0.5F + 0.5F * Mth.sin(ticks * 0.16F + i * 0.9F);
            int alpha = (int) (progress * Mth.lerp(wave, 80.0F, 220.0F));
            int color = (alpha << 24) | (SIGNAL_BLUE & 0x00FFFFFF);
            int h = 4 + i * 3;
            int offset = 5 + i * 4;

            graphics.fill(boxX - offset, baseY - h / 2, boxX - offset + 2, baseY + h / 2, color);
            graphics.fill(boxX + boxWidth + offset - 2, baseY - h / 2, boxX + boxWidth + offset, baseY + h / 2, color);
        }
    }

    private void renderScanline(GuiGraphicsExtractor graphics, int boxX, int boxY, int boxWidth, int boxHeight) {
        float progress = authorHoverProgress;
        float wrapped = (ticks * 0.035F) % 1.0F;
        int scanWidth = 18;
        int scanX = boxX + 2 + (int) ((boxWidth - scanWidth - 4) * wrapped);
        int scanY = boxY + boxHeight - 4;
        int color = ((int) (progress * 210.0F) << 24) | (SIGNAL_SOFT & 0x00FFFFFF);

        graphics.fill(scanX, scanY, scanX + scanWidth, scanY + 1, color);
    }

    private void renderCoordinatePings(GuiGraphicsExtractor graphics, int boxX, int boxY, int boxWidth, int boxHeight) {
        if (authorHoverProgress < 0.35F) {
            return;
        }

        int alpha = (int) (authorHoverProgress * 145.0F);
        int color = (alpha << 24) | (SIGNAL_BLUE & 0x00FFFFFF);
        int phase = ((int) (ticks / 18.0F)) % 3;

        String left = phase == 0 ? "X:+00" : phase == 1 ? "Y:+00" : "Z:+00";
        String right = phase == 0 ? "Z:-00" : phase == 1 ? "X:-00" : "Y:+00";

        graphics.text(font, left, boxX - font.width(left) - 14, boxY + 2, color);
        graphics.text(font, right, boxX + boxWidth + 14, boxY + 2, color);
    }

    private String normalAuthorText(boolean locked) {
        String name = Component.translatable("screen.tinydebug.author.name").getString();
        if (!locked) {
            return "AUTHOR: " + name;
        }

        boolean blockCursor = ((int) (ticks / 8.0F)) % 2 == 0;
        return "AUTHOR: [ " + name + (blockCursor ? "█" : "_") + " ]";
    }

    private boolean isAuthorHovered(int mouseX, int mouseY) {
        return mouseX >= authorX - 10
                && mouseX <= authorX + authorWidth + 10
                && mouseY >= authorY - 6
                && mouseY <= authorY + authorHeight + 6;
    }
}
