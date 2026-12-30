package com.multishotplus.client;

import com.multishotplus.config.MultishotPlusConfig;
import com.multishotplus.config.TensionLevel;
import com.multishotplus.sound.ModSounds;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;

import java.util.Locale;

public class MultishotPlusConfigScreen extends Screen {
    private static final float MAX_PREVIEW_BLOCKS = 15.0f;
    private static final float ONE_BLOCK_METERS = 1.0f;
    private static final int GREEN_RULER_COLOR = 0xEE5CE67A;
    private static final int CONE_FILL_COLOR = 0x2E4CC9F0;
    private static final int CONE_LINE_COLOR = 0xEE4CC9F0;

    private static final Identifier VANILLA_CROSSBOW_ARROW_TEX =
            Identifier.withDefaultNamespace("textures/item/crossbow_arrow.png");

    private final Screen parent;
    private final MultishotPlusConfig config;

    private TensionLevel pendingLevel;
    private long appliedFlashUntilNs = -1L;

    private TensionLevelSlider tensionSlider;
    private Button applyButton;
    private Button resetButton;

    // Preview box bounds computed in init()
    private int previewLeft;
    private int previewTop;
    private int previewRight;
    private int previewBottom;
    private int dividerX;

    // Controls panel layout computed in init()
    private int controlsCenterX;
    private int controlsWidth;
    private int sliderTopY;
    private int sliderBottomY;

    public MultishotPlusConfigScreen(Screen parent) {
        super(Component.translatable("screen.multishot_plus.title"));
        this.parent = parent;
        this.config = MultishotPlusConfig.get();
        this.pendingLevel = this.config.tensionLevel();
    }

