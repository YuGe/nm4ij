package me.yuge.nonmem;

import com.intellij.testFramework.ParsingTestCase;

public class NonmemParsingTest extends ParsingTestCase {
    public NonmemParsingTest() {
        super("", "ctl", true, new NonmemParserDefinition());
    }

    /** Synthetic, typical control streams (src/test/testData/exampleN.ctl). */
    public void testExample1() {
        doTest(true, true);
    }

    public void testExample2() {
        doTest(true, true);
    }

    public void testExample3() {
        doTest(true, true);
    }

    /** Constructs that used to break the parser. */
    public void testSyntax() {
        doTest(true, true);
    }

    /** Real-world constructs: lower case, extra records, unknown options, CALL/EXIT, INF, precedence. */
    public void testExtended() {
        doTest(true, true);
    }

    /** Broken code: each bad line becomes one error and parsing continues with the next record. */
    public void testRecovery() {
        doTest(true);
    }

    @Override
    protected String getTestDataPath() {
        return "src/test/testData";
    }

    @Override
    protected boolean includeRanges() {
        return true;
    }
}
