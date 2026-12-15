package de.mts.syscore.platform.client.ui;

import de.mts.syscore.core.api.MachineState;
import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Industrial UI design system.
 *
 * <p>Pure technical palette with micro chamfered frames, no rounded corners and no gradients:
 * every element reads like a front panel of a switchgear cabinet.</p>
 */
public final class SysCoreUiTheme {

    // region palette

    /** Deep background behind every panel. */
    public static final int BG_DARK = 0xFF14181F;

    /** Panel surface. */
    public static final int PANEL = 0xFF1C222B;

    /** Frame and separator lines. */
    public static final int BORDER = 0xFF344154;

    /** Primary accent used for selections and active values. */
    public static final int ACCENT_BLUE = 0xFF2B7FD9;

    /** Status led: healthy / running. */
    public static final int LED_OK = 0xFF2ECC71;

    /** Status led: warning / transitional. */
    public static final int LED_WARN = 0xFFF1C40F;

    /** Status led: lockout or trip. */
    public static final int LED_LOCKOUT = 0xFFE74C3C;

    /** Primary text color. */
    public static final int TEXT_PRIMARY = 0xFFE8EEF5;

    /** Muted text color for labels and units. */
    public static final int TEXT_MUTED = 0xFF8C9BB0;

    // endregion

    /** Chamfer size in pixels used by frames and progress bars. */
    public static final int CHAMFER = 3;

    /** Side length of a status led in pixels. */
    public static final int LED_SIZE = 5;

    /** Height of a telemetry strip in pixels. */
    public static final int TELEMETRY_HEIGHT = 14;

    /** Width of a telemetry strip in pixels. */
    public static final int TELEMETRY_WIDTH = 138;

    private SysCoreUiTheme() {
        throw new AssertionError("utility class");
    }

    /**
     * Draws a micro chamfered industrial frame with panel fill.
     *
     * @param gui    gui extractor
     * @param x      left edge
     * @param y      top edge
     * @param width  outer width, must be positive
     * @param height outer height, must be positive
     */
    public static void drawIndustrialFrame(GuiGraphicsExtractor gui, int x, int y, int width, int height) {
        if (gui == null || width <= 0 || height <= 0) {
            return;
        }

        int chamfer = Math.min(CHAMFER, Math.min(width, height) / 2);
        fillChamferedRect(gui, x, y, width, height, chamfer, PANEL);
        drawChamferedOutline(gui, x, y, width, height, BORDER);
    }

    /**
     * Draws a status led colored by the given machine state.
     *
     * @param gui   gui extractor
     * @param x     left edge
     * @param y     top edge
     * @param state machine state, {@code null} renders the muted color
     */
    public static void drawStatusLed(GuiGraphicsExtractor gui, int x, int y, MachineState state) {
        if (gui == null) {
            return;
        }

        int color = ledColorFor(state);
        gui.fill(x, y, x + LED_SIZE, y + LED_SIZE, BG_DARK);
        gui.fill(x + 1, y + 1, x + LED_SIZE - 1, y + LED_SIZE - 1, color);
    }

    /**
     * Draws a chamfered progress bar.
     *
     * @param gui       gui extractor
     * @param x         left edge
     * @param y         top edge
     * @param width     outer width
     * @param height    outer height
     * @param ratio     fill ratio, clamped to {@code [0, 1]}
     * @param fillColor color of the filled portion
     */
    public static void drawProgressBar(GuiGraphicsExtractor gui, int x, int y, int width, int height,
                                       float ratio, int fillColor) {
        if (gui == null || width <= 2 || height <= 2) {
            return;
        }

        float clamped = Math.max(0.0F, Math.min(1.0F, ratio));
        int chamfer = Math.min(CHAMFER, Math.min(width, height) / 2);

        fillChamferedRect(gui, x, y, width, height, chamfer, BG_DARK);

        int innerWidth = width - 2;
        int filled = Math.round(innerWidth * clamped);
        if (filled > 0) {
            int innerHeight = height - 2;
            int innerChamfer = Math.max(0, chamfer - 1);
            fillChamferedClipped(gui, x + 1, y + 1, innerWidth, innerHeight, innerChamfer, x + 1 + filled, fillColor);
        }

        drawChamferedOutline(gui, x, y, width, height, BORDER);
    }

