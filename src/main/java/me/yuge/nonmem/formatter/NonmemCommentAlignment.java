package me.yuge.nonmem.formatter;

import com.intellij.formatting.Alignment;
import com.intellij.lang.ASTNode;
import com.intellij.psi.PsiComment;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiWhiteSpace;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.psi.util.PsiUtilCore;
import me.yuge.nonmem.psi.NonmemRecord;
import me.yuge.nonmem.psi.NonmemTypes;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Trailing comments ({@code (0, 5) ; CL}) on consecutive lines of the same record form a group; the comments of
 * a group are aligned in one column, one space after the longest line. A blank line, a line without a trailing
 * comment, a whole-line comment or another record ends a group. A single trailing comment keeps its spacing.
 */
final class NonmemCommentAlignment {
    private final Map<ASTNode, Alignment> alignments = new HashMap<>();

    NonmemCommentAlignment(@NotNull PsiFile file) {
        int[] lineStarts = lineStarts(file.getText());
        List<PsiComment> group = new ArrayList<>();
        NonmemRecord groupRecord = null;
        int groupLine = -2;
        for (PsiComment comment : PsiTreeUtil.findChildrenOfType(file, PsiComment.class)) {
            PsiElement code = codeBefore(comment);
            if (code == null) continue; // whole-line comment: does not end a group by itself, the line gap does
            NonmemRecord record = PsiTreeUtil.getParentOfType(code, NonmemRecord.class, false);
            int line = line(lineStarts, comment.getTextRange().getStartOffset());
            if (record == null || record != groupRecord || line != groupLine + 1) {
                close(group);
                group = new ArrayList<>();
                groupRecord = record;
            }
            group.add(comment);
            groupLine = line;
        }
        close(group);
    }

    /** The alignment shared by the comments of {@code node}'s group, or null if it is not in a group. */
    @Nullable Alignment alignmentOf(@NotNull ASTNode node) {
        return alignments.get(node);
    }

    boolean isAligned(@NotNull ASTNode node) {
        return alignments.containsKey(node);
    }

    private void close(@NotNull List<PsiComment> group) {
        if (group.size() < 2) return;
        // Backward shift: a longer line further down moves the comments above to its column too.
        Alignment alignment = Alignment.createAlignment(true);
        for (PsiComment comment : group) alignments.put(comment.getNode(), alignment);
    }

    /** The last code leaf before {@code comment} on the same line, or null for a whole-line comment. */
    private static @Nullable PsiElement codeBefore(@NotNull PsiComment comment) {
        if (PsiUtilCore.getElementType(comment) != NonmemTypes.COMMENT) return null; // not '&' continuations
        PsiElement prev = PsiTreeUtil.prevLeaf(comment);
        if (prev instanceof PsiWhiteSpace) {
            if (prev.textContains('\n')) return null;
            prev = PsiTreeUtil.prevLeaf(prev);
        }
        return prev == null || prev instanceof PsiComment || prev.getTextLength() == 0 ? null : prev;
    }

    private static int[] lineStarts(@NotNull CharSequence text) {
        List<Integer> starts = new ArrayList<>(List.of(0));
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') starts.add(i + 1);
        }
        return starts.stream().mapToInt(Integer::intValue).toArray();
    }

    private static int line(int @NotNull [] lineStarts, int offset) {
        int index = Arrays.binarySearch(lineStarts, offset);
        return index >= 0 ? index : -index - 2;
    }
}
