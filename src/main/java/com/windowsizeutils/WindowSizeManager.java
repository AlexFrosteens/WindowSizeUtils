package com.windowsizeutils;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.MemoryStack;

import java.nio.IntBuffer;

public final class WindowSizeManager {
    private static Dimensions pendingWindowSize;

    private WindowSizeManager() {
    }

    public record Dimensions(int width, int height) {
    }

    public record Ratio(int width, int height) {
    }

    public record ApplyResult(boolean success, boolean deferredFullscreen, boolean unlockedConflictingRatio,
                              int appliedWidth, int appliedHeight) {
    }

    public static int gcd(int a, int b) {
        int x = Math.abs(a);
        int y = Math.abs(b);
        while (y != 0) {
            int temp = x % y;
            x = y;
            y = temp;
        }
        return x == 0 ? 1 : x;
    }

    public static Ratio simplifyRatio(int w, int h) {
        if (w <= 0 || h <= 0) {
            return new Ratio(16, 9);
        }
        int divisor = gcd(w, h);
        return new Ratio(w / divisor, h / divisor);
    }

    public static long getWindowHandle(Window window) {
        return window.handle();
    }

    public static boolean isFullscreen() {
        return Minecraft.getInstance().getWindow().isFullscreen();
    }

    public static Dimensions getCurrentWindowSize() {
        Window window = Minecraft.getInstance().getWindow();
        long handle = getWindowHandle(window);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer w = stack.mallocInt(1);
            IntBuffer h = stack.mallocInt(1);
            GLFW.glfwGetWindowSize(handle, w, h);
            return new Dimensions(w.get(0), h.get(0));
        }
    }

    public static void applySavedSettingsOnStartup() {
        Window window = Minecraft.getInstance().getWindow();
        if (window.isFullscreen()) {
            return;
        }

        WindowSizeConfig config = WindowSizeConfig.get();
        long handle = getWindowHandle(window);

        if (config.applySizeOnStartup) {
            Dimensions clamped = clampToMonitorWorkarea(handle, config.targetWidth, config.targetHeight);
            restoreIfMaximized(handle);
            GLFW.glfwSetWindowSize(handle, clamped.width(), clamped.height());
            ensureWindowOnScreen(handle, clamped.width(), clamped.height());
        }

        if (config.lockAspectRatio) {
            Ratio ratio = simplifyRatio(config.aspectRatioWidth, config.aspectRatioHeight);
            restoreIfMaximized(handle);
            GLFW.glfwSetWindowAspectRatio(handle, ratio.width(), ratio.height());
            if (!config.applySizeOnStartup) {
                snapWindowToRatio(handle, ratio);
            }
        }
    }

    public static void onWindowModeChanged(Window window) {
        if (window.isFullscreen()) {
            return;
        }

        long handle = getWindowHandle(window);
        if (pendingWindowSize != null) {
            Dimensions pending = pendingWindowSize;
            pendingWindowSize = null;
            restoreIfMaximized(handle);
            GLFW.glfwSetWindowSize(handle, pending.width(), pending.height());
            ensureWindowOnScreen(handle, pending.width(), pending.height());
        }

        WindowSizeConfig config = WindowSizeConfig.get();
        if (config.lockAspectRatio) {
            Ratio ratio = simplifyRatio(config.aspectRatioWidth, config.aspectRatioHeight);
            GLFW.glfwSetWindowAspectRatio(handle, ratio.width(), ratio.height());
        } else {
            GLFW.glfwSetWindowAspectRatio(handle, GLFW.GLFW_DONT_CARE, GLFW.GLFW_DONT_CARE);
        }
    }

    public static ApplyResult applyAspectRatioLock(boolean enabled, int ratioW, int ratioH) {
        if (ratioW < WindowSizeConfig.MIN_RATIO || ratioW > WindowSizeConfig.MAX_RATIO
                || ratioH < WindowSizeConfig.MIN_RATIO || ratioH > WindowSizeConfig.MAX_RATIO) {
            return new ApplyResult(false, false, false, ratioW, ratioH);
        }

        WindowSizeConfig config = WindowSizeConfig.get();
        config.lockAspectRatio = enabled;
        config.aspectRatioWidth = ratioW;
        config.aspectRatioHeight = ratioH;
        config.save();

        Window window = Minecraft.getInstance().getWindow();
        if (window.isFullscreen()) {
            return new ApplyResult(true, true, false, ratioW, ratioH);
        }

        long handle = getWindowHandle(window);
        if (!enabled) {
            GLFW.glfwSetWindowAspectRatio(handle, GLFW.GLFW_DONT_CARE, GLFW.GLFW_DONT_CARE);
            return new ApplyResult(true, false, false, ratioW, ratioH);
        }

        Ratio ratio = simplifyRatio(ratioW, ratioH);
        restoreIfMaximized(handle);
        GLFW.glfwSetWindowAspectRatio(handle, ratio.width(), ratio.height());
        Dimensions snapped = snapWindowToRatio(handle, ratio);
        return new ApplyResult(true, false, false, snapped.width(), snapped.height());
    }

    public static ApplyResult applyWindowSize(int width, int height) {
        if (width < WindowSizeConfig.MIN_WINDOW_WIDTH || width > WindowSizeConfig.MAX_WINDOW_DIMENSION
                || height < WindowSizeConfig.MIN_WINDOW_HEIGHT || height > WindowSizeConfig.MAX_WINDOW_DIMENSION) {
            return new ApplyResult(false, false, false, width, height);
        }

        WindowSizeConfig config = WindowSizeConfig.get();
        config.targetWidth = width;
        config.targetHeight = height;

        Window window = Minecraft.getInstance().getWindow();
        long handle = getWindowHandle(window);
        boolean unlockedConflictingRatio = false;

        if (config.lockAspectRatio
                && (long) width * config.aspectRatioHeight != (long) height * config.aspectRatioWidth) {
            config.lockAspectRatio = false;
            unlockedConflictingRatio = true;
            if (!window.isFullscreen()) {
                GLFW.glfwSetWindowAspectRatio(handle, GLFW.GLFW_DONT_CARE, GLFW.GLFW_DONT_CARE);
            }
        }

        config.save();

        if (window.isFullscreen()) {
            pendingWindowSize = new Dimensions(width, height);
            window.toggleFullScreen();
            return new ApplyResult(true, true, unlockedConflictingRatio, width, height);
        }

        restoreIfMaximized(handle);
        GLFW.glfwSetWindowSize(handle, width, height);
        ensureWindowOnScreen(handle, width, height);
        return new ApplyResult(true, false, unlockedConflictingRatio, width, height);
    }

    public static boolean centerWindow() {
        Window window = Minecraft.getInstance().getWindow();
        if (window.isFullscreen()) {
            return false;
        }

        long handle = getWindowHandle(window);
        restoreIfMaximized(handle);
        long monitor = findMonitorForWindow(handle);
        if (monitor == 0L) {
            return false;
        }

        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer workX = stack.mallocInt(1);
            IntBuffer workY = stack.mallocInt(1);
            IntBuffer workW = stack.mallocInt(1);
            IntBuffer workH = stack.mallocInt(1);
            GLFW.glfwGetMonitorWorkarea(monitor, workX, workY, workW, workH);

            IntBuffer winW = stack.mallocInt(1);
            IntBuffer winH = stack.mallocInt(1);
            GLFW.glfwGetWindowSize(handle, winW, winH);

            IntBuffer frameLeft = stack.mallocInt(1);
            IntBuffer frameTop = stack.mallocInt(1);
            IntBuffer frameRight = stack.mallocInt(1);
            IntBuffer frameBottom = stack.mallocInt(1);
            GLFW.glfwGetWindowFrameSize(handle, frameLeft, frameTop, frameRight, frameBottom);

            int totalW = winW.get(0) + frameLeft.get(0) + frameRight.get(0);
            int totalH = winH.get(0) + frameTop.get(0) + frameBottom.get(0);

            int posX = workX.get(0) + (workW.get(0) - totalW) / 2 + frameLeft.get(0);
            int posY = workY.get(0) + (workH.get(0) - totalH) / 2 + frameTop.get(0);

            int minY = workY.get(0) + frameTop.get(0);
            if (posY < minY) {
                posY = minY;
            }

            GLFW.glfwSetWindowPos(handle, posX, posY);
            return true;
        }
    }

    private static void restoreIfMaximized(long handle) {
        if (GLFW.glfwGetWindowAttrib(handle, GLFW.GLFW_MAXIMIZED) == GLFW.GLFW_TRUE) {
            GLFW.glfwRestoreWindow(handle);
        }
    }

    private static Dimensions snapWindowToRatio(long handle, Ratio ratio) {
        Dimensions current = getCurrentWindowSize();
        if ((long) current.width() * ratio.height() == (long) current.height() * ratio.width()) {
            return current;
        }

        int newW = current.width();
        int newH = Math.max(WindowSizeConfig.MIN_WINDOW_HEIGHT,
                (int) Math.round(newW * (double) ratio.height() / ratio.width()));

        long monitor = findMonitorForWindow(handle);
        if (monitor != 0L) {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer workX = stack.mallocInt(1);
                IntBuffer workY = stack.mallocInt(1);
                IntBuffer workW = stack.mallocInt(1);
                IntBuffer workH = stack.mallocInt(1);
                GLFW.glfwGetMonitorWorkarea(monitor, workX, workY, workW, workH);

                IntBuffer frameLeft = stack.mallocInt(1);
                IntBuffer frameTop = stack.mallocInt(1);
                IntBuffer frameRight = stack.mallocInt(1);
                IntBuffer frameBottom = stack.mallocInt(1);
                GLFW.glfwGetWindowFrameSize(handle, frameLeft, frameTop, frameRight, frameBottom);

                int maxW = Math.max(WindowSizeConfig.MIN_WINDOW_WIDTH,
                        workW.get(0) - frameLeft.get(0) - frameRight.get(0));
                int maxH = Math.max(WindowSizeConfig.MIN_WINDOW_HEIGHT,
                        workH.get(0) - frameTop.get(0) - frameBottom.get(0));

                if (newH > maxH) {
                    newH = maxH;
                    newW = Math.max(WindowSizeConfig.MIN_WINDOW_WIDTH,
                            (int) Math.round(newH * (double) ratio.width() / ratio.height()));
                }
                if (newW > maxW) {
                    newW = maxW;
                    newH = Math.max(WindowSizeConfig.MIN_WINDOW_HEIGHT,
                            (int) Math.round(newW * (double) ratio.height() / ratio.width()));
                }
            }
        }

        GLFW.glfwSetWindowSize(handle, newW, newH);
        ensureWindowOnScreen(handle, newW, newH);
        return new Dimensions(newW, newH);
    }

    private static Dimensions clampToMonitorWorkarea(long handle, int width, int height) {
        long monitor = findMonitorForWindow(handle);
        if (monitor == 0L) {
            return new Dimensions(width, height);
        }

        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer workX = stack.mallocInt(1);
            IntBuffer workY = stack.mallocInt(1);
            IntBuffer workW = stack.mallocInt(1);
            IntBuffer workH = stack.mallocInt(1);
            GLFW.glfwGetMonitorWorkarea(monitor, workX, workY, workW, workH);

            IntBuffer frameLeft = stack.mallocInt(1);
            IntBuffer frameTop = stack.mallocInt(1);
            IntBuffer frameRight = stack.mallocInt(1);
            IntBuffer frameBottom = stack.mallocInt(1);
            GLFW.glfwGetWindowFrameSize(handle, frameLeft, frameTop, frameRight, frameBottom);

            int maxW = Math.max(WindowSizeConfig.MIN_WINDOW_WIDTH,
                    workW.get(0) - frameLeft.get(0) - frameRight.get(0));
            int maxH = Math.max(WindowSizeConfig.MIN_WINDOW_HEIGHT,
                    workH.get(0) - frameTop.get(0) - frameBottom.get(0));

            return new Dimensions(Math.min(width, maxW), Math.min(height, maxH));
        }
    }

    private static void ensureWindowOnScreen(long handle, int width, int height) {
        long monitor = findMonitorForWindow(handle);
        if (monitor == 0L) {
            return;
        }

        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer posX = stack.mallocInt(1);
            IntBuffer posY = stack.mallocInt(1);
            GLFW.glfwGetWindowPos(handle, posX, posY);

            IntBuffer workX = stack.mallocInt(1);
            IntBuffer workY = stack.mallocInt(1);
            IntBuffer workW = stack.mallocInt(1);
            IntBuffer workH = stack.mallocInt(1);
            GLFW.glfwGetMonitorWorkarea(monitor, workX, workY, workW, workH);

            IntBuffer frameLeft = stack.mallocInt(1);
            IntBuffer frameTop = stack.mallocInt(1);
            IntBuffer frameRight = stack.mallocInt(1);
            IntBuffer frameBottom = stack.mallocInt(1);
            GLFW.glfwGetWindowFrameSize(handle, frameLeft, frameTop, frameRight, frameBottom);

            int x = posX.get(0);
            int y = posY.get(0);
            int wx = workX.get(0);
            int wy = workY.get(0);
            int ww = workW.get(0);
            int wh = workH.get(0);

            int minX = wx + frameLeft.get(0);
            int minY = wy + frameTop.get(0);
            int maxX = wx + ww - frameRight.get(0) - width;
            int maxY = wy + wh - frameBottom.get(0) - height;

            int newX = x;
            int newY = y;

            if (newX > wx + ww - 40 || newX + width < wx + 40) {
                newX = Math.max(minX, Math.min(maxX, x));
            }
            if (newY < minY) {
                newY = minY;
            } else if (newY > wy + wh - 40) {
                newY = Math.max(minY, maxY);
            }

            if (newX != x || newY != y) {
                GLFW.glfwSetWindowPos(handle, newX, newY);
            }
        }
    }

    private static long findMonitorForWindow(long handle) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer winX = stack.mallocInt(1);
            IntBuffer winY = stack.mallocInt(1);
            IntBuffer winW = stack.mallocInt(1);
            IntBuffer winH = stack.mallocInt(1);
            GLFW.glfwGetWindowPos(handle, winX, winY);
            GLFW.glfwGetWindowSize(handle, winW, winH);

            int centerX = winX.get(0) + winW.get(0) / 2;
            int centerY = winY.get(0) + winH.get(0) / 2;

            PointerBuffer monitors = GLFW.glfwGetMonitors();
            if (monitors != null) {
                IntBuffer mx = stack.mallocInt(1);
                IntBuffer my = stack.mallocInt(1);
                IntBuffer mw = stack.mallocInt(1);
                IntBuffer mh = stack.mallocInt(1);
                for (int i = 0; i < monitors.limit(); i++) {
                    long monitor = monitors.get(i);
                    GLFW.glfwGetMonitorWorkarea(monitor, mx, my, mw, mh);
                    if (centerX >= mx.get(0) && centerX < mx.get(0) + mw.get(0)
                            && centerY >= my.get(0) && centerY < my.get(0) + mh.get(0)) {
                        return monitor;
                    }
                }
            }
        }
        return GLFW.glfwGetPrimaryMonitor();
    }
}