    /**
     * Draws a compact voltage / current / frequency strip.
     *
     * @param gui         gui extractor
     * @param font        font used for the values
     * @param x           left edge
     * @param y           top edge
     * @param voltageV    line voltage in volt
     * @param currentA    current in ampere
     * @param frequencyHz grid frequency in hertz
     */
    public static void drawTelemetryStrip(GuiGraphicsExtractor gui, Font font, int x, int y,
                                          double voltageV, double currentA, double frequencyHz) {
        if (gui == null || font == null) {
            return;
        }

        drawIndustrialFrame(gui, x, y, TELEMETRY_WIDTH, TELEMETRY_HEIGHT);

        String voltage = String.format(Locale.ROOT, "%.1fV", voltageV);
        String current = String.format(Locale.ROOT, "%.2fA", currentA);
        String frequency = String.format(Locale.ROOT, "%.2fHz", frequencyHz);

        int textY = y + (TELEMETRY_HEIGHT - font.lineHeight) / 2;
        int cursor = x + 4;

        cursor = drawMetric(gui, font, cursor, textY, voltage, TEXT_PRIMARY);
        cursor = drawMetric(gui, font, cursor + 4, textY, current, TEXT_PRIMARY);
        drawMetric(gui, font, cursor + 4, textY, frequency, TEXT_MUTED);
    }

    /**
     * @param state machine state
     * @return led color matching the state
     */
    public static int ledColorFor(MachineState state) {
        if (state == null) {
            return TEXT_MUTED;
        }
        return switch (state) {
            case RUNNING -> LED_OK;
            case LOCKOUT, TRIPPED -> LED_LOCKOUT;
            case IDLE -> TEXT_MUTED;
            default -> LED_WARN;
        };
    }

    private static int drawMetric(GuiGraphicsExtractor gui, Font font, int x, int y, String text, int color) {
        gui.text(font, text, x, y, color, false);
        return x + font.width(text);
    }

    private static void fillChamferedRect(GuiGraphicsExtractor gui, int x, int y, int width, int height,
                                          int chamfer, int color) {
        fillChamferedClipped(gui, x, y, width, height, chamfer, x + width, color);
    }

    private static void fillChamferedClipped(GuiGraphicsExtractor gui, int x, int y, int width, int height,
                                             int chamfer, int maxRight, int color) {
        for (int row = 0; row < chamfer; row++) {
            int inset = chamfer - row;
            int left = x + inset;
            int right = Math.min(maxRight, x + width - inset);
            if (right > left) {
                gui.fill(left, y + row, right, y + row + 1, color);
                int bottomY = y + height - 1 - row;
                if (bottomY > y + row) {
                    gui.fill(left, bottomY, right, bottomY + 1, color);
                }
            }
        }
        int midTop = y + chamfer;
        int midBottom = y + height - chamfer;
        if (midBottom > midTop) {
            int right = Math.min(maxRight, x + width);
            if (right > x) {
                gui.fill(x, midTop, right, midBottom, color);
            }
        }
    }

    private static void drawChamferedOutline(GuiGraphicsExtractor gui, int x, int y, int width, int height, int color) {
        int right = x + width - 1;
        int bottom = y + height - 1;
        int chamfer = Math.min(CHAMFER, Math.min(width, height) / 2);

        // straight edges (gui.fill end coordinates are exclusive)
        if (width > chamfer * 2) {
            gui.fill(x + chamfer, y, x + width - chamfer, y + 1, color);
            gui.fill(x + chamfer, bottom, x + width - chamfer, bottom + 1, color);
        }
        if (height > chamfer * 2) {
            gui.fill(x, y + chamfer, x + 1, y + height - chamfer, color);
            gui.fill(right, y + chamfer, right + 1, y + height - chamfer, color);
        }

        // chamfer diagonals
        for (int i = 0; i < chamfer; i++) {
            pixel(gui, x + i, y + chamfer - 1 - i, color);
            pixel(gui, right - i, y + chamfer - 1 - i, color);
            pixel(gui, x + i, bottom - chamfer + 1 + i, color);
            pixel(gui, right - i, bottom - chamfer + 1 + i, color);
        }
    }

    private static void pixel(GuiGraphicsExtractor gui, int x, int y, int color) {
        gui.fill(x, y, x + 1, y + 1, color);
    }
}
