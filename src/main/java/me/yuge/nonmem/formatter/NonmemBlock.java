package me.yuge.nonmem.formatter;

import com.intellij.formatting.*;
import com.intellij.lang.ASTNode;
import com.intellij.psi.PsiComment;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiErrorElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiWhiteSpace;
import com.intellij.psi.TokenType;
import com.intellij.psi.formatter.common.AbstractBlock;
import com.intellij.psi.util.PsiUtilCore;
import me.yuge.nonmem.psi.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Formatting block of a NONMEM control stream. Spaces inside a line are handled by {@link NonmemSpacing}
 * (operators in abbreviated code only). Indentation:
 * <ul>
 *   <li>statements of $PK, $ERROR, ... start in column 1, the body of IF/THEN and DOWHILE is indented;</li>
 *   <li>IF / ELSE / ELSE IF / ENDIF and DOWHILE / ENDDO line up;</li>
 *   <li>lines continued with '&' get the continuation indent;</li>
 *   <li>records: if an element follows {@code $NAME} on the same line, further lines line up with it
 *       ({@code $INPUT ID TIME} → under {@code ID}); otherwise ({@code $THETA} alone, or followed only by a
 *       comment) and for {@code $OMEGA BLOCK(n)} / {@code DIAGONAL(n)} further lines start in column 1;</li>
 *   <li>verbatim code ('"' lines) always stays in column 1, as NM-TRAN requires;</li>
 *   <li>trailing comments of consecutive lines of a record are aligned, see {@link NonmemCommentAlignment}.</li>
 * </ul>
 */
public class NonmemBlock extends AbstractBlock {
    /** Keywords that line up with the IF / DOWHILE they belong to. */
    private static final Set<String> BLOCK_KEYWORDS = Set.of("IF", "ELSE", "ENDIF", "END", "DOWHILE", "DO", "ENDDO");

    private final Indent indent;
    private final NonmemSpacing spacing;
    /**
     * Records whose first element is on the line of the record name: shared by that element and everything
     * after it, so that further lines line up with the first element. Null otherwise.
     */
    private final @Nullable Alignment itemAlignment;

    NonmemBlock(@NotNull ASTNode node, @Nullable Indent indent, @Nullable Alignment alignment,
                @NotNull NonmemSpacing spacing) {
        super(node, null, alignment);
        this.indent = indent;
        this.spacing = spacing;
        this.itemAlignment = node.getPsi() instanceof NonmemRecord && alignsWithFirstElement(node)
                ? Alignment.createAlignment() : null;
    }

    /**
     * {@code $INPUT ID ...}: true. False for {@code $THETA} alone, {@code $THETA ; comment}, and for a block
     * {@code $OMEGA BLOCK(2)} / {@code DIAGONAL(n)}: its matrix rows start in column 1.
     */
    private static boolean alignsWithFirstElement(@NotNull ASTNode record) {
        ASTNode name = record.getFirstChildNode();
        for (ASTNode n = name == null ? null : name.getTreeNext(); n != null; n = n.getTreeNext()) {
            if (n.getTextLength() == 0) continue;
            if (n.getElementType() == TokenType.WHITE_SPACE) {
                if (n.textContains('\n')) return false;
                continue;
            }
            PsiElement first = n.getPsi();
            return !(first instanceof PsiComment) // a comment runs to the end of the line
                    && !(first instanceof NonmemOmegaIntParam);
        }
        return false;
    }

    @Override
    protected List<Block> buildChildren() {
        PsiElement parent = myNode.getPsi();
        List<Block> blocks = new ArrayList<>();
        boolean aligned = false; // from the first element on (the record name is not aligned)
        for (ASTNode child = myNode.getFirstChildNode(); child != null; child = child.getTreeNext()) {
            if (child.getElementType() == TokenType.WHITE_SPACE || child.getTextLength() == 0) continue;
            PsiElement psi = child.getPsi();
            if (itemAlignment != null && !aligned && !isFirstChild(parent, psi) && !(psi instanceof PsiComment)) {
                aligned = true;
            }
            Alignment alignment = spacing.comments().alignmentOf(child); // trailing comments of consecutive lines
            if (alignment == null && aligned) alignment = itemAlignment;
            blocks.add(new NonmemBlock(child, childIndent(parent, psi), alignment, spacing));
        }
        return blocks;
    }

