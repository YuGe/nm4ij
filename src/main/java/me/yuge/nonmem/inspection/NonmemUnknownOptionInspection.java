package me.yuge.nonmem.inspection;

import com.intellij.codeInspection.LocalInspectionTool;
import com.intellij.codeInspection.ProblemsHolder;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementVisitor;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.psi.util.PsiUtilCore;
import me.yuge.nonmem.completion.NonmemKeywords;
import me.yuge.nonmem.psi.NonmemOptionParam;
import me.yuge.nonmem.psi.NonmemRecord;
import me.yuge.nonmem.psi.NonmemTypes;
import me.yuge.nonmem.psi.NonmemVisitor;
import org.jetbrains.annotations.NotNull;

/**
 * Reports option names NM-TRAN does not know, e.g. {@code $ESTIMATION MAXEVL=9999}.
 * The parser accepts any option so that a typo does not break the rest of the record.
 */
public class NonmemUnknownOptionInspection extends LocalInspectionTool {
    @Override
    public @NotNull PsiElementVisitor buildVisitor(@NotNull ProblemsHolder holder, boolean isOnTheFly) {
        return new NonmemVisitor() {
            @Override
            public void visitOptionParam(@NotNull NonmemOptionParam option) {
                NonmemRecord record = PsiTreeUtil.getParentOfType(option, NonmemRecord.class);
                PsiElement recordName = record == null ? null : record.getFirstChild();
                String recordFullName = recordName == null ? null : NonmemKeywords.resolveRecord(recordName.getText());
                if (recordFullName == null || !NonmemKeywords.isOptionChecked(recordFullName)) return;

                // In $TABLE a bare name is a data item to output, only NAME=value is an option.
                if (recordFullName.equals("TABLE") && !hasValue(option)) return;

                PsiElement name = option.getFirstChild();
                if (name == null || NonmemKeywords.isKnownOption(recordFullName, name.getText())) return;
                holder.registerProblem(name, "Unknown $" + recordFullName + " option '" + name.getText() + "'");
            }
        };
    }

    private static boolean hasValue(@NotNull NonmemOptionParam option) {
        for (PsiElement child = option.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (PsiUtilCore.getElementType(child) == NonmemTypes.OP_ASSIGN) return true;
        }
        return false;
    }
}
