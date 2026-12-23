package me.yuge.nonmem.formatter;

import com.intellij.application.options.CodeStyleAbstractConfigurable;
import com.intellij.application.options.CodeStyleAbstractPanel;
import com.intellij.application.options.IndentOptionsEditor;
import com.intellij.application.options.TabbedLanguageCodeStylePanel;
import com.intellij.lang.Language;
import com.intellij.psi.codeStyle.CodeStyleConfigurable;
import com.intellij.psi.codeStyle.CodeStyleSettings;
import com.intellij.psi.codeStyle.CodeStyleSettingsCustomizable;
import com.intellij.psi.codeStyle.CodeStyleSettingsCustomizableOptions;
import com.intellij.psi.codeStyle.CommonCodeStyleSettings;
import com.intellij.psi.codeStyle.CustomCodeStyleSettings;
import com.intellij.psi.codeStyle.LanguageCodeStyleSettingsProvider;
import me.yuge.nonmem.NonmemLanguage;
import org.jetbrains.annotations.NotNull;

/**
 * Settings > Editor > Code Style > Nonmem: indentation defaults to 2 spaces (continuation: 4); spaces around
 * operators in abbreviated code, except around * / and ** (the usual NONMEM style).
 */
public class NonmemLanguageCodeStyleSettingsProvider extends LanguageCodeStyleSettingsProvider {
    @Override
    public @NotNull Language getLanguage() {
        return NonmemLanguage.INSTANCE;
    }

    @Override
    protected void customizeDefaults(@NotNull CommonCodeStyleSettings commonSettings,
                                     @NotNull CommonCodeStyleSettings.IndentOptions indentOptions) {
        indentOptions.INDENT_SIZE = 2;
        indentOptions.CONTINUATION_INDENT_SIZE = 4;
        indentOptions.TAB_SIZE = 2;
        indentOptions.USE_TAB_CHARACTER = false;
        commonSettings.SPACE_AROUND_MULTIPLICATIVE_OPERATORS = false;
    }

    @Override
    public @NotNull CustomCodeStyleSettings createCustomSettings(@NotNull CodeStyleSettings settings) {
        return new NonmemCodeStyleSettings(settings);
    }

    @Override
    public void customizeSettings(@NotNull CodeStyleSettingsCustomizable consumer, @NotNull SettingsType settingsType) {
        if (settingsType != SettingsType.SPACING_SETTINGS) return;
        consumer.showStandardOptions(
                "SPACE_AROUND_ASSIGNMENT_OPERATORS", "SPACE_AROUND_LOGICAL_OPERATORS",
                "SPACE_AROUND_EQUALITY_OPERATORS", "SPACE_AROUND_RELATIONAL_OPERATORS",
                "SPACE_AROUND_ADDITIVE_OPERATORS", "SPACE_AROUND_MULTIPLICATIVE_OPERATORS",
                "SPACE_AROUND_UNARY_OPERATOR", "SPACE_AFTER_COMMA", "SPACE_BEFORE_COMMA",
                "SPACE_BEFORE_METHOD_CALL_PARENTHESES", "SPACE_BEFORE_IF_PARENTHESES", "SPACE_BEFORE_WHILE_PARENTHESES",
                "SPACE_WITHIN_PARENTHESES", "SPACE_WITHIN_METHOD_CALL_PARENTHESES",
                "SPACE_WITHIN_IF_PARENTHESES", "SPACE_WITHIN_WHILE_PARENTHESES");
        consumer.renameStandardOption("SPACE_AROUND_LOGICAL_OPERATORS", "Logical operators (.AND., .OR.)");
        consumer.renameStandardOption("SPACE_AROUND_EQUALITY_OPERATORS", "Equality operators (.EQ., .NE., ==, /=)");
        consumer.renameStandardOption("SPACE_AROUND_RELATIONAL_OPERATORS", "Relational operators (.LT., .GE., <, >=, ...)");
        consumer.renameStandardOption("SPACE_BEFORE_METHOD_CALL_PARENTHESES", "Function / array parentheses");
        consumer.renameStandardOption("SPACE_WITHIN_METHOD_CALL_PARENTHESES", "Function / array parentheses");
        consumer.renameStandardOption("SPACE_BEFORE_WHILE_PARENTHESES", "'DOWHILE' parentheses");
        consumer.renameStandardOption("SPACE_WITHIN_WHILE_PARENTHESES", "'DOWHILE' parentheses");
        consumer.showCustomOption(NonmemCodeStyleSettings.class, "SPACE_AROUND_POWER_OPERATOR", "Power operator (**)",
                CodeStyleSettingsCustomizableOptions.getInstance().SPACES_AROUND_OPERATORS);
    }

    @Override
    public IndentOptionsEditor getIndentOptionsEditor() {
        return new IndentOptionsEditor();
    }

    @Override
    public String getCodeSample(@NotNull SettingsType settingsType) {
        return """
                $PROBLEM indentation example
                $INPUT ID TIME DV AMT MDV EVID WT
                       AGE SEX
                $PK
                TVCL = THETA(1)*(WT/70)**0.75 &
                    *EXP(THETA(3)*(AGE - 40))
                CL = TVCL*EXP(ETA(1))
                KA = -LOG(0.5)/MAX(TLAG, 0.1)
                IF (SEX .EQ. 1 .AND. AGE .GE. 65) THEN
                  V = THETA(2)
                ELSE
                  V = THETA(2)*THETA(4)
                ENDIF
                $THETA
                (0, 5)   ; CL
                (0, 50)  ; V
                $TABLE ID TIME DV IPRED CWRES
                       NOPRINT ONEHEADER FILE=sdtab001
                """;
    }

    @Override
    public @NotNull String getConfigurableDisplayName() {
        return "Nonmem";
    }

    @Override
    public @NotNull CodeStyleConfigurable createConfigurable(@NotNull CodeStyleSettings settings,
                                                             @NotNull CodeStyleSettings modelSettings) {
        return new CodeStyleAbstractConfigurable(settings, modelSettings, getConfigurableDisplayName()) {
            @Override
            protected @NotNull CodeStyleAbstractPanel createPanel(@NotNull CodeStyleSettings settings) {
                return new TabbedLanguageCodeStylePanel(NonmemLanguage.INSTANCE, getCurrentSettings(), settings) {
                    @Override
                    protected void initTabs(CodeStyleSettings settings) {
                        addIndentOptionsTab(settings);
                        addSpacesTab(settings);
                    }
                };
            }
        };
    }
}
