package me.yuge.nonmem;

import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.psi.codeStyle.CodeStyleManager;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

public class NonmemFormatterTest extends BasePlatformTestCase {
    private void doTest(String before, String after) {
        myFixture.configureByText("run.ctl", before);
        reformat();
        myFixture.checkResult(after);
    }

    public void testIndentation() {
        doTest("""
                $PROBLEM format
                $INPUT ID TIME DV AMT
                NATION BW
                $PK
                    TVKA    = THETA(1)   ; one space around '=', comment spacing kept
                    CL      = THETA(2)*EXP(ETA(1)) &
                  * (WT/70)**0.75
                IF (CL.GT.1) THEN
                X = 1
                    ; comment in block
                IF (X.EQ.1) THEN
                Y = 2
                ELSE IF (X.EQ.2) THEN
                Y = 3
                ELSE
                Y = 4
                      ENDIF
                  ENDIF
                DOWHILE (I.LT.3)
                I = I + 1
                ENDDO
                "  REAL*8 TMP
                $ERROR
                  IPRED = F
                $THETA
                (0, 1)  ; KA
                      (0, 10) ; CL
                $OMEGA 0.1
                0.2
                """, """
                $PROBLEM format
                $INPUT ID TIME DV AMT
                       NATION BW
                $PK
                TVKA = THETA(1)   ; one space around '=', comment spacing kept
                CL = THETA(2)*EXP(ETA(1)) &
                    *(WT/70)**0.75
                IF (CL .GT. 1) THEN
                  X = 1
                  ; comment in block
                  IF (X .EQ. 1) THEN
                    Y = 2
                  ELSE IF (X .EQ. 2) THEN
                    Y = 3
                  ELSE
                    Y = 4
                  ENDIF
                ENDIF
                DOWHILE (I .LT. 3)
                  I = I + 1
                ENDDO
                "  REAL*8 TMP
                $ERROR
                IPRED = F
                $THETA
                (0, 1)  ; KA
                (0, 10) ; CL
                $OMEGA 0.1
                       0.2
                """);
    }

    public void testOperatorSpacing() {
        doTest("""
                $PK
                TVCL=THETA(1) * ( WT / 70 ) ** 0.75
                CL    =   TVCL * EXP (ETA(1))
                KA = - LOG(0.5)/MAX( TLAG ,0.1 )
                Y1   = 1
                Y2=2
                IF (Y1 .EQ. 1) THEN
                  Y3    =    3
                ENDIF
                IF(DV.EQ.0.AND.TIME>=24)  THEN
                  W=SQRT(THETA(2)**2+THETA(3)**2*IPRED**2)
                ELSE  IF(  A .NE.B.OR..NOT.C ) THEN
                  W=1
                ENDIF
                DOWHILE(I<=N)
                  I=I+1
                ENDDO
                CALL SIMETA (ETA)
                Y = F &
                  +EPS(1)
                $EST METHOD=1 INTER
                $OMEGA -0.05
                """, """
                $PK
                TVCL = THETA(1)*(WT/70)**0.75
                CL = TVCL*EXP(ETA(1))
                KA = -LOG(0.5)/MAX(TLAG, 0.1)
                Y1 = 1
                Y2 = 2
                IF (Y1 .EQ. 1) THEN
                  Y3 = 3
                ENDIF
                IF (DV .EQ. 0 .AND. TIME >= 24) THEN
                  W = SQRT(THETA(2)**2 + THETA(3)**2*IPRED**2)
                ELSE IF (A .NE. B .OR. .NOT.C) THEN
                  W = 1
                ENDIF
                DOWHILE (I <= N)
                  I = I + 1
                ENDDO
                CALL SIMETA(ETA)
                Y = F &
                    + EPS(1)
                $EST METHOD=1 INTER
                $OMEGA -0.05
                """);
    }

