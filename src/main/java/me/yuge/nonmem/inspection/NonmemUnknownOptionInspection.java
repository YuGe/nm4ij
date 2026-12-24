package me.yuge.nonmem.inspection;

import com.intellij.codeInspection.LocalInspectionTool;
import com.intellij.codeInspection.LocalQuickFix;
import com.intellij.codeInspection.ProblemDescriptor;
import com.intellij.codeInspection.ProblemsHolder;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementVisitor;
import com.intellij.psi.impl.source.tree.LeafPsiElement;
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
                LocalQuickFix[] fixes = NonmemKeywords.suggestOptions(recordFullName, name.getText()).stream()
                        .map(RenameOptionFix::new)
                        .toArray(LocalQuickFix[]::new);
                holder.registerProblem(name, "Unknown $" + recordFullName + " option '" + name.getText() + "'", fixes);
            }
        };
    }

    /** Alt+Enter: "Change to 'MAXEVALS'". */
    private static final class RenameOptionFix implements LocalQuickFix {
        private final String option;

        RenameOptionFix(@NotNull String option) {
            this.option = option;
        }

        @Override
        public @NotNull String getName() {
            return "Change to '" + option + "'";
        }

        @Override
        public @NotNull String getFamilyName() {
            return "Change option name";
        }

        @Override
        public void applyFix(@NotNull Project project, @NotNull ProblemDescriptor descriptor) {
            if (descriptor.getPsiElement() instanceof LeafPsiElement leaf) leaf.replaceWithText(option);
        }
    }

    private static boolean hasValue(@NotNull NonmemOptionParam option) {
        for (PsiElement child = option.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (PsiUtilCore.getElementType(child) == NonmemTypes.OP_ASSIGN) return true;
        }
        return false;
    }
}
