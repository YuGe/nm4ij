package me.yuge.nonmem;

import com.intellij.codeInsight.intention.IntentionAction;
import com.intellij.psi.PsiElement;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import me.yuge.nonmem.editor.NonmemDocumentationProvider;
import me.yuge.nonmem.inspection.NonmemParameterIndexInspection;
import me.yuge.nonmem.inspection.NonmemUnknownOptionInspection;
import me.yuge.nonmem.inspection.NonmemUnusedParameterInspection;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** Parameter index checks, unused parameters, option quick fix and quick documentation. */
public class NonmemParameterFeaturesTest extends BasePlatformTestCase {

    public void testIndexOutOfRangeAndUnusedParameters() {
        myFixture.enableInspections(new NonmemParameterIndexInspection(), new NonmemUnusedParameterInspection());
        myFixture.configureByText("run.ctl", """
                $PROBLEM first
                $ABBR COMRES=2
                $PK
                CL = THETA(1)*EXP(ETA(1))
                V = <error descr="THETA(4) is not defined: $THETA of this problem defines 3 THETAs">THETA(4)</error>*EXP(<error descr="ETA(4) is not defined: $OMEGA of this problem defines 3 ETAs">ETA(4)</error>)
                KA = THETA(2)*EXP(ETA(3))
                COM(2) = CL
                <error descr="COM(3) exceeds $ABBR COMRES=2">COM(3)</error> = V
                $ERROR
                Y = F + EPS(1) + <error descr="ERR(2) is not defined: $SIGMA of this problem defines 1 EPS">ERR(2)</error>
                $THETA (0, 5) ; CL
                (0, 1) ; KA
                <weak_warning descr="THETA(3) (V) is never used">(0, 50)</weak_warning> ; V
                $OMEGA BLOCK(2)
                0.1 ; IIV CL
                0.01 <weak_warning descr="ETA(2) (IIV V) is never used">0.1</weak_warning> ; IIV V
                $OMEGA 0.2 ; IIV KA
                $SIGMA 0.04

                $PROBLEM second: its own parameters; THETA(I) turns off the unused check for THETA only
                $PK
                DO WHILE (I .LE. 2)
                  X = THETA(I)
                ENDDO
                Y1 = <error descr="THETA(5) is not defined: $THETA of this problem defines 2 THETAs">THETA(5)</error>
                $THETA 1 2
                $OMEGA <weak_warning descr="ETA(1) is never used">0.1</weak_warning>
                $SIGMA <weak_warning descr="EPS(1) is never used">1</weak_warning>

                $PROBLEM third: estimates from a model specification file
                $MSFI run1.msf
                $PK
                CL = THETA(9)
                """);
        myFixture.checkHighlighting(false, false, true);
    }

    public void testUnknownOptionQuickFix() {
        myFixture.enableInspections(new NonmemUnknownOptionInspection());
        myFixture.configureByText("run.ctl", "$EST METHOD=1 MAXEVL<caret>=9999\n");
        List<String> fixes = myFixture.getAllQuickFixes().stream().map(IntentionAction::getText).toList();
        assertContainsElements(fixes, "Change to 'MAXEVALS'");
        myFixture.launchAction(myFixture.findSingleIntention("Change to 'MAXEVALS'"));
        myFixture.checkResult("$EST METHOD=1 MAXEVALS=9999\n");
    }

    public void testOptionSuggestions() {
        assertEquals("MAXEVALS", me.yuge.nonmem.completion.NonmemKeywords.suggestOptions("ESTIMATION", "MAXEVL").get(0));
        assertEquals("SIGDIGITS", me.yuge.nonmem.completion.NonmemKeywords.suggestOptions("ESTIMATION", "SIGDGI").get(0));
        assertEquals("METHOD", me.yuge.nonmem.completion.NonmemKeywords.suggestOptions("ESTIMATION", "MEHTOD").get(0));
        assertEmpty(me.yuge.nonmem.completion.NonmemKeywords.suggestOptions("ESTIMATION", "XYZXYZ"));
    }

    public void testQuickDocumentation() {
        myFixture.configureByText("run.ctl", """
                $PROBLEM doc
                $PK
                CL = THE<caret>TA(2)
                $THETA (0, 5) ; KA
                (0, 16.9, 100) FIX ; CL
                """);
        String doc = docAtCaret();
        assertTrue(doc, doc.contains("THETA(2)"));
        assertTrue(doc, doc.contains("<b>CL</b>"));
        assertTrue(doc, doc.contains("16.9"));
        assertTrue(doc, doc.contains("Upper bound"));
        assertTrue(doc, doc.contains("Fixed"));
        assertTrue(doc, doc.contains("line 5"));
    }

    public void testQuickDocumentationForEtaInBlockAndRecord() {
        myFixture.configureByText("run.ctl", """
                $PROBLEM doc
                $PK
                CL = EXP(ETA(<caret>2))
                $OMEGA BLOCK(2)
                0.1 ; IIV CL
                0.01 0.2 ; IIV V
                """);
        String doc = docAtCaret();
        assertTrue(doc, doc.contains("IIV V"));
        assertTrue(doc, doc.contains("0.2"));
        assertTrue(doc, doc.contains("BLOCK(2), row 2"));

        myFixture.configureByText("run2.ctl", "$PROBLEM doc\n$EST<caret>IMATION METHOD=1\n");
        String recordDoc = docAtCaret();
        assertTrue(recordDoc, recordDoc.contains("$ESTIMATION"));
        assertTrue(recordDoc, recordDoc.contains("Estimation step"));
    }

    public void testCompletionUsesParametersOfCurrentProblem() {
        myFixture.configureByText("run.ctl", """
                $PROBLEM first
                $PK
                CL = THETA(1)
                $THETA 1 2 3
                $PROBLEM second
                $PK
                CL = THE<caret>
                $THETA 4 ; only one
                """);
        myFixture.completeBasic();
        List<String> items = myFixture.getLookupElementStrings();
        assertNotNull(items);
        assertContainsElements(items, "THETA(1)");
        assertDoesntContain(items, "THETA(2)", "THETA(3)");
    }

    // ------------------------------------------------------------------------------------------ helpers

    private @NotNull String docAtCaret() {
        var provider = new NonmemDocumentationProvider();
        int offset = myFixture.getCaretOffset();
        PsiElement context = myFixture.getFile().findElementAt(offset);
        PsiElement element = provider.getCustomDocumentationElement(myFixture.getEditor(), myFixture.getFile(), context, offset);
        assertNotNull("no documentation element at caret", element);
        String doc = provider.generateDoc(element, context);
        assertNotNull(doc);
        return doc;
    }
}