    /** Elements after $NAME are separated by one space, option '=' has no spaces. */
    public void testRecordElementSpacing() {
        doTest("""
                $ PROBLEM   my   model
                $INPUT ID   TIME  SID = DROP
                $DATA   data.csv   IGNORE = @  ACCEPT = (CYCLE.GT.1)
                $SUBROUTINE   ADVAN2    TRANS2   TOL =6
                $PK   CL = THETA(1)
                IF (CL .GT. 1)   X = 1
                IF (CL .GT. 2) THEN
                  IF (X .GT. 1)    Y = 2
                ENDIF
                $THETA  (0,  1)    (0, 10)   ; comment kept
                $OMEGA   BLOCK(2)    0.1
                0.01   0.1
                $EST   METHOD = COND   INTER   MAXEVAL= 9999
                $TABLE   ID  TIME   NOPRINT
                         FILE = sdtab   FORMAT = s1PE11.4
                """, """
                $PROBLEM my   model
                $INPUT ID TIME SID=DROP
                $DATA data.csv IGNORE=@ ACCEPT=(CYCLE.GT.1)
                $SUBROUTINE ADVAN2 TRANS2 TOL=6
                $PK CL = THETA(1)
                    IF (CL .GT. 1) X = 1
                    IF (CL .GT. 2) THEN
                      IF (X .GT. 1) Y = 2
                    ENDIF
                $THETA (0,  1) (0, 10)   ; comment kept
                $OMEGA BLOCK(2) 0.1
                0.01 0.1
                $EST METHOD=COND INTER MAXEVAL=9999
                $TABLE ID TIME NOPRINT
                       FILE=sdtab FORMAT=s1PE11.4
                """);
    }

    /** Further lines of $TABLE line up with its first item; other records start in column 1. */
    public void testTableItemsAligned() {
        doTest("""
                $INPUT ID TIME
                    DV AMT
                $TABLE ID TIME DV
                  IPRED CWRES ; comment
                            NOPRINT ONEHEADER FILE=sdtab001
                $TABLE  ID ETAS(1:LAST)
                FIRSTONLY
                $TABLE
                  ID TIME
                    NOPRINT
                """, """
                $INPUT ID TIME
                       DV AMT
                $TABLE ID TIME DV
                       IPRED CWRES ; comment
                       NOPRINT ONEHEADER FILE=sdtab001
                $TABLE ID ETAS(1:LAST)
                       FIRSTONLY
                $TABLE
                ID TIME
                NOPRINT
                """);
    }

    /** Trailing comments of consecutive lines of a record are aligned one space after the longest line. */
    public void testTrailingCommentsAligned() {
        doTest("""
                $THETA
                (0, 5) ; CL
                (0, 50)    ; V
                (0, 1.2) ; KA

                (0, 3)    ; a single comment keeps its spacing
                $PK
                CL = THETA(1) ; clearance
                V = THETA(2)          ; volume
                ; a whole-line comment ends the group
                KA = THETA(3)   ; absorption
                IF (CL .GT. 1) THEN
                  X = 1 ; in a block
                  YY = 22 ; next line
                ENDIF
                $OMEGA 0.1 ; IIV CL
                0.2 ; IIV V
                $SIGMA 0.04   ; proportional
                $EST METHOD=1 ; another record: not aligned with $SIGMA
                """, """
                $THETA
                (0, 5)   ; CL
                (0, 50)  ; V
                (0, 1.2) ; KA

                (0, 3)    ; a single comment keeps its spacing
                $PK
                CL = THETA(1) ; clearance
                V = THETA(2)  ; volume
                ; a whole-line comment ends the group
                KA = THETA(3)   ; absorption
                IF (CL .GT. 1) THEN
                  X = 1   ; in a block
                  YY = 22 ; next line
                ENDIF
                $OMEGA 0.1 ; IIV CL
                       0.2 ; IIV V
                $SIGMA 0.04   ; proportional
                $EST METHOD=1 ; another record: not aligned with $SIGMA
                """);
    }

