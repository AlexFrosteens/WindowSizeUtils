package com.windowsizeutils.gui;

import com.windowsizeutils.WindowSizeConfig;
import com.windowsizeutils.WindowSizeManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

public class WindowSizeConfigScreen extends Screen {
    private static final int CONTENT_WIDTH = 294;
    private static final int COLOR_WHITE = 0xFFFFFFFF;
    private static final int COLOR_INFO = 0xFFCCCCCC;
    private static final int COLOR_LABEL = 0xFFE0E0E0;
    private static final int COLOR_SUCCESS = 0xFF80FF80;
    private static final int COLOR_WARNING = 0xFFFFCC66;
    private static final int COLOR_ERROR = 0xFFFF6666;

    private final @Nullable Screen parent;

    private String ratioWText;
    private String ratioHText;
    private String widthText;
    private String heightText;
    private @Nullable Component statusMessage;
    private int statusColor = COLOR_INFO;

    private EditBox ratioWBox;
    private EditBox ratioHBox;
    private EditBox widthBox;
    private EditBox heightBox;
    private Button lockRatioButton;
    private Button startupApplyButton;

    private int sectionRatioY;
    private int ratioRowY;
    private int ratioColonX;
    private int sectionSizeY;
    private int sizeRowY;
    private int sizeTimesX;
    private int statusY;

