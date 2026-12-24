package me.yuge.nonmem.template;

import com.intellij.codeInsight.template.TemplateActionContext;
import com.intellij.codeInsight.template.TemplateContextType;
import com.intellij.psi.PsiComment;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import me.yuge.nonmem.model.NonmemPsiUtil;
import me.yuge.nonmem.psi.NonmemFile;
import org.jetbrains.annotations.NotNull;

/** Live template contexts: anywhere in a control stream, or only in abbreviated code ($PK, $ERROR, ...). */
public abstract class NonmemTemplateContextType extends TemplateContextType {
    protected NonmemTemplateContextType(@NotNull String presentableName) {
        super(presentableName);
    }

    @Override
    public boolean isInContext(@NotNull TemplateActionContext context) {
        PsiFile file = context.getFile();
        if (!(file instanceof NonmemFile)) return false;
        int offset = context.getStartOffset();
        PsiElement element = file.findElementAt(Math.max(0, offset - 1));
        if (PsiTreeUtil.getParentOfType(element, PsiComment.class, false) != null) return false;
        return appliesAt(file, offset);
    }

    protected abstract boolean appliesAt(@NotNull PsiFile file, int offset);

    /** Records and model skeletons: anywhere outside comments. */
    public static final class Any extends NonmemTemplateContextType {
        public Any() {
            super("NONMEM");
        }

        @Override
        protected boolean appliesAt(@NotNull PsiFile file, int offset) {
            return true;
        }
    }

    /** Statements: inside $PK, $ERROR, $DES, $PRED, $INFN, ... */
    public static final class Code extends NonmemTemplateContextType {
        public Code() {
            super("NONMEM abbreviated code");
        }

        @Override
        protected boolean appliesAt(@NotNull PsiFile file, int offset) {
            return NonmemPsiUtil.isInCode(file, offset);
        }
    }
}
