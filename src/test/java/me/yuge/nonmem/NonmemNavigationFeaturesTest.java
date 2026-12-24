package me.yuge.nonmem;

import com.intellij.codeInsight.template.TemplateActionContext;
import com.intellij.codeInsight.template.impl.TemplateImpl;
import com.intellij.codeInsight.template.impl.TemplateManagerImpl;
import com.intellij.codeInsight.template.impl.TemplateState;
import com.intellij.ide.structureView.StructureViewModel;
import com.intellij.ide.structureView.StructureViewTreeElement;
import com.intellij.ide.structureView.TreeBasedStructureViewBuilder;
import com.intellij.lang.folding.FoldingDescriptor;
import com.intellij.openapi.actionSystem.IdeActions;
import com.intellij.psi.PsiElement;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import me.yuge.nonmem.editor.NonmemFoldingBuilder;
import me.yuge.nonmem.editor.NonmemGotoDeclarationHandler;
import me.yuge.nonmem.inspection.NonmemUndefinedTableItemInspection;
import me.yuge.nonmem.psi.NonmemInitialValue;
import me.yuge.nonmem.structure.NonmemStructureViewFactory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Go to declaration, folding, structure view, live templates and undefined $TABLE items. */
public class NonmemNavigationFeaturesTest extends BasePlatformTestCase {
    private static final String MODEL = """
            $PROBLEM navigation
            $INPUT ID TIME AMT DV WT STN
            $DATA data.csv IGNORE=@ IGNORE=(STN.EQ.1)
            $ABBR COMRES=1
            $ABBR DECLARE DOSE(10)
            $PK
            TVCL = THETA(1)*(WT/70)**0.75
            CL = TVCL*EXP(ETA(1))
            V = THETA(2)*EXP(ETA(2))
            COM(1) = CL
            DOSE(1) = AMT
            X = COM(1) + DOSE(1) + TVCL
            $ERROR
            IPRED = F
            Y = IPRED + EPS(1)
            $THETA (0, 5) ; CL
            (0, 50) ; V
            $OMEGA BLOCK(2)
            0.1 ; IIV CL
            0.01 0.2 ; IIV V
            $SIGMA 0.04
            $TABLE ID TIME CL IPRED NOPRINT FILE=sdtab
            """;

    // ------------------------------------------------------------------------------------------ 6. declaration

    public void testGotoParameters() {
        assertEquals("(0, 50)", targetText("V = THETA(2)", "V = THETA(<caret>2)"));
        assertEquals("(0, 50)", targetText("V = THETA(2)", "V = THE<caret>TA(2)"));
        assertEquals("0.2", targetText("EXP(ETA(2))", "EXP(ET<caret>A(2))"));
        assertEquals("0.04", targetText("IPRED + EPS(1)", "IPRED + EP<caret>S(1)"));
        assertEquals("COM(1)", targetText("X = COM(1)", "X = CO<caret>M(1)"));
    }

    public void testGotoVariables() {
        // first assignment, $INPUT item, $ABBR DECLARE
        assertTargetAt("+ TVCL", "+ TV<caret>CL", MODEL.indexOf("TVCL = THETA"));
        assertTargetAt("(WT/70)", "(W<caret>T/70)", MODEL.indexOf("WT STN"));
        assertTargetAt("DOSE(1) + TVCL", "DO<caret>SE(1) + TVCL", MODEL.indexOf("DOSE(10)"));
        // $TABLE and IGNORE=(...)
        assertTargetAt("TIME CL IPRED", "TIME C<caret>L IPRED", MODEL.indexOf("CL = TVCL"));
        assertTargetAt("$TABLE ID", "$TABLE I<caret>D", MODEL.indexOf("ID TIME AMT"));
        assertTargetAt("(STN.EQ.1)", "(ST<caret>N.EQ.1)", MODEL.indexOf("STN\n"));
        // the declaration itself: nowhere to go
        assertNull(target("TVCL = THETA", "TV<caret>CL = THETA"));
    }

