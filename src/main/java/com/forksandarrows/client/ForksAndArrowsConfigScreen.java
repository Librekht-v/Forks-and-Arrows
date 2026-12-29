package com.forksandarrows.client;

import com.forksandarrows.config.ForksAndArrowsConfig;
import com.forksandarrows.sound.ModSounds;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;

import java.util.Locale;

public class ForksAndArrowsConfigScreen extends Screen {
    private static final double ARROW_ANIM_DURATION_SEC = 0.85;
    private static final double FIREWORK_FLIGHT_SEC = 0.62;
    private static final double FIREWORK_BURST_SEC = 0.72;
    private static final float MAX_PREVIEW_BLOCKS = 15.0f;
    private static final float MOB_HITBOX_BLOCKS = 0.6f;

    private static final Identifier VANILLA_CROSSBOW_ARROW_TEX =
            Identifier.withDefaultNamespace("textures/item/crossbow_arrow.png");
    private static final Identifier VANILLA_CROSSBOW_FIREWORK_TEX =
            Identifier.withDefaultNamespace("textures/item/crossbow_firework.png");

    private static final int[] FIREWORK_COLORS = new int[]{
            0xFFFF5E5B, // coral red
            0xFFFFD166, // warm gold
            0xFF56CFE1, // cyan
            0xFFC77DFF, // violet
            0xFF80ED99  // mint green
    };

    private final Screen parent;
    private final ForksAndArrowsConfig config;

    private float pendingAngle;
    private long appliedFlashUntilNs = -1L;

    private SpreadAngleSlider angleSlider;
    private Button previewModeButton;
    private Button applyButton;
    private Button resetButton;

    private boolean fireworkPreview = false;
    private long animStartNs = -1L;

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