    /** $OMEGA / $SIGMA BLOCK(n) and DIAGONAL(n): the matrix rows start in column 1, other records still align. */
    public void testBlockRowsNotIndented() {
        doTest("""
                $OMEGA BLOCK(2)
                       0.1           ; IIV CL
                  0.02 0.1      ; IIV V
                $OMEGA BLOCK(2) FIX
                    0.1
                    0.01 0.1
                $SIGMA DIAGONAL(2) 0.04
                  0.01
                $OMEGA 0.1
                0.2
                $OMEGA BLOCK(1) SAME
                """, """
                $OMEGA BLOCK(2)
                0.1      ; IIV CL
                0.02 0.1 ; IIV V
                $OMEGA BLOCK(2) FIX
                0.1
                0.01 0.1
                $SIGMA DIAGONAL(2) 0.04
                0.01
                $OMEGA 0.1
                       0.2
                $OMEGA BLOCK(1) SAME
                """);
    }

    /** Nothing (or only a comment) after $NAME: further lines start in column 1. */
    public void testRecordWithoutFirstElement() {
        doTest("""
                $THETA ; initial values
                  (0, 1)  ; KA
                    (0, 10) ; CL
                $INPUT
                   ID TIME
                      DV
                """, """
                $THETA  ; initial values
                (0, 1)  ; KA
                (0, 10) ; CL
                $INPUT
                ID TIME
                DV
                """);
    }

    public void testEnterAfterRecordAligns() {
        myFixture.configureByText("run.ctl", """
                $INPUT ID TIME<caret>
                """);
        myFixture.type("\nDV");
        myFixture.checkResult("""
                $INPUT ID TIME
                       DV<caret>
                """);
    }

    public void testEnterInsideTableAligns() {
        myFixture.configureByText("run.ctl", """
                $TABLE ID TIME<caret>
                """);
        myFixture.type("\nDV");
        myFixture.checkResult("""
                $TABLE ID TIME
                       DV<caret>
                """);
    }

    /** '"' verbatim code must stay in column 1, also inside an IF block. */
    public void testVerbatimInsideBlockStaysInColumnOne() {
        doTest("""
                $PK
                IF (NEWIND.LT.2) THEN
                "  CALL MYSUB
                X = 1
                ENDIF
                """, """
                $PK
                IF (NEWIND .LT. 2) THEN
                "  CALL MYSUB
                  X = 1
                ENDIF
                """);
    }

    /** Reformatting the example models keeps them valid and is stable (a second run changes nothing). */
    public void testModelsStayValidAndStable() throws Exception {
        for (String name : new String[]{"example1.ctl", "example2.ctl", "example3.ctl", "syntax.ctl", "extended.ctl"}) {
            String text = java.nio.file.Files.readString(java.nio.file.Path.of("src/test/testData", name));
            myFixture.configureByText(name, text);
            reformat();
            String once = myFixture.getEditor().getDocument().getText();
            assertEquals(name + ": only whitespace may change",
                    text.replaceAll("\\s+", ""), once.replaceAll("\\s+", ""));
            assertEmpty(name, com.intellij.psi.util.PsiTreeUtil.findChildrenOfType(
                    myFixture.getFile(), com.intellij.psi.PsiErrorElement.class));
            reformat();
            assertEquals(name, once, myFixture.getEditor().getDocument().getText());
        }
    }

    private void reformat() {
        WriteCommandAction.writeCommandAction(getProject())
                .run(() -> CodeStyleManager.getInstance(getProject()).reformat(myFixture.getFile()));
    }

    public void testEnterInsideIfBlockIndents() {
        myFixture.configureByText("run.ctl", """
                $PK
                IF (A.GT.1) THEN<caret>
                ENDIF
                """);
        myFixture.type("\nX = 1");
        myFixture.checkResult("""
                $PK
                IF (A.GT.1) THEN
                  X = 1<caret>
                ENDIF
                """);
    }
}
