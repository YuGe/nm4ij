package me.yuge.nonmem;

import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import me.yuge.nonmem.inspection.NonmemUnknownOptionInspection;

public class NonmemInspectionTest extends BasePlatformTestCase {
    @Override
    protected void setUp() throws Exception {
        super.setUp();
        myFixture.enableInspections(new NonmemUnknownOptionInspection());
    }

    public void testUnknownOptions() {
        myFixture.configureByText("run.ctl", """
                $PROBLEM test
                $DATA data.csv IGNORE=@ REWIND <weak_warning descr="Unknown $DATA option 'REWINDX'">REWINDX</weak_warning>
                $SUBROUTINE ADVAN13 TOL=6 <weak_warning descr="Unknown $SUBROUTINES option 'ADVAN99'">ADVAN99</weak_warning>
                $PK
                CL = THETA(1)
                $ERROR
                Y = F
                $THETA (0, 1)
                $EST METH=COND INTER SIGDIG=3 MAXEVAL=9999 AUTO=1 <weak_warning descr="Unknown $ESTIMATION option 'MAXEVL'">MAXEVL</weak_warning>=9999
                $COV UNCOND MATRIX=R
                $TABLE ID CL ETAS(1:LAST) NOPRINT FILE=run.tab <weak_warning descr="Unknown $TABLE option 'FROMAT'">FROMAT</weak_warning>=s1PE11.4
                $SCATTERPLOT PRED VS DV
                """);
        myFixture.checkHighlighting(false, false, true);
    }

    /** Typical models must not get false warnings from any NONMEM inspection. */
    public void testNoWarningsInExampleModels() throws Exception {
        myFixture.enableInspections(new me.yuge.nonmem.inspection.NonmemParameterIndexInspection(),
                new me.yuge.nonmem.inspection.NonmemUnusedParameterInspection(),
                new me.yuge.nonmem.inspection.NonmemUndefinedTableItemInspection());
        for (String name : new String[]{"example1.ctl", "example2.ctl", "example3.ctl"}) {
            String text = java.nio.file.Files.readString(java.nio.file.Path.of("src/test/testData", name));
            myFixture.configureByText(name, text);
            var warnings = myFixture.doHighlighting(com.intellij.lang.annotation.HighlightSeverity.WEAK_WARNING).stream()
                    .filter(info -> info.getDescription() != null && (info.getDescription().startsWith("Unknown")
                            || info.getDescription().contains("not defined") || info.getDescription().contains("never used")
                            || info.getDescription().contains("exceeds") || info.getDescription().contains("is not defined")))
                    .map(info -> info.getDescription())
                    .toList();
            assertEmpty(name + ": " + warnings, warnings);
        }
    }
}