    public void testGotoDeclarationAction() {
        configure("V = THETA(2)", "V = THETA(<caret>2)");
        myFixture.performEditorAction(IdeActions.ACTION_GOTO_DECLARATION);
        assertEquals(MODEL.indexOf("(0, 50)"), myFixture.getCaretOffset());
    }

    // ------------------------------------------------------------------------------------------ 7. folding, structure

    public void testFolding() {
        myFixture.configureByText("run.ctl", """
                ; Model description
                ; second line
                $PROBLEM folding
                $PK
                IF (A .GT. 1) THEN
                  X = 1
                ENDIF
                IF (A .GT. 2) X = 2
                $THETA (0, 1)
                $OMEGA 0.1
                0.2
                """);
        List<String> folds = new ArrayList<>();
        var document = myFixture.getEditor().getDocument();
        for (FoldingDescriptor d : new NonmemFoldingBuilder().buildFoldRegions(myFixture.getFile(), document, false)) {
            folds.add(document.getText(d.getRange()).replace("\n", "\\n") + " => " + d.getPlaceholderText());
        }
        assertSameElements(folds,
                "\\nIF (A .GT. 1) THEN\\n  X = 1\\nENDIF\\nIF (A .GT. 2) X = 2 =>  …", // $PK body
                "\\n  X = 1\\n =>  … ",                                               // IF block
                "\\n0.2 =>  …",                                                        // $OMEGA
                "; Model description\\n; second line => ; Model description …");    // comments
        // the editor accepts the regions (properly nested)
        com.intellij.testFramework.EditorTestUtil.buildInitialFoldingsInBackground(myFixture.getEditor());
        assertEquals(4, myFixture.getEditor().getFoldingModel().getAllFoldRegions().length);
    }

    public void testStructureView() {
        myFixture.configureByText("run.ctl", """
                $PROBLEM first model
                $PK
                CL = THETA(1)
                $THETA (0, 5) ; CL
                (0, 50) ; V
                $OMEGA BLOCK(2)
                0.1 0.01 0.2
                $EST METHOD=COND INTER ; comment
                $PROBLEM second
                $THETA 1
                """);
        StructureViewModel model = structureModel();
        assertEquals("""
                $PROBLEM first model
                  $PK
                  $THETA (0, 5)
                    THETA(1) CL
                    THETA(2) V
                  $OMEGA BLOCK(2)
                    ETA(1) BLOCK(2), row 1
                    ETA(2) BLOCK(2), row 2
                  $EST METHOD=COND INTER
                $PROBLEM second
                  $THETA 1
                    THETA(1)
                """, tree(model.getRoot(), ""));

        myFixture.getEditor().getCaretModel().moveToOffset(myFixture.getFile().getText().indexOf("(0, 50)") + 2);
        assertInstanceOf(model.getCurrentEditorElement(), NonmemInitialValue.class);
        model.dispose();
    }

    // ------------------------------------------------------------------------------------------ 8. live templates

    public void testTemplateExpansion() {
        TemplateManagerImpl.setTemplateTesting(getTestRootDisposable());
        myFixture.configureByText("run.ctl", "$PROBLEM t\n$PK\nifthen<caret>\n");
        myFixture.performEditorAction(IdeActions.ACTION_EXPAND_LIVE_TEMPLATE_BY_TAB);
        myFixture.type("CL .GT. 1");
        TemplateState state = TemplateManagerImpl.getTemplateState(myFixture.getEditor());
        assertNotNull(state);
        state.gotoEnd(false);
        myFixture.checkResult("$PROBLEM t\n$PK\nIF (CL .GT. 1) THEN\n  <caret>\nENDIF\n");
    }

    public void testRecordTemplateInsertsDollar() {
        TemplateManagerImpl.setTemplateTesting(getTestRootDisposable());
        myFixture.configureByText("run.ctl", "$PROBLEM t\ncov<caret>\n");
        myFixture.performEditorAction(IdeActions.ACTION_EXPAND_LIVE_TEMPLATE_BY_TAB);
        myFixture.checkResult("$PROBLEM t\n$COVARIANCE PRINT=E UNCONDITIONAL<caret>\n");
    }

