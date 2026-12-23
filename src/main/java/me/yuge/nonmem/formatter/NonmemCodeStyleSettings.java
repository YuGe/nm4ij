package me.yuge.nonmem.formatter;

import com.intellij.psi.codeStyle.CodeStyleSettings;
import com.intellij.psi.codeStyle.CustomCodeStyleSettings;

/** NONMEM specific code style options (the others are standard {@code CommonCodeStyleSettings}). */
public class NonmemCodeStyleSettings extends CustomCodeStyleSettings {
    /** {@code (WT/70)**0.75} vs {@code (WT/70) ** 0.75}. */
    public boolean SPACE_AROUND_POWER_OPERATOR = false;

    public NonmemCodeStyleSettings(CodeStyleSettings settings) {
        super("NonmemCodeStyleSettings", settings);
    }
}