    @Override
    protected void init() {
        int margin = Math.max(16, Math.min(28, this.width / 24));
        int topHeaderBottom = 38;
        int bottomFooterTop = this.height - 18;

        int usableWidth = this.width - margin * 2;
        int leftWidth = Math.max(190, (int) (usableWidth * 0.54f));
        this.dividerX = margin + leftWidth + 12;

        this.previewLeft = margin;
        this.previewTop = topHeaderBottom;
        this.previewRight = this.dividerX - 12;
        this.previewBottom = bottomFooterTop;

        int rightLeft = this.dividerX + 14;
        int rightRight = this.width - margin;
        this.controlsWidth = Math.max(160, Math.min(248, rightRight - rightLeft));
        this.controlsCenterX = rightLeft + (rightRight - rightLeft) / 2;
        int widgetX = this.controlsCenterX - this.controlsWidth / 2;

        int totalControlsHeight = 160;
        int startY = this.previewTop + Math.max(30, (this.previewBottom - this.previewTop - totalControlsHeight) / 2 + 12);

        this.sliderTopY = startY;
        this.tensionSlider = new TensionLevelSlider(
                widgetX,
                startY,
                this.controlsWidth,
                20,
                this.pendingLevel
        );
        this.addRenderableWidget(this.tensionSlider);
        this.sliderBottomY = startY + 20;

        int btnY = startY + 56;
        this.applyButton = Button.builder(
                        Component.translatable("screen.multishot_plus.apply"),
                        button -> applyPendingChanges())
                .bounds(widgetX, btnY, this.controlsWidth, 20)
                .build();
        this.addRenderableWidget(this.applyButton);

        btnY += 26;
        this.resetButton = Button.builder(
                        Component.translatable("screen.multishot_plus.reset_vanilla"),
                        button -> {
                            this.pendingLevel = TensionLevel.LEVEL_1;
                            this.tensionSlider.setLevel(this.pendingLevel);
                            updateButtonStates();
                        })
                .bounds(widgetX, btnY, this.controlsWidth, 20)
                .build();
        this.addRenderableWidget(this.resetButton);

        btnY += 32;
        this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.multishot_plus.close"),
                        button -> onClose())
                .bounds(widgetX, btnY, this.controlsWidth, 20)
                .build());

        updateButtonStates();
    }

    private void applyPendingChanges() {
        this.config.setTensionLevel(this.pendingLevel);
        MultishotPlusConfig.save();
        this.appliedFlashUntilNs = System.nanoTime() + 2_200_000_000L;
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play(
                    SimpleSoundInstance.forUI(ModSounds.forTensionLevel(this.config.tensionLevel()), 1.0f)
            );
        }
        updateButtonStates();
    }

    private boolean hasUnappliedChanges() {
        return this.pendingLevel != this.config.tensionLevel();
    }

    private void updateButtonStates() {
        if (this.applyButton != null) {
            this.applyButton.active = hasUnappliedChanges();
        }
        if (this.resetButton != null) {
            this.resetButton.active = this.pendingLevel != TensionLevel.LEVEL_1;
        }
    }

    @Override
    public void onClose() {
        // Do NOT save unapplied pendingLevel changes on Esc / Close.
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gui, int mouseX, int mouseY, float partialTick) {
        gui.centeredText(this.font, this.title, this.width / 2, 12, 0xFFFFFFFF);
        gui.centeredText(this.font, Component.translatable("screen.multishot_plus.subtitle"), this.width / 2, 24, 0xFFAAAAAA);

        gui.fill(this.dividerX, this.previewTop, this.dividerX + 1, this.previewBottom, 0x55FFFFFF);

        renderPreviewCanvas(gui);
        renderControlsReadouts(gui);

        super.extractRenderState(gui, mouseX, mouseY, partialTick);
    }

    private void renderControlsReadouts(GuiGraphicsExtractor gui) {
        TensionLevel applied = this.config.tensionLevel();
        TensionLevel pending = this.pendingLevel;
        float appliedTotal = applied.reloadSeconds(0);
        float appliedQc3 = applied.reloadSeconds(3);
        float pendingTotal = pending.reloadSeconds(0);
        float pendingQc3 = pending.reloadSeconds(3);
        boolean dirty = hasUnappliedChanges();

        // Line 1 above slider: APPLIED reload time (white); NO red text when already applied.
        String appliedStr = Component.translatable("screen.multishot_plus.reload_base", formatSeconds(appliedTotal)).getString();
        String deltaStr = "";
        int deltaColor = 0xFFFFFFFF;
        if (dirty) {
            float delta = pendingTotal - appliedTotal;
            if (delta > 0.0005f) {
                deltaStr = " +" + formatSeconds(delta) + " с";
                deltaColor = 0xFFFF5555;
            } else if (delta < -0.0005f) {
                deltaStr = " −" + formatSeconds(-delta) + " с";
                deltaColor = 0xFF7EE081;
            }
        }
        int appliedW = this.font.width(appliedStr);
        int deltaW = this.font.width(deltaStr);
        int lineX = this.controlsCenterX - (appliedW + deltaW) / 2;
        int lineY = this.sliderTopY - 26;
        gui.text(this.font, appliedStr, lineX, lineY, 0xFFFFFFFF, true);
        if (!deltaStr.isEmpty()) {
            gui.text(this.font, deltaStr, lineX + appliedW, lineY, deltaColor, true);
        }

        // Line 2 above slider: applied info when clean, pending preview total when dirty
        Component subLine;
        if (!dirty) {
            subLine = applied == TensionLevel.LEVEL_1
                    ? Component.translatable("screen.multishot_plus.reload_vanilla")
                    : Component.translatable("screen.multishot_plus.reload_applied_qc3", applied.roman(), formatSeconds(appliedQc3));
        } else {
            subLine = Component.translatable("screen.multishot_plus.reload_selected", formatSeconds(pendingTotal), formatSeconds(pendingQc3));
        }
        gui.centeredText(this.font, subLine, this.controlsCenterX, this.sliderTopY - 13, 0xFFB8C2CC);

        // Offset readout below slider
        float half = pending.spreadAngle() / 2.0f;
        String negStr = "−" + formatAngle(half) + "°";
        String posStr = "+" + formatAngle(half) + "°";
        Component readout = Component.translatable("screen.multishot_plus.angles_readout", negStr, posStr);
        gui.centeredText(this.font, readout, this.controlsCenterX, this.sliderBottomY + 7, 0xFFDDDDDD);

        // Dirty / Applied / Saved status line
        int statusY = this.sliderBottomY + 20;
        if (dirty) {
            gui.centeredText(
                    this.font,
                    Component.translatable("screen.multishot_plus.status_dirty"),
                    this.controlsCenterX,
                    statusY,
                    0xFFFFC145
            );
        } else if (System.nanoTime() < this.appliedFlashUntilNs) {
            gui.centeredText(
                    this.font,
                    Component.translatable("screen.multishot_plus.status_applied"),
                    this.controlsCenterX,
                    statusY,
                    0xFF7EE081
            );
        } else {
            gui.centeredText(
                    this.font,
                    Component.translatable("screen.multishot_plus.status_saved", applied.roman(), applied.spreadAngle()),
                    this.controlsCenterX,
                    statusY,
                    0xFF8FA1B3
            );
        }
    }

    private void renderPreviewCanvas(GuiGraphicsExtractor gui) {
        int left = this.previewLeft;
        int top = this.previewTop;
        int right = this.previewRight;
        int bottom = this.previewBottom;
        int w = right - left;
        int h = bottom - top;

        gui.fill(left, top, right, bottom, 0xCC11161D);
        gui.outline(left, top, w, h, 0x996A7A8C);

        gui.enableScissor(left + 1, top + 1, right - 1, bottom - 1);

        float cx = left + w * 0.5f;
        float crossbowY = bottom - 34.0f;
        float originY = crossbowY - 14.0f;

        float maxVerticalLen = Math.max(80.0f, originY - (top + 28.0f));
        float maxHorizontalLen = (w * 0.5f - 46.0f) / (float) Math.sin(Math.toRadians(18.0));
        float coneLen = Math.min(maxVerticalLen, maxHorizontalLen);
        float pxPerBlock = coneLen / MAX_PREVIEW_BLOCKS;

        float fullAngle = this.pendingLevel.spreadAngle();
        float halfAngle = fullAngle * 0.5f;
        float halfRad = (float) Math.toRadians(halfAngle);

        int[] blockMarks = new int[]{5, 10, 15};
        for (int blocks : blockMarks) {
            float r = blocks * pxPerBlock;
            int arcColor = blocks == 15 ? 0x4AFFFFFF : 0x38FFFFFF;
            drawSmoothArc(gui, cx, originY, r, -18.0f, 18.0f, arcColor);

            float labelRad = (float) Math.toRadians(18.0);
            int lx = Math.round(cx + (float) Math.sin(labelRad) * r) + 5;
            int ly = Math.round(originY - (float) Math.cos(labelRad) * r) - 4;
            Component markText = Component.translatable("screen.multishot_plus.distance_unit", blocks);
            gui.text(this.font, markText, lx, ly, 0xFFB5C4D4, false);

            if (blocks == 5 || blocks == 10) {
                float halfBlockPx = (ONE_BLOCK_METERS * 0.5f) * pxPerBlock;
                int hy = Math.round(originY - r);
                int hx0 = Math.round(cx - halfBlockPx);
                int hx1 = Math.max(hx0 + 4, Math.round(cx + halfBlockPx));
                gui.fill(hx0, hy, hx1 + 1, hy + 1, GREEN_RULER_COLOR);
                gui.fill(hx0, hy - 2, hx0 + 1, hy + 3, GREEN_RULER_COLOR);
                gui.fill(hx1, hy - 2, hx1 + 1, hy + 3, GREEN_RULER_COLOR);
            }
        }

        drawFilledCone(gui, cx, originY, coneLen, halfRad, CONE_FILL_COLOR);
        drawDashedLine(gui, cx, originY - 2.0f, cx, originY - coneLen, 0x66FFFFFF);

        float leftEndX = cx - (float) Math.sin(halfRad) * coneLen;
        float leftEndY = originY - (float) Math.cos(halfRad) * coneLen;
        float rightEndX = cx + (float) Math.sin(halfRad) * coneLen;
        float rightEndY = originY - (float) Math.cos(halfRad) * coneLen;

        drawLine(gui, cx, originY, leftEndX, leftEndY, CONE_LINE_COLOR);
        drawLine(gui, cx, originY, rightEndX, rightEndY, CONE_LINE_COLOR);
        drawSmoothArc(gui, cx, originY, coneLen, -halfAngle, halfAngle, CONE_LINE_COLOR);

        float angleArcR = Math.min(44.0f, coneLen * 0.26f);
        drawSmoothArc(gui, cx, originY, angleArcR, -halfAngle, halfAngle, 0xCCFFFFFF);

        String angleLabel = this.pendingLevel.roman() + " • " + this.pendingLevel.spreadAngle() + "°";
        int labelY = Math.round(originY - Math.min(54.0f, coneLen * 0.34f));
        int labelW = this.font.width(angleLabel);
        gui.fill(Math.round(cx - labelW * 0.5f - 4), labelY - 2, Math.round(cx + labelW * 0.5f + 4), labelY + 10, 0xCC0B0F14);
        gui.centeredText(this.font, angleLabel, Math.round(cx), labelY, 0xFFFFFFFF);

        drawVanillaCrossbow(gui, cx, crossbowY);

        gui.disableScissor();

        gui.text(this.font, Component.translatable("screen.multishot_plus.scale_label"), left + 8, top + 6, 0x99CCCCCC, false);

        int legendY = bottom - 22;
        int iconX0 = left + 8;
        int iconX1 = iconX0 + 10;
        int iconMidY = legendY + 4;
        gui.fill(iconX0, iconMidY, iconX1 + 1, iconMidY + 1, GREEN_RULER_COLOR);
        gui.fill(iconX0, iconMidY - 2, iconX0 + 1, iconMidY + 3, GREEN_RULER_COLOR);
        gui.fill(iconX1, iconMidY - 2, iconX1 + 1, iconMidY + 3, GREEN_RULER_COLOR);
        gui.text(this.font, Component.translatable("screen.multishot_plus.block_legend"), iconX1 + 5, legendY, 0xCC7EE081, false);

        double sinHalf = Math.sin(halfRad);
        String w5 = formatBlocks(2.0 * 5.0 * sinHalf);
        String w10 = formatBlocks(2.0 * 10.0 * sinHalf);
        String w15 = formatBlocks(2.0 * 15.0 * sinHalf);
        gui.text(
                this.font,
                Component.translatable("screen.multishot_plus.spread_widths", w5, w10, w15),
                left + 8,
                bottom - 12,
                0xFFD4DEE8,
                false
        );
    }

    private void drawVanillaCrossbow(GuiGraphicsExtractor gui, float cx, float cy) {
        Matrix3x2fStack pose = gui.pose();
        pose.pushMatrix();
        pose.translate(cx, cy);
        pose.rotate((float) Math.toRadians(45.0));
        pose.scale(2.0f, 2.0f);
        gui.blit(RenderPipelines.GUI_TEXTURED, VANILLA_CROSSBOW_ARROW_TEX, -8, -8, 0.0f, 0.0f, 16, 16, 16, 16);
        pose.popMatrix();
    }

    private void drawFilledCone(GuiGraphicsExtractor gui, float ox, float oy, float radius, float halfRad, int color) {
        int maxDy = Math.round(radius * (float) Math.cos(halfRad));
        float tanHalf = (float) Math.tan(halfRad);
        for (int dy = 1; dy <= maxDy; dy++) {
            float halfSpan = dy * tanHalf;
            int y = Math.round(oy) - dy;
            gui.fill(Math.round(ox - halfSpan), y, Math.round(ox + halfSpan) + 1, y + 1, color);
        }
        int topEdge = Math.round(oy - radius);
        for (int y = topEdge; y < Math.round(oy) - maxDy; y++) {
            float dy = oy - y;
            if (dy <= radius && dy >= 0) {
                float halfSpan = (float) Math.sqrt(Math.max(0.0f, radius * radius - dy * dy));
                gui.fill(Math.round(ox - halfSpan), y, Math.round(ox + halfSpan) + 1, y + 1, color);
            }
        }
    }

    private void drawSmoothArc(GuiGraphicsExtractor gui, float ox, float oy, float radius, float startDeg, float endDeg, int color) {
        int segs = Math.max(16, Math.round(Math.abs(endDeg - startDeg) * Math.max(1.0f, radius / 45.0f)));
        float stepDeg = (endDeg - startDeg) / segs;
        float prevX = ox + (float) Math.sin(Math.toRadians(startDeg)) * radius;
        float prevY = oy - (float) Math.cos(Math.toRadians(startDeg)) * radius;
        for (int i = 1; i <= segs; i++) {
            float rad = (float) Math.toRadians(startDeg + stepDeg * i);
            float px = ox + (float) Math.sin(rad) * radius;
            float py = oy - (float) Math.cos(rad) * radius;
            drawLine(gui, prevX, prevY, px, py, color);
            prevX = px;
            prevY = py;
        }
    }

    private void drawLine(GuiGraphicsExtractor gui, float x0f, float y0f, float x1f, float y1f, int color) {
        int x0 = Math.round(x0f);
        int y0 = Math.round(y0f);
        int x1 = Math.round(x1f);
        int y1 = Math.round(y1f);

        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx - dy;

        while (true) {
            gui.fill(x0, y0, x0 + 1, y0 + 1, color);
            if (x0 == x1 && y0 == y1) {
                break;
            }
            int e2 = 2 * err;
            if (e2 > -dy) {
                err -= dy;
                x0 += sx;
            }
            if (e2 < dx) {
                err += dx;
                y0 += sy;
            }
        }
    }

    private void drawDashedLine(GuiGraphicsExtractor gui, float x0, float y0, float x1, float y1, int color) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 1.0f) {
            return;
        }
        float ux = dx / len;
        float uy = dy / len;
        float dash = 5.0f;
        float gap = 5.0f;
        for (float d = 0.0f; d < len; d += dash + gap) {
            float dEnd = Math.min(len, d + dash);
            drawLine(gui, x0 + ux * d, y0 + uy * d, x0 + ux * dEnd, y0 + uy * dEnd, color);
        }
    }

    private static String formatAngle(float angle) {
        if (Math.abs(angle - Math.round(angle)) < 0.05f) {
            return String.valueOf(Math.round(angle));
        }
        return String.format(Locale.ROOT, "%.1f", angle);
    }

    private static String formatSeconds(float sec) {
        return String.format(Locale.ROOT, "%.2f", sec);
    }

    private static String formatBlocks(double blocks) {
        return String.format(Locale.ROOT, "%.1f", blocks);
    }

    private final class TensionLevelSlider extends AbstractSliderButton {
        private boolean snapping = false;

        TensionLevelSlider(int x, int y, int width, int height, TensionLevel currentLevel) {
            super(x, y, width, height, Component.empty(), currentLevel.sliderIndex() / 2.0);
            updateMessage();
        }

        void setLevel(TensionLevel level) {
            this.snapping = true;
            try {
                this.setValue(level.sliderIndex() / 2.0);
            } finally {
                this.snapping = false;
            }
        }

        private TensionLevel valueToLevel() {
            int idx = (int) Math.round(this.value * 2.0);
            return TensionLevel.fromSliderIndex(idx);
        }

        @Override
        protected void updateMessage() {
            TensionLevel level = valueToLevel();
            this.setMessage(Component.translatable("screen.multishot_plus.slider_label", level.roman(), level.spreadAngle()));
        }

        @Override
        protected void applyValue() {
            TensionLevel level = valueToLevel();
            MultishotPlusConfigScreen.this.pendingLevel = level;
            if (!this.snapping) {
                double snapped = level.sliderIndex() / 2.0;
                if (Math.abs(this.value - snapped) > 0.0001) {
                    this.value = snapped;
                }
            }
            updateButtonStates();
        }
    }
}
