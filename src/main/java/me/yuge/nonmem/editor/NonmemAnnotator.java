package me.yuge.nonmem.editor;

import com.intellij.lang.annotation.AnnotationHolder;
import com.intellij.lang.annotation.Annotator;
import com.intellij.lang.annotation.HighlightSeverity;
import com.intellij.openapi.editor.colors.TextAttributesKey;
import com.intellij.psi.PsiComment;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiWhiteSpace;
import com.intellij.psi.util.PsiUtilCore;
import me.yuge.nonmem.psi.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class NonmemAnnotator implements Annotator {
    @Override
    public void annotate(@NotNull PsiElement element, @NotNull AnnotationHolder holder) {
        if (element instanceof PsiWhiteSpace || element instanceof PsiComment) return;

        TextAttributesKey key = getKey(element);
        if (key != null) {
            holder.newSilentAnnotation(HighlightSeverity.INFORMATION).textAttributes(key).create();
        }
    }

    private static @Nullable TextAttributesKey getKey(@NotNull PsiElement element) {
        PsiElement parent = element.getParent();
        boolean isFirstChild = parent != null && parent.getFirstChild() == element;

        if (parent instanceof NonmemRecord && isFirstChild) return NonmemSyntaxHighlighter.RECORD;
        if (parent instanceof NonmemFileParam) return NonmemSyntaxHighlighter.STRING;
        if (parent instanceof NonmemDataFormatParam && !isFirstChild && element.getNextSibling() != null) {
            return NonmemSyntaxHighlighter.NUMBER; // e.g. (2F10.0,3E12.4)
        }
        if (parent instanceof NonmemProblemRecord) return NonmemSyntaxHighlighter.STRING;
        if (parent instanceof NonmemNamedParam && !isFirstChild
                && PsiUtilCore.getElementType(element) == NonmemTypes.ID) {
            return NonmemSyntaxHighlighter.STRING;
        }
        if (parent instanceof NonmemInputReservedParam) return NonmemSyntaxHighlighter.INPUT;
        if (parent instanceof NonmemPkReservedParam) return NonmemSyntaxHighlighter.PK;
        if (parent instanceof NonmemErrorReservedParam) return NonmemSyntaxHighlighter.ERROR;
        if (parent instanceof NonmemAbbrCodeVariable && isFirstChild) return NonmemSyntaxHighlighter.CODE_VARIABLE;
        if (parent instanceof NonmemAbbrCodeFunction && isFirstChild) return NonmemSyntaxHighlighter.CODE_FUNCTION;
        return null;
    }
}