    public ForksAndArrowsConfigScreen(Screen parent) {
        super(Component.translatable("screen.forks_and_arrows.title"));
        this.parent = parent;
        this.config = ForksAndArrowsConfig.get();
        this.pendingAngle = ForksAndArrowsConfig.clamp(this.config.multishotSpreadAngle);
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
        this.controlsWidth = Math.max(150, Math.min(240, rightRight - rightLeft));
        this.controlsCenterX = rightLeft + (rightRight - rightLeft) / 2;
        int widgetX = this.controlsCenterX - this.controlsWidth / 2;

        int totalControlsHeight = 216;
        int startY = this.previewTop + Math.max(28, (this.previewBottom - this.previewTop - totalControlsHeight) / 2 + 12);

        this.sliderTopY = startY;
        this.angleSlider = new SpreadAngleSlider(
                widgetX,
                startY,
                this.controlsWidth,
                20,
                this.pendingAngle
        );
        this.addRenderableWidget(this.angleSlider);
        this.sliderBottomY = startY + 20;

        int btnY = startY + 54;
        this.previewModeButton = Button.builder(
                        getPreviewModeLabel(),
                        button -> {
                            this.fireworkPreview = !this.fireworkPreview;
                            button.setMessage(getPreviewModeLabel());
                            triggerAnimation();
                        })
                .bounds(widgetX, btnY, this.controlsWidth, 20)
                .build();
        this.addRenderableWidget(this.previewModeButton);

        btnY += 26;
        this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.forks_and_arrows.play_animation"),
                        button -> triggerAnimation())
                .bounds(widgetX, btnY, this.controlsWidth, 20)
                .build());

        btnY += 32;
        this.applyButton = Button.builder(
                        Component.translatable("screen.forks_and_arrows.apply"),
                        button -> applyPendingChanges())
                .bounds(widgetX, btnY, this.controlsWidth, 20)
                .build();
        this.addRenderableWidget(this.applyButton);

        btnY += 26;
        this.resetButton = Button.builder(
                        Component.translatable("screen.forks_and_arrows.reset_vanilla"),
                        button -> {
                            this.pendingAngle = ForksAndArrowsConfig.DEFAULT_MULTISHOT_SPREAD_ANGLE;
                            this.angleSlider.setAngle(this.pendingAngle);
                            updateButtonStates();
                        })
                .bounds(widgetX, btnY, this.controlsWidth, 20)
                .build();
        this.addRenderableWidget(this.resetButton);

        btnY += 32;
        this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.forks_and_arrows.close"),
                        button -> onClose())
                .bounds(widgetX, btnY, this.controlsWidth, 20)
                .build());

        updateButtonStates();
    }

    private void applyPendingChanges() {
        this.config.multishotSpreadAngle = ForksAndArrowsConfig.clamp(this.pendingAngle);
        ForksAndArrowsConfig.save();
        this.appliedFlashUntilNs = System.nanoTime() + 2_200_000_000L;
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play(
                    SimpleSoundInstance.forUI(ModSounds.forSpreadAngle(this.config.multishotSpreadAngle), 1.0f)
            );
        }
        updateButtonStates();
    }

    private boolean hasUnappliedChanges() {
        return Math.abs(this.pendingAngle - this.config.multishotSpreadAngle) >= 0.05f;
    }

    private Component getPreviewModeLabel() {
        return Component.translatable(
                this.fireworkPreview
                        ? "screen.forks_and_arrows.preview_fireworks"
                        : "screen.forks_and_arrows.preview_arrows"
        );
    }

    private void updateButtonStates() {
        if (this.applyButton != null) {
            this.applyButton.active = hasUnappliedChanges();
        }
        if (this.resetButton != null) {
            boolean isVanilla = Math.abs(this.pendingAngle - ForksAndArrowsConfig.DEFAULT_MULTISHOT_SPREAD_ANGLE) < 0.05f;
            this.resetButton.active = !isVanilla;
        }
    }

    private void triggerAnimation() {
        this.animStartNs = System.nanoTime();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        if (event.button() == 0
                && event.x() >= this.previewLeft
                && event.x() <= this.previewRight
                && event.y() >= this.previewTop
                && event.y() <= this.previewBottom) {
            triggerAnimation();
            return true;
        }
        return false;
    }

    @Override
    public void onClose() {
        // Deliberately do NOT save unapplied pendingAngle changes on Esc / Close.
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gui, int mouseX, int mouseY, float partialTick) {
        gui.centeredText(this.font, this.title, this.width / 2, 12, 0xFFFFFFFF);
        gui.centeredText(this.font, Component.translatable("screen.forks_and_arrows.subtitle"), this.width / 2, 24, 0xFFAAAAAA);

        gui.fill(this.dividerX, this.previewTop, this.dividerX + 1, this.previewBottom, 0x66FFFFFF);

        renderPreviewCanvas(gui);
        renderControlsReadouts(gui);

        super.extractRenderState(gui, mouseX, mouseY, partialTick);
    }

    private void renderControlsReadouts(GuiGraphicsExtractor gui) {
        float penalty = ForksAndArrowsConfig.computeReloadPenaltySeconds(this.pendingAngle);
        float base = ForksAndArrowsConfig.BASE_CROSSBOW_RELOAD_SECONDS;
        float total = base + penalty;
        float qc3 = Math.max(0.0f, base - 0.75f) + penalty;

        // Reload time line right ABOVE the slider: white base + RED penalty
        String baseStr = Component.translatable("screen.forks_and_arrows.reload_base", formatSeconds(base)).getString();
        String penaltyStr = penalty > 0.0005f
                ? Component.translatable("screen.forks_and_arrows.reload_penalty", formatPenalty(penalty)).getString()
                : "";
        int baseW = this.font.width(baseStr);
        int penaltyW = this.font.width(penaltyStr);
        int lineX = this.controlsCenterX - (baseW + penaltyW) / 2;
        int lineY = this.sliderTopY - 26;
        gui.text(this.font, baseStr, lineX, lineY, 0xFFFFFFFF, true);
        if (!penaltyStr.isEmpty()) {
            gui.text(this.font, penaltyStr, lineX + baseW, lineY, 0xFFFF5555, true);
        }

        // Sub-line with total reload and Quick Charge III additive result
        Component subLine = penalty > 0.0005f
                ? Component.translatable("screen.forks_and_arrows.reload_total", formatSeconds(total), formatSeconds(qc3))
                : Component.translatable("screen.forks_and_arrows.reload_vanilla");
        gui.centeredText(this.font, subLine, this.controlsCenterX, this.sliderTopY - 13, 0xFFB8C2CC);

        // Offset readout below slider
        float half = this.pendingAngle / 2.0f;
        String negStr = half < 0.05f ? "0°" : ("−" + formatAngle(half) + "°");
        String posStr = half < 0.05f ? "0°" : ("+" + formatAngle(half) + "°");
        Component readout = Component.translatable("screen.forks_and_arrows.angles_readout", negStr, posStr);
        gui.centeredText(this.font, readout, this.controlsCenterX, this.sliderBottomY + 7, 0xFFDDDDDD);

        // Dirty / Applied / Saved status line
        int statusY = this.sliderBottomY + 20;
        if (hasUnappliedChanges()) {
            gui.centeredText(
                    this.font,
                    Component.translatable("screen.forks_and_arrows.status_dirty"),
                    this.controlsCenterX,
                    statusY,
                    0xFFFFC145
            );
        } else if (System.nanoTime() < this.appliedFlashUntilNs) {
            gui.centeredText(
                    this.font,
                    Component.translatable("screen.forks_and_arrows.status_applied"),
                    this.controlsCenterX,
                    statusY,
                    0xFF7EE081
            );
        } else {
            gui.centeredText(
                    this.font,
                    Component.translatable("screen.forks_and_arrows.status_saved", formatAngle(this.config.multishotSpreadAngle)),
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
        gui.outline(left, top, w, h, 0xAA6A7A8C);

        gui.enableScissor(left + 1, top + 1, right - 1, bottom - 1);

        float cx = left + w * 0.5f;
        float crossbowY = bottom - 30.0f;
        float originY = crossbowY - 14.0f;

        // 1:1 block scale covering 0..15 blocks vertically inside the preview panel
        float maxVerticalLen = Math.max(80.0f, originY - (top + 30.0f));
        float maxHorizontalLen = (w * 0.5f - 46.0f) / (float) Math.sin(Math.toRadians(18.0));
        float coneLen = Math.min(maxVerticalLen, maxHorizontalLen);
        float pxPerBlock = coneLen / MAX_PREVIEW_BLOCKS;

        float fullAngle = this.pendingAngle;
        float halfAngle = fullAngle * 0.5f;
        float halfRad = (float) Math.toRadians(halfAngle);

        // Distance arcs clearly labeled in blocks (5, 10, 15 blocks)
        int[] blockMarks = new int[]{5, 10, 15};
        for (int blocks : blockMarks) {
            float r = blocks * pxPerBlock;
            int arcColor = blocks == 15 ? 0x44FFFFFF : 0x33FFFFFF;
            drawArc(gui, cx, originY, r, -18.0f, 18.0f, arcColor, 1.0f);

            // Label right beside the arc endpoint so each ring is unmistakable
            float labelRad = (float) Math.toRadians(18.0);
            int lx = Math.round(cx + (float) Math.sin(labelRad) * r) + 4;
            int ly = Math.round(originY - (float) Math.cos(labelRad) * r) - 4;
            Component markText = Component.translatable("screen.forks_and_arrows.distance_unit", blocks);
            gui.text(this.font, markText, lx, ly, 0xFFB5C4D4, false);

            // Subtle 0.6-block mob hitbox width marker on 5 and 10 block arcs
            if (blocks == 5 || blocks == 10) {
                float halfHitboxPx = (MOB_HITBOX_BLOCKS * 0.5f) * pxPerBlock;
                int hy = Math.round(originY - r);
                int hx0 = Math.round(cx - halfHitboxPx);
                int hx1 = Math.max(hx0 + 2, Math.round(cx + halfHitboxPx));
                gui.fill(hx0, hy - 1, hx1, hy + 1, 0xCC7EE081);
                gui.fill(hx0, hy - 3, hx0 + 1, hy + 3, 0xCC7EE081);
                gui.fill(hx1 - 1, hy - 3, hx1, hy + 3, 0xCC7EE081);
            }
        }

        // Translucent filled cone wedge
        int fillColor = this.fireworkPreview ? 0x33FFB703 : 0x304CC9F0;
        int rayColor = this.fireworkPreview ? 0xEEFFB703 : 0xEE4CC9F0;
        int centerColor = 0x77FFFFFF;

        if (halfAngle > 0.2f) {
            drawFilledCone(gui, cx, originY, coneLen, halfRad, fillColor);
        }

        // Center dashed reference line
        drawDashedRay(gui, cx, originY, 0.0f, coneLen, centerColor);

        // Left & right cone boundary rays + outer arc + inner angle arc
        if (halfAngle > 0.2f) {
            drawRay(gui, cx, originY, -halfRad, coneLen, 1.6f, rayColor);
            drawRay(gui, cx, originY, halfRad, coneLen, 1.6f, rayColor);
            drawArc(gui, cx, originY, coneLen, -halfAngle, halfAngle, rayColor, 1.6f);

            float angleArcR = Math.min(44.0f, coneLen * 0.26f);
            drawArc(gui, cx, originY, angleArcR, -halfAngle, halfAngle, 0xEEFFFFFF, 1.2f);
        } else {
            drawRay(gui, cx, originY, 0.0f, coneLen, 1.8f, rayColor);
        }

        // Live degree label inside the cone
        String angleLabel = formatAngle(fullAngle) + "°";
        int labelY = Math.round(originY - Math.min(54.0f, coneLen * 0.34f));
        int labelW = this.font.width(angleLabel);
        gui.fill(Math.round(cx - labelW * 0.5f - 4), labelY - 2, Math.round(cx + labelW * 0.5f + 4), labelY + 10, 0xBB0B0F14);
        gui.centeredText(this.font, angleLabel, Math.round(cx), labelY, 0xFFFFFFFF);

        // Active shooting animation
        renderShotAnimation(gui, cx, originY, coneLen, halfRad);

        // Original vanilla Minecraft crossbow texture pointing straight up
        drawVanillaCrossbow(gui, cx, crossbowY);

        gui.disableScissor();

        // Top-left hint & bottom-left exact spread width readout in blocks
        gui.text(this.font, Component.translatable("screen.forks_and_arrows.preview_hint"), left + 8, top + 6, 0x99CCCCCC, false);
        gui.text(this.font, Component.translatable("screen.forks_and_arrows.hitbox_note"), left + 8, bottom - 22, 0xCC7EE081, false);

        double sinHalf = Math.sin(halfRad);
        String w5 = formatBlocks(2.0 * 5.0 * sinHalf);
        String w10 = formatBlocks(2.0 * 10.0 * sinHalf);
        String w15 = formatBlocks(2.0 * 15.0 * sinHalf);
        gui.text(
                this.font,
                Component.translatable("screen.forks_and_arrows.spread_widths", w5, w10, w15),
                left + 8,
                bottom - 12,
                0xFFD4DEE8,
                false
        );
    }

    private void drawVanillaCrossbow(GuiGraphicsExtractor gui, float cx, float cy) {
        Identifier tex = this.fireworkPreview ? VANILLA_CROSSBOW_FIREWORK_TEX : VANILLA_CROSSBOW_ARROW_TEX;
        Matrix3x2fStack pose = gui.pose();
        pose.pushMatrix();
        pose.translate(cx, cy);
        // Vanilla item sprite aims top-left (-135 deg); rotate +45 deg CW so it aims straight UP.
        pose.rotate((float) Math.toRadians(45.0));
        pose.scale(2.0f, 2.0f);
        gui.blit(RenderPipelines.GUI_TEXTURED, tex, -8, -8, 0.0f, 0.0f, 16, 16, 16, 16);
        pose.popMatrix();
    }

    private void renderShotAnimation(GuiGraphicsExtractor gui, float cx, float originY, float coneLen, float halfRad) {
        if (this.animStartNs < 0L) {
            return;
        }
        double elapsed = (System.nanoTime() - this.animStartNs) / 1_000_000_000.0;
        float[] angles = new float[]{-halfRad, 0.0f, halfRad};

        if (!this.fireworkPreview) {
            if (elapsed > ARROW_ANIM_DURATION_SEC) {
                this.animStartNs = -1L;
                return;
            }
            float t = (float) (elapsed / ARROW_ANIM_DURATION_SEC);
            float eased = 1.0f - (float) Math.pow(1.0 - t, 2.2);
            float dist = eased * (coneLen + 6.0f);
            float fade = t > 0.75f ? (1.0f - (t - 0.75f) / 0.25f) : 1.0f;

            for (float angle : angles) {
                drawArrowProjectile(gui, cx, originY, angle, dist, fade);
            }
        } else {
            double totalDur = FIREWORK_FLIGHT_SEC + FIREWORK_BURST_SEC;
            if (elapsed > totalDur) {
                this.animStartNs = -1L;
                return;
            }
            if (elapsed < FIREWORK_FLIGHT_SEC) {
                float t = (float) (elapsed / FIREWORK_FLIGHT_SEC);
                float dist = t * coneLen;
                for (int i = 0; i < angles.length; i++) {
                    drawFireworkRocket(gui, cx, originY, angles[i], dist, FIREWORK_COLORS[i % FIREWORK_COLORS.length]);
                }
            } else {
                float bt = (float) ((elapsed - FIREWORK_FLIGHT_SEC) / FIREWORK_BURST_SEC);
                for (int i = 0; i < angles.length; i++) {
                    float bx = cx + (float) Math.sin(angles[i]) * coneLen;
                    float by = originY - (float) Math.cos(angles[i]) * coneLen;
                    drawFireworkBurst(gui, bx, by, bt, i);
                }
            }
        }
    }

    private void drawArrowProjectile(GuiGraphicsExtractor gui, float ox, float oy, float angleRad, float dist, float alphaFactor) {
        float px = ox + (float) Math.sin(angleRad) * dist;
        float py = oy - (float) Math.cos(angleRad) * dist;

        float trailLen = Math.min(28.0f, dist);
        int trailAlpha = Math.round(130 * alphaFactor);
        int trailColor = (trailAlpha << 24) | 0x4CC9F0;
        drawSegmentFrom(gui, ox, oy, angleRad, dist - trailLen, dist, 1.4f, trailColor);

        Matrix3x2fStack pose = gui.pose();
        pose.pushMatrix();
        pose.translate(px, py);
        pose.rotate(angleRad);

        int a = Math.round(255 * alphaFactor);
        int shaftColor = (a << 24) | 0x9E7342;
        int tipColor = (a << 24) | 0xE6EEF5;
        int fletchColor = (a << 24) | 0xF5F5F5;

        gui.fill(-1, -4, 1, 10, shaftColor);
        gui.fill(-2, -6, 2, -3, tipColor);
        gui.fill(-1, -9, 1, -6, tipColor);
        gui.fill(-3, 7, -1, 11, fletchColor);
        gui.fill(1, 7, 3, 11, fletchColor);

        pose.popMatrix();
    }

    private void drawFireworkRocket(GuiGraphicsExtractor gui, float ox, float oy, float angleRad, float dist, int colorRgb) {
        float px = ox + (float) Math.sin(angleRad) * dist;
        float py = oy - (float) Math.cos(angleRad) * dist;

        float trailLen = Math.min(34.0f, dist);
        drawSegmentFrom(gui, ox, oy, angleRad, dist - trailLen, dist, 1.8f, (colorRgb & 0x00FFFFFF) | 0x66000000);
        for (int s = 0; s < 5; s++) {
            float sd = dist - 6.0f - s * 6.0f;
            if (sd < 0) continue;
            float sx = ox + (float) Math.sin(angleRad) * sd;
            float sy = oy - (float) Math.cos(angleRad) * sd;
            gui.fill(Math.round(sx) - 1, Math.round(sy) - 1, Math.round(sx) + 1, Math.round(sy) + 1, 0xCCFFF3B0);
        }

        Matrix3x2fStack pose = gui.pose();
        pose.pushMatrix();
        pose.translate(px, py);
        pose.rotate(angleRad);

        gui.fill(-2, -4, 2, 6, 0xFFF2E9DC);
        gui.fill(-2, -2, 2, 2, colorRgb | 0xFF000000);
        gui.fill(-2, -6, 2, -4, 0xFFE63946);
        gui.fill(-1, -8, 1, -6, 0xFFE63946);

        pose.popMatrix();
    }

    private void drawFireworkBurst(GuiGraphicsExtractor gui, float bx, float by, float bt, int seed) {
        float eased = 1.0f - (float) Math.pow(1.0 - bt, 2.4);
        float maxRadius = 24.0f;
        int sparks = 14;
        int alpha = Math.max(0, Math.min(255, Math.round(255 * (1.0f - bt * bt))));
        int primary = (FIREWORK_COLORS[seed % FIREWORK_COLORS.length] & 0x00FFFFFF) | (alpha << 24);
        int secondary = (FIREWORK_COLORS[(seed + 2) % FIREWORK_COLORS.length] & 0x00FFFFFF) | (alpha << 24);

        for (int i = 0; i < sparks; i++) {
            double ang = (Math.PI * 2.0 * i) / sparks + seed * 0.4;
            float r = maxRadius * eased * (i % 2 == 0 ? 1.0f : 0.62f);
            float sx = bx + (float) Math.cos(ang) * r;
            float sy = by + (float) Math.sin(ang) * r + bt * bt * 6.0f;
            int size = i % 2 == 0 ? 2 : 1;
            int col = i % 2 == 0 ? primary : secondary;
            gui.fill(Math.round(sx) - size, Math.round(sy) - size, Math.round(sx) + size, Math.round(sy) + size, col);
        }
    }

    private void drawFilledCone(GuiGraphicsExtractor gui, float ox, float oy, float radius, float halfRad, int color) {
        int maxDy = Math.round(radius * (float) Math.cos(halfRad));
        float tanHalf = (float) Math.tan(halfRad);
        for (int dy = 1; dy <= maxDy; dy++) {
            float halfSpan = dy * tanHalf;
            int y = Math.round(oy) - dy;
            gui.fill(Math.round(ox - halfSpan), y, Math.round(ox + halfSpan), y + 1, color);
        }
        int topEdge = Math.round(oy - radius);
        for (int y = topEdge; y < Math.round(oy) - maxDy; y++) {
            float dy = oy - y;
            if (dy <= radius && dy >= 0) {
                float halfSpan = (float) Math.sqrt(Math.max(0.0f, radius * radius - dy * dy));
                gui.fill(Math.round(ox - halfSpan), y, Math.round(ox + halfSpan), y + 1, color);
            }
        }
    }

    private void drawRay(GuiGraphicsExtractor gui, float ox, float oy, float angleRad, float length, float thickness, int color) {
        drawSegmentFrom(gui, ox, oy, angleRad, 0.0f, length, thickness, color);
    }

    private void drawSegmentFrom(GuiGraphicsExtractor gui, float ox, float oy, float angleRad, float startDist, float endDist, float thickness, int color) {
        if (endDist <= startDist) {
            return;
        }
        Matrix3x2fStack pose = gui.pose();
        pose.pushMatrix();
        pose.translate(ox, oy);
        pose.rotate(angleRad);
        float halfT = Math.max(0.5f, thickness * 0.5f);
        gui.fill(
                Math.round(-halfT),
                Math.round(-endDist),
                Math.round(Math.max(1.0f, halfT)),
                Math.round(-startDist),
                color
        );
        pose.popMatrix();
    }

    private void drawDashedRay(GuiGraphicsExtractor gui, float ox, float oy, float angleRad, float length, int color) {
        float dash = 6.0f;
        float gap = 5.0f;
        for (float d = 4.0f; d < length; d += dash + gap) {
            drawSegmentFrom(gui, ox, oy, angleRad, d, Math.min(length, d + dash), 1.0f, color);
        }
    }

    private void drawArc(GuiGraphicsExtractor gui, float ox, float oy, float radius, float startDeg, float endDeg, int color, float thickness) {
        int segs = Math.max(12, Math.round(Math.abs(endDeg - startDeg) * 1.1f));
        float stepDeg = (endDeg - startDeg) / segs;
        for (int i = 0; i <= segs; i++) {
            float rad = (float) Math.toRadians(startDeg + stepDeg * i);
            float px = ox + (float) Math.sin(rad) * radius;
            float py = oy - (float) Math.cos(rad) * radius;
            int r = Math.max(0, Math.round(thickness * 0.5f));
            if (r == 0) {
                gui.fill(Math.round(px), Math.round(py), Math.round(px) + 1, Math.round(py) + 1, color);
            } else {
                gui.fill(Math.round(px) - r, Math.round(py) - r, Math.round(px) + r, Math.round(py) + r, color);
            }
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

    private static String formatPenalty(float sec) {
        float scaled = sec * 100.0f;
        if (Math.abs(scaled - Math.round(scaled)) < 0.05f) {
            return String.format(Locale.ROOT, "%.2f", sec);
        }
        return String.format(Locale.ROOT, "%.3f", sec);
    }

    private static String formatBlocks(double blocks) {
        return String.format(Locale.ROOT, "%.1f", blocks);
    }

    private final class SpreadAngleSlider extends AbstractSliderButton {
        SpreadAngleSlider(int x, int y, int width, int height, float currentAngle) {
            super(x, y, width, height, Component.empty(), angleToValue(currentAngle));
            updateMessage();
        }

        void setAngle(float angle) {
            this.setValue(angleToValue(angle));
        }

        private float valueToAngle() {
            float raw = ForksAndArrowsConfig.MIN_MULTISHOT_SPREAD_ANGLE
                    + (float) this.value * (ForksAndArrowsConfig.MAX_MULTISHOT_SPREAD_ANGLE - ForksAndArrowsConfig.MIN_MULTISHOT_SPREAD_ANGLE);
            return Math.round(raw);
        }

        private static double angleToValue(float angle) {
            float clamped = ForksAndArrowsConfig.clamp(angle);
            return (clamped - ForksAndArrowsConfig.MIN_MULTISHOT_SPREAD_ANGLE)
                    / (ForksAndArrowsConfig.MAX_MULTISHOT_SPREAD_ANGLE - ForksAndArrowsConfig.MIN_MULTISHOT_SPREAD_ANGLE);
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Component.translatable("screen.forks_and_arrows.spread_angle", formatAngle(valueToAngle())));
        }

        @Override
        protected void applyValue() {
            ForksAndArrowsConfigScreen.this.pendingAngle = valueToAngle();
            updateButtonStates();
        }
    }
}
