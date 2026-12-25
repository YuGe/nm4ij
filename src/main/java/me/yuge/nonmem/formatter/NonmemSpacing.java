package me.yuge.nonmem.formatter;

import com.intellij.formatting.Spacing;
import com.intellij.lang.ASTNode;
import com.intellij.psi.PsiComment;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiErrorElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.codeStyle.CodeStyleSettings;
import com.intellij.psi.codeStyle.CommonCodeStyleSettings;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.TokenSet;
import me.yuge.nonmem.NonmemLanguage;
import me.yuge.nonmem.psi.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Set;

import static me.yuge.nonmem.psi.NonmemTypes.*;

/**
 * Spaces in a control stream:
 * <ul>
 *   <li>records: {@code $NAME}, then the elements separated by a single space; '=' of options
 *       ({@code METHOD=1}, {@code IGNORE=@}, {@code SID=DROP}) without spaces;</li>
 *   <li>abbreviated code ($PK, $ERROR, ...): operators, commas and parentheses as configured.</li>
 * </ul>
 * Spaces inside an element ({@code (0,  1)}, the $PROBLEM title) are kept, and so are those before a comment,
 * except for trailing comments of consecutive lines, which are aligned (see {@link NonmemCommentAlignment}).
 * Line breaks are always kept: between elements they separate lines, inside a statement they follow '&'.
 */
final class NonmemSpacing {
    private static final TokenSet ADDITIVE = TokenSet.create(OP_PLUS, OP_MINUS);
    private static final TokenSet MULTIPLICATIVE = TokenSet.create(OP_MUL, OP_QUOTIENT);
    private static final TokenSet COMPARISON = TokenSet.create(LOGIC_OP, COMPARE_OP);
    private static final Set<String> EQUALITY = Set.of(".EQ.", ".NE.", ".EQN.", ".NEN.", "==", "/=");

    private final CommonCodeStyleSettings common;
    private final NonmemCodeStyleSettings custom;

    private final NonmemCommentAlignment comments;

    NonmemSpacing(@NotNull CodeStyleSettings settings, @NotNull NonmemCommentAlignment comments) {
        this.comments = comments;
        this.common = settings.getCommonSettings(NonmemLanguage.INSTANCE);
        this.custom = settings.getCustomSettings(NonmemCodeStyleSettings.class);
    }

    @NotNull NonmemCommentAlignment comments() {
        return comments;
    }

