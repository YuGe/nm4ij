package me.yuge.nonmem.psi;

import com.intellij.psi.tree.TokenSet;

import static me.yuge.nonmem.psi.NonmemTypes.*;

public final class NonmemTokenSets {
    /**
     * Tokens the parser skips. A '&' line continuation (with an optional trailing comment) is skipped like a
     * comment, so a statement may go on on the next line; it is not whitespace because it contains text.
     */
    public static final TokenSet COMMENTS = TokenSet.create(COMMENT, LINE_CONTINUATION);
    public static final TokenSet STRINGS = TokenSet.create(STRING);
    public static final TokenSet NUMBERS = TokenSet.create(NUMBER, TABLE_FORMAT);
    public static final TokenSet PARENTHESES = TokenSet.create(LEFT_PAREN, RIGHT_PAREN);
    public static final TokenSet OPERATORS = TokenSet.create(
            OP_ASSIGN, OP_PLUS, OP_MINUS, OP_MUL, OP_POWER, OP_QUOTIENT, LOGIC_OP, COMPARE_OP);

    private NonmemTokenSets() {
    }
}
