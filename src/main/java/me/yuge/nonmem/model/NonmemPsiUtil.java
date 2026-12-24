package me.yuge.nonmem.model;

import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.psi.util.PsiUtilCore;
import me.yuge.nonmem.completion.NonmemKeywords;
import me.yuge.nonmem.psi.NonmemTypes;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class NonmemPsiUtil {
    private NonmemPsiUtil() {
    }

    /**
     * Full name of the record containing {@code element} ("ESTIMATION" for "$EST ..."), found by scanning back
     * to the last '$'. Works on incomplete code that is not (yet) parsed into a record.
     */
    public static @Nullable String recordOf(@NotNull PsiElement element) {
        for (PsiElement leaf = PsiTreeUtil.prevLeaf(element); leaf != null; leaf = PsiTreeUtil.prevLeaf(leaf)) {
            if (PsiUtilCore.getElementType(leaf) == NonmemTypes.DOLLAR) {
                PsiElement name = PsiTreeUtil.nextLeaf(leaf);
                return name == null ? null : NonmemKeywords.resolveRecord(name.getText());
            }
        }
        return null;
    }

    /** Full name of the record at {@code offset} of {@code file}, see {@link #recordOf(PsiElement)}. */
    public static @Nullable String recordAt(@NotNull PsiFile file, int offset) {
        PsiElement element = file.findElementAt(Math.max(0, Math.min(offset, file.getTextLength() - 1)));
        return element == null ? null : recordOf(element);
    }

    /** True inside the abbreviated code of $PK, $ERROR, $DES, $PRED, $INFN, ... */
    public static boolean isInCode(@NotNull PsiFile file, int offset) {
        String record = recordAt(file, offset);
        return record != null && NonmemKeywords.CODE_RECORDS.contains(record);
    }
}
