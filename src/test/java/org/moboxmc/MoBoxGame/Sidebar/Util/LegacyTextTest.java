package org.moboxmc.MoBoxGame.Sidebar.Util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 1.8 计分板分段文本测试。
 */
public class LegacyTextTest {
    @Test
    public void plainLongLineUsesBothTeamParts() {
        String text = repeat("A",32);
        LegacyText.TeamText split = LegacyText.splitForTeam(text,32);

        assertEquals(16,split.getPrefix().length());
        assertEquals(16,split.getSuffix().length());
        assertEquals(32,LegacyText.visibleLength(split.getPrefix())
                + LegacyText.visibleLength(split.getSuffix()));
    }

    @Test
    public void colorCodeIsRepeatedForSuffix() {
        String text = "\u00A7a" + repeat("B",32);
        LegacyText.TeamText split = LegacyText.splitForTeam(text,32);

        assertTrue(split.getPrefix().length() <= 16);
        assertTrue(split.getSuffix().length() <= 16);
        assertTrue(split.getSuffix().startsWith("\u00A7a"));
        assertEquals(28,LegacyText.visibleLength(split.getPrefix())
                + LegacyText.visibleLength(split.getSuffix()));
    }

    @Test
    public void blankAndTruncationAreSafe() {
        assertEquals(0,LegacyText.visibleLength("\u00A7r"));
        assertTrue(LegacyText.isBlank("\u00A7r  "));
        assertEquals("ABCDE",LegacyText.trimVisible("ABCDEFGH",5));
    }

    private String repeat(String value,int count) {
        StringBuilder builder = new StringBuilder(value.length() * count);
        for (int i = 0; i < count; i++) {
            builder.append(value);
        }
        return builder.toString();
    }
}