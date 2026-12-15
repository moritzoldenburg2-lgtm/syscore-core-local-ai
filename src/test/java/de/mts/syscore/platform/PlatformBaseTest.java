package de.mts.syscore.platform;

import de.mts.syscore.core.api.MachineState;
import de.mts.syscore.platform.audio.MachineAudioHook;
import de.mts.syscore.platform.client.ui.SysCoreUiTheme;
import de.mts.syscore.platform.vfx.VfxEventType;
import junit.framework.TestCase;
import org.junit.Test;

/**
 * Pure JVM tests for platform audio pitch scaling, VFX event wire ids, and UI theme palette rules.
 */
public class PlatformBaseTest extends TestCase {

    @Test
    public void testFrequencyPitchScalingAndClamping() {
        assertEquals(1.0F, MachineAudioHook.computeFrequencyPitch(50.0), 1.0e-5F);
        assertEquals(0.8F, MachineAudioHook.computeFrequencyPitch(40.0), 1.0e-5F);
        assertEquals(1.2F, MachineAudioHook.computeFrequencyPitch(60.0), 1.0e-5F);
        assertEquals(0.5F, MachineAudioHook.computeFrequencyPitch(10.0), 1.0e-5F);
        assertEquals(0.5F, MachineAudioHook.computeFrequencyPitch(0.0), 1.0e-5F);
        assertEquals(0.5F, MachineAudioHook.computeFrequencyPitch(Double.NaN), 1.0e-5F);
        assertEquals(1.8F, MachineAudioHook.computeFrequencyPitch(120.0), 1.0e-5F);
    }

    @Test
    public void testVfxEventTypeIds() {
        assertEquals(VfxEventType.ELECTRICAL_ARC, VfxEventType.byId(0));
        assertEquals(VfxEventType.OVERLOAD_SMOKE, VfxEventType.byId(1));
        assertEquals(VfxEventType.AR_SCAN_HIGHLIGHT, VfxEventType.byId(2));

        try {
            VfxEventType.byId(-1);
            fail("Expected IllegalArgumentException for negative id");
        } catch (IllegalArgumentException expected) {
            // expected
        }

        try {
            VfxEventType.byId(3);
            fail("Expected IllegalArgumentException for out-of-range id");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testUiThemePaletteAndLedColors() {
        assertEquals(0xFF14181F, SysCoreUiTheme.BG_DARK);
        assertEquals(0xFF1C222B, SysCoreUiTheme.PANEL);
        assertEquals(0xFF344154, SysCoreUiTheme.BORDER);
        assertEquals(0xFF2B7FD9, SysCoreUiTheme.ACCENT_BLUE);
        assertEquals(0xFF2ECC71, SysCoreUiTheme.LED_OK);
        assertEquals(0xFFF1C40F, SysCoreUiTheme.LED_WARN);
        assertEquals(0xFFE74C3C, SysCoreUiTheme.LED_LOCKOUT);
        assertEquals(0xFFE8EEF5, SysCoreUiTheme.TEXT_PRIMARY);
        assertEquals(0xFF8C9BB0, SysCoreUiTheme.TEXT_MUTED);

        assertEquals(SysCoreUiTheme.LED_OK, SysCoreUiTheme.ledColorFor(MachineState.RUNNING));
        assertEquals(SysCoreUiTheme.LED_LOCKOUT, SysCoreUiTheme.ledColorFor(MachineState.LOCKOUT));
        assertEquals(SysCoreUiTheme.LED_LOCKOUT, SysCoreUiTheme.ledColorFor(MachineState.TRIPPED));
        assertEquals(SysCoreUiTheme.TEXT_MUTED, SysCoreUiTheme.ledColorFor(MachineState.IDLE));
        assertEquals(SysCoreUiTheme.TEXT_MUTED, SysCoreUiTheme.ledColorFor(null));
    }
}
