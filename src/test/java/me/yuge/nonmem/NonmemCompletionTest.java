package me.yuge.nonmem;

import com.intellij.codeInsight.lookup.LookupElement;
import com.intellij.codeInsight.lookup.LookupElementPresentation;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

import java.util.List;

public class NonmemCompletionTest extends BasePlatformTestCase {
    private static final String MODEL = """
            $PROBLEM test
            $INPUT ID TIME DV AMT WT SID=DROP
            $DATA data.csv IGNORE=@
            $SUBROUTINE ADVAN2 TRANS2
            $PK
            TVCL = THETA(1)
            CL = TVCL*EXP(ETA(1))
            %s
            $ERROR
            IPRED = F
            Y = F + EPS(1)
            $THETA
            (0, 5)   ; CL
            (0, 50)  ; V
            $OMEGA BLOCK(2)
            0.1           ; IIV CL
            0.01 0.1      ; IIV V
            $SIGMA 0.04   ; PROP
            %s
            """;

    private List<String> complete(String pk, String tail) {
        myFixture.configureByText("run.ctl", MODEL.formatted(pk, tail));
        myFixture.completeBasic();
        List<String> items = myFixture.getLookupElementStrings();
        return items == null ? List.of() : items;
    }

    public void testRecordNamesAfterDollar() {
        List<String> items = complete("", "$<caret>");
        assertContainsElements(items, "ESTIMATION", "TABLE", "COVARIANCE");
    }

    public void testRecordNameUniquePrefixIsInserted() {
        complete("", "$EST<caret>");
        myFixture.checkResult(MODEL.formatted("", "$ESTIMATION"));
    }

    public void testThetaEtaEpsWithLabels() {
        List<String> items = complete("V = <caret>", "");
        assertContainsElements(items, "THETA(1)", "THETA(2)", "ETA(1)", "ETA(2)", "EPS(1)", "TVCL", "WT", "EXP");
        assertDoesntContain(items, "THETA(3)", "ETA(3)", "SID");

        LookupElement theta2 = findItem("THETA(2)");
        assertEquals("  V", presentation(theta2).getTailText());
        assertEquals("  IIV V", presentation(findItem("ETA(2)")).getTailText());
    }

    public void testComVariablesFromComresAndUsage() {
        myFixture.configureByText("run.ctl", """
                $PROBLEM test
                $ABBR COMRES=3
                $PK
                CL = THETA(1)
                COM(1) = CL*2
                $ERROR
                Y = <caret>
                """);
        myFixture.completeBasic();
        List<String> items = myFixture.getLookupElementStrings();
        assertContainsElements(items, "COM(1)", "COM(2)", "COM(3)");
        assertDoesntContain(items, "COM(4)");
        assertEquals("  = CL*2", presentation(findItem("COM(1)")).getTailText());
    }

    public void testComVariablesWithoutComres() {
        myFixture.configureByText("run.ctl", """
                $PROBLEM test
                $PK
                COM(2) = 1
                $ERROR
                Y = <caret>
                """);
        myFixture.completeBasic();
        assertContainsElements(myFixture.getLookupElementStrings(), "COM(1)", "COM(2)");
    }

    public void testFunctionInsertsParentheses() {
        complete("V = SQR<caret>", "");
        myFixture.checkResult(MODEL.formatted("V = SQRT(<caret>)", ""));
    }

    public void testEstimationOptions() {
        List<String> items = complete("", "$ESTIMATION <caret>");
        assertContainsElements(items, "METHOD=", "MAXEVALS=", "POSTHOC", "INTERACTION");
    }

    public void testEstimationMethodValues() {
        List<String> items = complete("", "$ESTIMATION METHOD=<caret>");
        assertContainsElements(items, "COND", "SAEM", "IMP");
    }

    public void testTableItems() {
        List<String> items = complete("", "$TABLE ID <caret>");
        assertContainsElements(items, "TIME", "TVCL", "CL", "IPRED", "CWRES", "NOPRINT", "FILE=", "ETA1", "ETA2");
    }

    public void testNoCompletionInComment() {
        List<String> items = complete("", "; THE<caret>");
        assertEmpty(items);
    }

    private LookupElement findItem(String lookupString) {
        for (LookupElement element : myFixture.getLookupElements()) {
            if (element.getLookupString().equals(lookupString)) return element;
        }
        fail("No lookup element " + lookupString);
        return null;
    }

    private static LookupElementPresentation presentation(LookupElement element) {
        LookupElementPresentation presentation = new LookupElementPresentation();
        element.renderElement(presentation);
        return presentation;
    }
}
