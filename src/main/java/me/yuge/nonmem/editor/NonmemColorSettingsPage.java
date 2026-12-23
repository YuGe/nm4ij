package me.yuge.nonmem.editor;

import com.intellij.openapi.editor.colors.TextAttributesKey;
import com.intellij.openapi.fileTypes.SyntaxHighlighter;
import com.intellij.openapi.options.colors.AttributesDescriptor;
import com.intellij.openapi.options.colors.ColorDescriptor;
import com.intellij.openapi.options.colors.ColorSettingsPage;
import me.yuge.nonmem.NonmemIcons;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import java.util.Map;

import static me.yuge.nonmem.editor.NonmemSyntaxHighlighter.*;

public class NonmemColorSettingsPage implements ColorSettingsPage {
    private static final AttributesDescriptor[] DESCRIPTORS = {
            new AttributesDescriptor("Record name", RECORD),
            new AttributesDescriptor("Comment", COMMENT),
            new AttributesDescriptor("String", STRING),
            new AttributesDescriptor("Number", NUMBER),
            new AttributesDescriptor("Braces and Operators//Parentheses", PARENTHESES),
            new AttributesDescriptor("Braces and Operators//Comma", COMMA),
            new AttributesDescriptor("Braces and Operators//Operator", OPERATION),
            new AttributesDescriptor("Reserved names//Data item ($INPUT)", INPUT),
            new AttributesDescriptor("Reserved names//PK parameter", PK),
            new AttributesDescriptor("Reserved names//Error variable", ERROR),
            new AttributesDescriptor("Code//THETA, ETA, EPS, ...", CODE_VARIABLE),
            new AttributesDescriptor("Code//Function call", CODE_FUNCTION),
            new AttributesDescriptor("Code//Verbatim Fortran code", VERBATIM),
            new AttributesDescriptor("Bad character", ILLEGAL),
    };

    // Tags used in the demo text for highlighting done by NonmemAnnotator.
    private static final Map<String, TextAttributesKey> TAGS = Map.of(
            "rec", RECORD,
            "str", STRING,
            "in", INPUT,
            "pk", PK,
            "err", ERROR,
            "var", CODE_VARIABLE,
            "fn", CODE_FUNCTION);

    @Override
    public Icon getIcon() {
        return NonmemIcons.FILE;
    }

    @NotNull
    @Override
    public SyntaxHighlighter getHighlighter() {
        return new NonmemSyntaxHighlighter();
    }

    @NotNull
    @Override
    public String getDemoText() {
        return """
                ; comment
                $<rec>PROBLEM</rec> <str>run010</str>
                $<rec>DATA</rec> <str>nonmem_data.csv</str> IGNORE=<str>C</str> ACCEPT=(AGE.GT.18)
                $<rec>INPUT</rec> C <in>ID</in> <in>TIME</in> <in>AMT</in> <in>DV</in> <in>MDV</in> <in>EVID</in> WT SEX
                $<rec>SUBROUTINE</rec> ADVAN2 TRANS2
                $<rec>PK</rec>
                TVCL = <var>THETA</var>(2) * (WT/70)**0.75
                <pk>KA</pk>   = <var>THETA</var>(1)
                <pk>CL</pk>   = TVCL*<fn>EXP</fn>(<var>ETA</var>(1))
                <pk>V</pk>    = <var>THETA</var>(3)*<fn>EXP</fn>(<var>ETA</var>(2))
                <pk>S2</pk>   = <pk>V</pk>
                $<rec>ERROR</rec>
                <err>IPRED</err> = <err>F</err>
                DEL = 0
                IF (<in>DV</in> .EQ. 0) THEN
                  DEL = 1
                ENDIF
                <err>IWRES</err> = (<in>DV</in>-<err>IPRED</err>)/(<in>DV</in>+DEL)
                <err>Y</err> = <err>F</err> + <err>F</err>*<var>EPS</var>(1) &
                    + <var>EPS</var>(2)
                "LAST
                "  WRITE (*,*) 'done'
                $<rec>THETA</rec>
                (0, 0.355) ; KA
                (0, 16.9)  ; CL
                (0, 994)   ; V
                $<rec>OMEGA</rec> 0.0903 0.196
                $<rec>SIGMA</rec> 0.0821 0.0948
                $<rec>ESTIMATION</rec> METHOD=1 INTER MAXEVALS=9999 PRINT=5 POSTHOC
                $<rec>COVARIANCE</rec>
                $<rec>TABLE</rec> <in>ID</in> <in>TIME</in> <in>DV</in> <err>IPRED</err> <err>CWRES</err> NOPRINT ONEHEADER FILE=<str>run010.fit</str> FORMAT=s1PE13.6
                """;
    }

    @Override
    public Map<String, TextAttributesKey> getAdditionalHighlightingTagToDescriptorMap() {
        return TAGS;
    }

    @Override
    public AttributesDescriptor @NotNull [] getAttributeDescriptors() {
        return DESCRIPTORS;
    }

    @Override
    public ColorDescriptor @NotNull [] getColorDescriptors() {
        return ColorDescriptor.EMPTY_ARRAY;
    }

    @NotNull
    @Override
    public String getDisplayName() {
        return "Nonmem";
    }
}