    public void testTemplateContexts() {
        myFixture.configureByText("run.ctl", "$PROBLEM t\n$PK\nCL = 1\n<caret>\n");
        assertContainsElements(applicableTemplates(), "ifthen", "iiv", "errcomb", "est", "adv2");
        myFixture.configureByText("run2.ctl", "$PROBLEM t\n$THETA (0, 1)\n<caret>\n");
        List<String> outsideCode = applicableTemplates();
        assertContainsElements(outsideCode, "est", "sdtab", "adv2");
        assertDoesntContain(outsideCode, "ifthen", "iiv");
    }

    // ------------------------------------------------------------------------------------------ 9. $TABLE items

    public void testUndefinedTableItems() {
        myFixture.enableInspections(new NonmemUndefinedTableItemInspection());
        myFixture.configureByText("run.ctl", """
                $PROBLEM table
                $INPUT ID TIME AMT DV WT
                $PK
                CL = THETA(1)*EXP(ETA(1))
                $ERROR
                IPRED = F
                Y = IPRED + EPS(1)
                $THETA 1
                $OMEGA 0.1
                $SIGMA 0.1
                $TABLE ID TIME WT CL IPRED PRED CWRES NPDE ETA1 MDV <warning descr="'CLL' is not defined: not a $INPUT item, a variable of the model or a NONMEM output">CLL</warning> NOPRINT ONEHEADER FILE=sdtab
                $TABLE ETAS(1:LAST) FORMAT=s1PE11.4 FILE=patab

                $PROBLEM verbatim code may define anything
                $PK
                "      X = 1
                $TABLE ID X
                """);
        myFixture.checkHighlighting(true, false, false);
    }

    // ------------------------------------------------------------------------------------------ helpers

    /** Configures MODEL with {@code withCaret} in place of {@code original}. */
    private void configure(@NotNull String original, @NotNull String withCaret) {
        assertTrue(original, MODEL.contains(original));
        assertEquals("withCaret must be original plus <caret>", original, withCaret.replace("<caret>", ""));
        myFixture.configureByText("run.ctl", MODEL.replace(original, withCaret));
    }

    private @Nullable PsiElement target(@NotNull String original, @NotNull String withCaret) {
        configure(original, withCaret);
        int offset = myFixture.getCaretOffset();
        PsiElement[] targets = new NonmemGotoDeclarationHandler().getGotoDeclarationTargets(
                myFixture.getFile().findElementAt(offset), offset, myFixture.getEditor());
        return targets == null || targets.length == 0 ? null : targets[0];
    }

    private @Nullable String targetText(@NotNull String original, @NotNull String withCaret) {
        PsiElement target = target(original, withCaret);
        return target == null ? null : target.getText();
    }

    private void assertTargetAt(@NotNull String original, @NotNull String withCaret, int expectedOffset) {
        PsiElement target = target(original, withCaret);
        assertNotNull(withCaret, target);
        assertEquals(withCaret, expectedOffset, target.getTextRange().getStartOffset());
    }

    private @NotNull StructureViewModel structureModel() {
        var builder = (TreeBasedStructureViewBuilder) new NonmemStructureViewFactory().getStructureViewBuilder(myFixture.getFile());
        assertNotNull(builder);
        return builder.createStructureViewModel(myFixture.getEditor());
    }

    private static @NotNull String tree(@NotNull StructureViewTreeElement element, @NotNull String indent) {
        StringBuilder sb = new StringBuilder();
        for (var child : element.getChildren()) {
            var presentation = child.getPresentation();
            sb.append(indent).append(presentation.getPresentableText());
            if (presentation.getLocationString() != null) sb.append(' ').append(presentation.getLocationString());
            sb.append('\n').append(tree((StructureViewTreeElement) child, indent + "  "));
        }
        return sb.toString();
    }

    private @NotNull List<String> applicableTemplates() {
        return TemplateManagerImpl.listApplicableTemplates(
                        TemplateActionContext.expanding(myFixture.getFile(), myFixture.getEditor()))
                .stream().map(TemplateImpl::getKey).toList();
    }
}