    private static @NotNull Indent childIndent(@NotNull PsiElement parent, @NotNull PsiElement child) {
        if (child instanceof NonmemAbbrCodeVerbatim || PsiUtilCore.getElementType(child) == NonmemTypes.VERBATIM) return Indent.getAbsoluteNoneIndent();
        // The first child starts where its parent starts, the parent's indent applies.
        if (parent instanceof PsiFile || isFirstChild(parent, child)) return Indent.getNoneIndent();
        // Records: further lines start in column 1, unless aligned with the first element (itemAlignment).
        if (parent instanceof NonmemRecord) return Indent.getNoneIndent();
        if (parent instanceof NonmemAbbrCodeIf || parent instanceof NonmemAbbrCodeDoWhile) {
            if (child.getFirstChild() == null && BLOCK_KEYWORDS.contains(child.getText().toUpperCase(Locale.ROOT))) {
                return Indent.getNoneIndent();
            }
            return isStatement(child) ? Indent.getNormalIndent() : Indent.getContinuationIndent();
        }
        // Inside a statement, a line can only start in a continued line ('&'). The formatter measures the indent
        // from the closest block starting a line, i.e. the statement, so every nested child needs it.
        if (isInsideStatement(parent)) return Indent.getContinuationIndent();
        return Indent.getNoneIndent();
    }

    private static boolean isFirstChild(@NotNull PsiElement parent, @NotNull PsiElement child) {
        PsiElement first = parent.getFirstChild();
        while (first instanceof PsiWhiteSpace || (first != null && first.getTextLength() == 0)) {
            first = first.getNextSibling();
        }
        return first == child;
    }

    private static boolean isInsideStatement(@NotNull PsiElement element) {
        for (PsiElement e = element; e != null && !(e instanceof NonmemRecord) && !(e instanceof PsiFile); e = e.getParent()) {
            if (isStatement(e)) return true;
        }
        return false;
    }

    private static boolean isCodeRecord(@NotNull PsiElement record) {
        return record instanceof NonmemPkRecord || record instanceof NonmemDesRecord || record instanceof NonmemErrorRecord
                || record instanceof NonmemPredRecord || record instanceof NonmemCodeRecord;
    }

    static boolean isStatement(@NotNull PsiElement element) {
        return element instanceof NonmemAbbrCodeEquation || element instanceof NonmemAbbrCodeIf
                || element instanceof NonmemAbbrCodeDoWhile || element instanceof NonmemAbbrCodeCall
                || element instanceof NonmemAbbrCodeExit || element instanceof PsiErrorElement
                || element instanceof PsiComment;
    }

    @Override
    public Indent getIndent() {
        return indent;
    }

    @Override
    public @Nullable Spacing getSpacing(@Nullable Block child1, @NotNull Block child2) {
        if (!(child1 instanceof NonmemBlock b1) || !(child2 instanceof NonmemBlock b2)) return null;
        return spacing.get(myNode, b1.getNode(), b2.getNode());
    }

    /** Indent of a new line typed (Enter) inside this block. */
    @Override
    public @NotNull ChildAttributes getChildAttributes(int newChildIndex) {
        PsiElement psi = myNode.getPsi();
        if (itemAlignment != null) return new ChildAttributes(Indent.getNoneIndent(), itemAlignment);
        boolean indented = psi instanceof NonmemAbbrCodeIf || psi instanceof NonmemAbbrCodeDoWhile;
        return new ChildAttributes(indented ? Indent.getNormalIndent() : Indent.getNoneIndent(), null);
    }

    /** A line typed (Enter) after a record line continues the record, aligned with its first element if any. */
    @Override
    public boolean isIncomplete() {
        return itemAlignment != null || super.isIncomplete();
    }

    @Override
    public boolean isLeaf() {
        return myNode.getFirstChildNode() == null;
    }
}