    @Nullable Spacing get(@NotNull ASTNode parent, @NotNull ASTNode node1, @NotNull ASTNode node2) {
        PsiElement p = parent.getPsi();
        PsiElement c1 = node1.getPsi();
        PsiElement c2 = node2.getPsi();
        // Aligned trailing comments: one space, the alignment adds the rest.
        if (c2 instanceof PsiComment && comments.isAligned(node2)) return spaces(true);
        if (c1 instanceof PsiComment || c2 instanceof PsiComment) return null;
        if (c1 instanceof PsiErrorElement || c2 instanceof PsiErrorElement) return null;
        IElementType t1 = node1.getElementType();
        IElementType t2 = node2.getElementType();

        // "$ EST" -> "$EST"
        if (p instanceof PsiFile) return t1 == DOLLAR && c2 instanceof NonmemRecord ? spaces(false) : null;
        // Record name and elements separated by one space ("-1" of a bare signed number stays together).
        if (p instanceof NonmemRecord) return t1 == OP_MINUS ? null : spaces(true);
        // Options: METHOD=1, IGNORE=@, SID=DROP, FILE=sdtab001
        if (p instanceof NonmemNamedParam && (t1 == OP_ASSIGN || t2 == OP_ASSIGN)) return spaces(false);
        // Statements on one line, e.g. a one-line "IF (c) X = 1" inside a block.
        if ((p instanceof NonmemAbbrCodeIf || p instanceof NonmemAbbrCodeDoWhile)
                && NonmemBlock.isStatement(c1) && NonmemBlock.isStatement(c2)) {
            return spaces(true);
        }

        if (p instanceof NonmemAbbrCodeEquation) {
            if (t1 == OP_ASSIGN || t2 == OP_ASSIGN) return spaces(common.SPACE_AROUND_ASSIGNMENT_OPERATORS);
            return null;
        }
        if (p instanceof NonmemAbbrCodePlusExpr && (ADDITIVE.contains(t1) || ADDITIVE.contains(t2))) {
            return spaces(common.SPACE_AROUND_ADDITIVE_OPERATORS);
        }
        if (p instanceof NonmemAbbrCodeMulExpr && (MULTIPLICATIVE.contains(t1) || MULTIPLICATIVE.contains(t2))) {
            return spaces(common.SPACE_AROUND_MULTIPLICATIVE_OPERATORS);
        }
        if (p instanceof NonmemAbbrCodePowerExpr && (t1 == OP_POWER || t2 == OP_POWER)) {
            return spaces(custom.SPACE_AROUND_POWER_OPERATOR);
        }
        if (p instanceof NonmemAbbrCodeCompareExpr) {
            ASTNode op = COMPARISON.contains(t1) ? node1 : COMPARISON.contains(t2) ? node2 : null;
            if (op == null) return null;
            boolean equality = EQUALITY.contains(op.getText().toUpperCase(Locale.ROOT));
            return spaces(equality ? common.SPACE_AROUND_EQUALITY_OPERATORS : common.SPACE_AROUND_RELATIONAL_OPERATORS);
        }
        if ((p instanceof NonmemAbbrCodeAndExpr || p instanceof NonmemAbbrCodeOrExpr) && (t1 == LOGIC_OP || t2 == LOGIC_OP)) {
            return spaces(common.SPACE_AROUND_LOGICAL_OPERATORS);
        }
        if (p instanceof NonmemAbbrCodeUnaryExpr && ADDITIVE.contains(t1)) {
            return spaces(common.SPACE_AROUND_UNARY_OPERATOR);
        }
        if (p instanceof NonmemAbbrCodeFunction || p instanceof NonmemAbbrCodeVariable || p instanceof NonmemAbbrCodeCall) {
            if (t2 == LEFT_PAREN) return spaces(common.SPACE_BEFORE_METHOD_CALL_PARENTHESES);
            if (t1 == LEFT_PAREN || t2 == RIGHT_PAREN) return spaces(common.SPACE_WITHIN_METHOD_CALL_PARENTHESES);
            return comma(t1, t2);
        }
        if (p instanceof NonmemAbbrCodeParenthesis && (t1 == LEFT_PAREN || t2 == RIGHT_PAREN)) {
            return spaces(common.SPACE_WITHIN_PARENTHESES);
        }
        if (p instanceof NonmemAbbrCodeIf || p instanceof NonmemAbbrCodeDoWhile) {
            boolean isIf = p instanceof NonmemAbbrCodeIf;
            if (t2 == LEFT_PAREN) {
                return spaces(isIf ? common.SPACE_BEFORE_IF_PARENTHESES : common.SPACE_BEFORE_WHILE_PARENTHESES);
            }
            if (t1 == LEFT_PAREN || t2 == RIGHT_PAREN) {
                return spaces(isIf ? common.SPACE_WITHIN_IF_PARENTHESES : common.SPACE_WITHIN_WHILE_PARENTHESES);
            }
            if (t1 == RIGHT_PAREN && "THEN".equalsIgnoreCase(node2.getText())) return spaces(true);
            if ("ELSE".equalsIgnoreCase(node1.getText()) && "IF".equalsIgnoreCase(node2.getText())) return spaces(true);
        }
        return null;
    }

    private @Nullable Spacing comma(@NotNull IElementType t1, @NotNull IElementType t2) {
        if (t2 == COMMA) return spaces(common.SPACE_BEFORE_COMMA);
        if (t1 == COMMA) return spaces(common.SPACE_AFTER_COMMA);
        return null;
    }

    private @NotNull Spacing spaces(boolean space) {
        int n = space ? 1 : 0;
        return Spacing.createSpacing(n, n, 0, true, common.KEEP_BLANK_LINES_IN_CODE);
    }

}