    public WindowSizeConfigScreen(@Nullable Screen parent) {
        super(Component.translatable("windowsizeutils.screen.title"));
        this.parent = parent;
        WindowSizeConfig config = WindowSizeConfig.get();
        this.ratioWText = String.valueOf(config.aspectRatioWidth);
        this.ratioHText = String.valueOf(config.aspectRatioHeight);
        this.widthText = String.valueOf(config.targetWidth);
        this.heightText = String.valueOf(config.targetHeight);
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int left = centerX - CONTENT_WIDTH / 2;
        int top = Math.max(32, (this.height - 178) / 2);

        this.sectionRatioY = top;
        this.ratioRowY = top + 12;
        int ratioPresetY = top + 36;

        this.sectionSizeY = top + 64;
        this.sizeRowY = top + 76;
        int sizePresetY = top + 100;

        int startupY = top + 126;
        this.statusY = top + 154;

        // Aspect ratio row: [Lock toggle 104] 6 [W 48] [10 :] [H 48] 6 [Apply 72] = 294
        int x = left;
        this.lockRatioButton = Button.builder(getLockRatioLabel(), button -> onToggleRatioLock())
                .bounds(x, this.ratioRowY, 104, 20)
                .build();
        this.addRenderableWidget(this.lockRatioButton);
        x += 104 + 6;

        this.ratioWBox = createNumericBox(x, this.ratioRowY, 48, 20, 4,
                Component.translatable("windowsizeutils.label.width"),
                this.ratioWText, value -> this.ratioWText = value);
        this.addRenderableWidget(this.ratioWBox);
        x += 48;

        this.ratioColonX = x + 5;
        x += 10;

        this.ratioHBox = createNumericBox(x, this.ratioRowY, 48, 20, 4,
                Component.translatable("windowsizeutils.label.height"),
                this.ratioHText, value -> this.ratioHText = value);
        this.addRenderableWidget(this.ratioHBox);
        x += 48 + 6;

        this.addRenderableWidget(Button.builder(
                        Component.translatable("windowsizeutils.button.apply_ratio"),
                        button -> onApplyRatio())
                .bounds(x, this.ratioRowY, 72, 20)
                .build());

        // Aspect ratio presets: 44 + 4 + 44 + 4 + 44 + 4 + 44 + 4 + 44 + 4 + 54 = 294
        int px = left;
        px = addRatioPresetButton(px, ratioPresetY, 44, "16:9", 16, 9);
        px = addRatioPresetButton(px, ratioPresetY, 44, "16:10", 16, 10);
        px = addRatioPresetButton(px, ratioPresetY, 44, "4:3", 4, 3);
        px = addRatioPresetButton(px, ratioPresetY, 44, "21:9", 21, 9);
        px = addRatioPresetButton(px, ratioPresetY, 44, "1:1", 1, 1);
        this.addRenderableWidget(Button.builder(
                        Component.translatable("windowsizeutils.button.current_ratio"),
                        button -> onUseCurrentRatio())
                .bounds(px, ratioPresetY, 54, 20)
                .build());

        // Window size row: [W 58] [12 ×] [H 58] 6 [Apply 76] 6 [Read Current 78] = 294
        int sx = left;
        this.widthBox = createNumericBox(sx, this.sizeRowY, 58, 20, 5,
                Component.translatable("windowsizeutils.label.width"),
                this.widthText, value -> this.widthText = value);
        this.addRenderableWidget(this.widthBox);
        sx += 58;

        this.sizeTimesX = sx + 6;
        sx += 12;

        this.heightBox = createNumericBox(sx, this.sizeRowY, 58, 20, 5,
                Component.translatable("windowsizeutils.label.height"),
                this.heightText, value -> this.heightText = value);
        this.addRenderableWidget(this.heightBox);
        sx += 58 + 6;

        this.addRenderableWidget(Button.builder(
                        Component.translatable("windowsizeutils.button.apply_size"),
                        button -> onApplySize())
                .bounds(sx, this.sizeRowY, 76, 20)
                .build());
        sx += 76 + 6;

        this.addRenderableWidget(Button.builder(
                        Component.translatable("windowsizeutils.button.read_current"),
                        button -> onReadCurrentSize())
                .bounds(sx, this.sizeRowY, 78, 20)
                .build());

        // Window size presets: 58 + 4 + 58 + 4 + 58 + 4 + 60 + 4 + 44 = 294
        int spx = left;
        spx = addSizePresetButton(spx, sizePresetY, 58, 854, 480);
        spx = addSizePresetButton(spx, sizePresetY, 58, 1280, 720);
        spx = addSizePresetButton(spx, sizePresetY, 58, 1600, 900);
        spx = addSizePresetButton(spx, sizePresetY, 60, 1920, 1080);
        this.addRenderableWidget(Button.builder(
                        Component.translatable("windowsizeutils.button.center"),
                        button -> onCenterWindow())
                .bounds(spx, sizePresetY, 44, 20)
                .build());

        // Startup auto-apply toggle
        this.startupApplyButton = Button.builder(getStartupApplyLabel(), button -> onToggleStartupApply())
                .bounds(left, startupY, CONTENT_WIDTH, 20)
                .build();
        this.addRenderableWidget(this.startupApplyButton);

        // Done button
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(centerX - 80, this.height - 24, 160, 20)
                .build());
    }

    private EditBox createNumericBox(int x, int y, int width, int height, int maxLength,
                                     Component narration, String initialValue, Consumer<String> onValidChange) {
        EditBox box = new EditBox(this.font, x, y, width, height, narration);
        box.setMaxLength(maxLength);
        box.setValue(initialValue);
        boolean[] updating = {false};
        box.setResponder(raw -> {
            if (updating[0]) {
                return;
            }
            String digits = filterDigits(raw);
            if (!digits.equals(raw)) {
                updating[0] = true;
                int cursor = box.getCursorPosition();
                int removedBefore = countNonDigits(raw, Math.min(cursor, raw.length()));
                box.setValue(digits);
                box.setCursorPosition(Math.max(0, Math.min(digits.length(), cursor - removedBefore)));
                updating[0] = false;
            }
            onValidChange.accept(digits);
        });
        return box;
    }

    private int addRatioPresetButton(int x, int y, int width, String label, int rw, int rh) {
        this.addRenderableWidget(Button.builder(Component.literal(label), button -> applyRatioPreset(rw, rh))
                .bounds(x, y, width, 20)
                .build());
        return x + width + 4;
    }

    private int addSizePresetButton(int x, int y, int width, int w, int h) {
        this.addRenderableWidget(Button.builder(Component.literal(w + "×" + h), button -> applySizePreset(w, h))
                .bounds(x, y, width, 20)
                .build());
        return x + width + 4;
    }

    private void onToggleRatioLock() {
        WindowSizeConfig config = WindowSizeConfig.get();
        if (config.lockAspectRatio) {
            WindowSizeManager.applyAspectRatioLock(false, config.aspectRatioWidth, config.aspectRatioHeight);
            this.lockRatioButton.setMessage(getLockRatioLabel());
            setStatus(Component.translatable("windowsizeutils.status.ratio_unlocked"), COLOR_INFO);
        } else {
            onApplyRatio();
        }
    }

    private void onApplyRatio() {
        Integer rw = parsePositiveInt(this.ratioWText);
        Integer rh = parsePositiveInt(this.ratioHText);
        if (rw == null || rh == null
                || rw < WindowSizeConfig.MIN_RATIO || rw > WindowSizeConfig.MAX_RATIO
                || rh < WindowSizeConfig.MIN_RATIO || rh > WindowSizeConfig.MAX_RATIO) {
            setStatus(Component.translatable("windowsizeutils.status.ratio_invalid",
                    WindowSizeConfig.MIN_RATIO, WindowSizeConfig.MAX_RATIO), COLOR_ERROR);
            return;
        }

        WindowSizeManager.ApplyResult result = WindowSizeManager.applyAspectRatioLock(true, rw, rh);
        this.lockRatioButton.setMessage(getLockRatioLabel());
        if (result.deferredFullscreen()) {
            setStatus(Component.translatable("windowsizeutils.status.ratio_locked_fullscreen", rw, rh), COLOR_WARNING);
        } else if (result.success()) {
            setStatus(Component.translatable("windowsizeutils.status.ratio_locked", rw, rh), COLOR_SUCCESS);
        }
    }

    private void applyRatioPreset(int rw, int rh) {
        this.ratioWText = String.valueOf(rw);
        this.ratioHText = String.valueOf(rh);
        this.ratioWBox.setValue(this.ratioWText);
        this.ratioHBox.setValue(this.ratioHText);
        onApplyRatio();
    }

    private void onUseCurrentRatio() {
        WindowSizeManager.Dimensions current = WindowSizeManager.getCurrentWindowSize();
        WindowSizeManager.Ratio ratio = WindowSizeManager.simplifyRatio(current.width(), current.height());
        int rw = ratio.width();
        int rh = ratio.height();
        if (rw > WindowSizeConfig.MAX_RATIO || rh > WindowSizeConfig.MAX_RATIO) {
            double scale = Math.max(rw, rh) / (double) WindowSizeConfig.MAX_RATIO;
            rw = Math.max(WindowSizeConfig.MIN_RATIO, (int) Math.round(rw / scale));
            rh = Math.max(WindowSizeConfig.MIN_RATIO, (int) Math.round(rh / scale));
        }
        applyRatioPreset(rw, rh);
    }

    private void onApplySize() {
        Integer w = parsePositiveInt(this.widthText);
        Integer h = parsePositiveInt(this.heightText);
        if (w == null || h == null
                || w < WindowSizeConfig.MIN_WINDOW_WIDTH || w > WindowSizeConfig.MAX_WINDOW_DIMENSION
                || h < WindowSizeConfig.MIN_WINDOW_HEIGHT || h > WindowSizeConfig.MAX_WINDOW_DIMENSION) {
            setStatus(Component.translatable("windowsizeutils.status.size_invalid",
                    WindowSizeConfig.MIN_WINDOW_WIDTH, WindowSizeConfig.MAX_WINDOW_DIMENSION,
                    WindowSizeConfig.MIN_WINDOW_HEIGHT, WindowSizeConfig.MAX_WINDOW_DIMENSION), COLOR_ERROR);
            return;
        }

        WindowSizeManager.ApplyResult result = WindowSizeManager.applyWindowSize(w, h);
        this.lockRatioButton.setMessage(getLockRatioLabel());
        if (result.deferredFullscreen()) {
            setStatus(Component.translatable("windowsizeutils.status.size_applied_fullscreen", w, h), COLOR_WARNING);
        } else if (result.unlockedConflictingRatio()) {
            setStatus(Component.translatable("windowsizeutils.status.size_applied_unlocked", w, h), COLOR_WARNING);
        } else if (result.success()) {
            setStatus(Component.translatable("windowsizeutils.status.size_applied", w, h), COLOR_SUCCESS);
        }
    }

    private void applySizePreset(int w, int h) {
        this.widthText = String.valueOf(w);
        this.heightText = String.valueOf(h);
        this.widthBox.setValue(this.widthText);
        this.heightBox.setValue(this.heightText);
        onApplySize();
    }

    private void onReadCurrentSize() {
        WindowSizeManager.Dimensions current = WindowSizeManager.getCurrentWindowSize();
        this.widthText = String.valueOf(current.width());
        this.heightText = String.valueOf(current.height());
        this.widthBox.setValue(this.widthText);
        this.heightBox.setValue(this.heightText);
        setStatus(Component.translatable("windowsizeutils.status.size_read",
                current.width(), current.height()), COLOR_INFO);
    }

    private void onCenterWindow() {
        if (WindowSizeManager.centerWindow()) {
            setStatus(Component.translatable("windowsizeutils.status.centered"), COLOR_SUCCESS);
        } else {
            setStatus(Component.translatable("windowsizeutils.status.center_fullscreen"), COLOR_WARNING);
        }
    }

    private void onToggleStartupApply() {
        WindowSizeConfig config = WindowSizeConfig.get();
        config.applySizeOnStartup = !config.applySizeOnStartup;
        config.save();
        this.startupApplyButton.setMessage(getStartupApplyLabel());
        setStatus(Component.translatable(config.applySizeOnStartup
                ? "windowsizeutils.status.startup_on"
                : "windowsizeutils.status.startup_off"), COLOR_INFO);
    }

    private Component getLockRatioLabel() {
        return Component.translatable(WindowSizeConfig.get().lockAspectRatio
                ? "windowsizeutils.button.lock_ratio.on"
                : "windowsizeutils.button.lock_ratio.off");
    }

    private Component getStartupApplyLabel() {
        return Component.translatable(WindowSizeConfig.get().applySizeOnStartup
                ? "windowsizeutils.button.startup_apply.on"
                : "windowsizeutils.button.startup_apply.off");
    }

    private void setStatus(Component message, int color) {
        this.statusMessage = message;
        this.statusColor = color;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);

        int centerX = this.width / 2;
        int left = centerX - CONTENT_WIDTH / 2;

        graphics.centeredText(this.font, this.title, centerX, 8, COLOR_WHITE);

        WindowSizeManager.Dimensions current = WindowSizeManager.getCurrentWindowSize();
        Component info;
        if (WindowSizeManager.isFullscreen()) {
            info = Component.translatable("windowsizeutils.info.fullscreen", current.width(), current.height());
        } else {
            WindowSizeManager.Ratio ratio = WindowSizeManager.simplifyRatio(current.width(), current.height());
            info = Component.translatable("windowsizeutils.info.current",
                    current.width(), current.height(), ratio.width(), ratio.height());
        }
        graphics.centeredText(this.font, info, centerX, 20, COLOR_INFO);

        graphics.text(this.font, Component.translatable("windowsizeutils.section.ratio"),
                left, this.sectionRatioY, COLOR_LABEL);
        graphics.centeredText(this.font, ":", this.ratioColonX, this.ratioRowY + 6, COLOR_LABEL);

        graphics.text(this.font, Component.translatable("windowsizeutils.section.size"),
                left, this.sectionSizeY, COLOR_LABEL);
        graphics.centeredText(this.font, "×", this.sizeTimesX, this.sizeRowY + 6, COLOR_LABEL);

        if (this.statusMessage != null) {
            graphics.centeredText(this.font, this.statusMessage, centerX, this.statusY, this.statusColor);
        }
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(this.parent);
    }

    private static String filterDigits(String input) {
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c >= '0' && c <= '9') {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static int countNonDigits(String input, int endExclusive) {
        int count = 0;
        for (int i = 0; i < endExclusive; i++) {
            char c = input.charAt(i);
            if (c < '0' || c > '9') {
                count++;
            }
        }
        return count;
    }

    private static @Nullable Integer parsePositiveInt(String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
