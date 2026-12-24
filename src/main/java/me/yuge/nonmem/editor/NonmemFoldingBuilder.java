package me.yuge.nonmem.editor;

import com.intellij.lang.ASTNode;
import com.intellij.lang.folding.FoldingBuilderEx;
import com.intellij.lang.folding.FoldingDescriptor;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.util.TextRange;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.psi.PsiComment;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiWhiteSpace;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.psi.util.PsiUtilCore;
import me.yuge.nonmem.psi.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Code folding:
 * <ul>
 *   <li>a record spanning several lines folds after its first line: {@code $THETA …}, {@code $INPUT ID TIME …};</li>
 *   <li>IF ... THEN / DOWHILE blocks fold their body: {@code IF (A .GT. 1) THEN … ENDIF};</li>
 *   <li>two or more consecutive comment lines fold to the first one.</li>
 * </ul>
 */
public class NonmemFoldingBuilder extends FoldingBuilderEx implements DumbAware {
    private static final String ELLIPSIS = " …";

    @Override
    public FoldingDescriptor @NotNull [] buildFoldRegions(@NotNull PsiElement root, @NotNull Document document, boolean quick) {
        List<FoldingDescriptor> descriptors = new ArrayList<>();
        for (NonmemRecord record : PsiTreeUtil.getChildrenOfTypeAsList(root, NonmemRecord.class)) {
            addRecord(record, document, descriptors);
        }
        for (PsiElement block : PsiTreeUtil.findChildrenOfAnyType(root, NonmemAbbrCodeIf.class, NonmemAbbrCodeDoWhile.class)) {
            addBlock(block, document, descriptors);
        }
        addComments(root, document, descriptors);
        return descriptors.toArray(FoldingDescriptor.EMPTY_ARRAY);
    }

    /** From the end of the record's first line to the end of the record. */
    private static void addRecord(@NotNull NonmemRecord record, @NotNull Document document, @NotNull List<FoldingDescriptor> out) {
        TextRange range = record.getTextRange();
        int firstLine = document.getLineNumber(range.getStartOffset());
        if (document.getLineNumber(range.getEndOffset()) == firstLine) return;
        int start = document.getLineEndOffset(firstLine);
        add(out, record.getNode(), start, range.getEndOffset(), ELLIPSIS);
    }

    /** Body of "IF (c) THEN ... ENDIF" / "DOWHILE (c) ... ENDDO": from the end of the header to the end keyword. */
    private static void addBlock(@NotNull PsiElement block, @NotNull Document document, @NotNull List<FoldingDescriptor> out) {
        PsiElement header = block instanceof NonmemAbbrCodeIf ? childWithText(block, "THEN") : firstChildOfType(block, NonmemTypes.RIGHT_PAREN);
        PsiElement end = lastSignificantChild(block);
        if (header == null || end == null) return;
        if (end.getText().equalsIgnoreCase("IF") || end.getText().equalsIgnoreCase("DO")) { // END IF / END DO
            PsiElement endKeyword = PsiTreeUtil.skipWhitespacesAndCommentsBackward(end);
            if (endKeyword != null) end = endKeyword;
        }
        if (!isBlockEnd(end) || document.getLineNumber(header.getTextRange().getEndOffset())
                == document.getLineNumber(end.getTextRange().getStartOffset())) {
            return;
        }
        add(out, block.getNode(), header.getTextRange().getEndOffset(), end.getTextRange().getStartOffset(), " … ");
    }

    /** Runs of whole-line comments (not comments after code) with the same parent. */
    private static void addComments(@NotNull PsiElement root, @NotNull Document document, @NotNull List<FoldingDescriptor> out) {
        PsiComment first = null;
        PsiComment last = null;
        for (PsiComment comment : PsiTreeUtil.findChildrenOfType(root, PsiComment.class)) {
            if (PsiUtilCore.getElementType(comment) != NonmemTypes.COMMENT || !startsLine(comment)) {
                addCommentRun(first, last, document, out);
                first = last = null;
                continue;
            }
            if (last != null && last.getParent() == comment.getParent() && isNextLine(last, comment)) {
                last = comment;
            } else {
                addCommentRun(first, last, document, out);
                first = last = comment;
            }
        }
        addCommentRun(first, last, document, out);
    }

    private static void addCommentRun(@Nullable PsiComment first, @Nullable PsiComment last, @NotNull Document document,
                                      @NotNull List<FoldingDescriptor> out) {
        if (first == null || last == null || first == last) return;
        String placeholder = StringUtil.shortenTextWithEllipsis(first.getText().trim(), 60, 0) + ELLIPSIS;
        add(out, first.getNode(), first.getTextRange().getStartOffset(), last.getTextRange().getEndOffset(), placeholder);
    }

    private static boolean startsLine(@NotNull PsiComment comment) {
        PsiElement prev = PsiTreeUtil.prevLeaf(comment);
        return prev == null || (prev instanceof PsiWhiteSpace && prev.textContains('\n'));
    }

    /** {@code next} is on the line right after {@code comment}. */
    private static boolean isNextLine(@NotNull PsiComment comment, @NotNull PsiComment next) {
        PsiElement between = comment.getNextSibling();
        return between instanceof PsiWhiteSpace && between.getNextSibling() == next
                && StringUtil.countChars(between.getText(), '\n') == 1;
    }

    private static void add(@NotNull List<FoldingDescriptor> out, @NotNull ASTNode node, int start, int end, @NotNull String placeholder) {
        if (end > start) out.add(new FoldingDescriptor(node, new TextRange(start, end), null, placeholder));
    }

    private static @Nullable PsiElement childWithText(@NotNull PsiElement parent, @NotNull String text) {
        for (PsiElement child = parent.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child.getFirstChild() == null && child.getText().equalsIgnoreCase(text)) return child;
        }
        return null;
    }

    private static @Nullable PsiElement firstChildOfType(@NotNull PsiElement parent, @NotNull com.intellij.psi.tree.IElementType type) {
        for (PsiElement child = parent.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (PsiUtilCore.getElementType(child) == type) return child;
        }
        return null;
    }

    private static @Nullable PsiElement lastSignificantChild(@NotNull PsiElement parent) {
        PsiElement last = parent.getLastChild();
        return last instanceof PsiWhiteSpace || last instanceof PsiComment ? PsiTreeUtil.skipWhitespacesAndCommentsBackward(last) : last;
    }

    private static boolean isBlockEnd(@NotNull PsiElement element) {
        String text = element.getText();
        return text.equalsIgnoreCase("ENDIF") || text.equalsIgnoreCase("ENDDO") || text.equalsIgnoreCase("END");
    }

    @Override
    public @Nullable String getPlaceholderText(@NotNull ASTNode node) {
        return ELLIPSIS;
    }

    @Override
    public boolean isCollapsedByDefault(@NotNull ASTNode node) {
        return false;
    }
}
