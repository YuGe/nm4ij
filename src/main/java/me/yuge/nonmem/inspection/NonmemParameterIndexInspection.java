package me.yuge.nonmem.inspection;

import com.intellij.codeInspection.LocalInspectionTool;
import com.intellij.codeInspection.ProblemsHolder;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementVisitor;
import me.yuge.nonmem.model.NonmemModelSymbols;
import me.yuge.nonmem.psi.NonmemAbbrCodeVariable;
import me.yuge.nonmem.psi.NonmemVisitor;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Reports THETA(n), ETA(n), EPS(n) / ERR(n) not defined by $THETA, $OMEGA, $SIGMA of the same problem,
 * and COM(n) beyond $ABBR COMRES=n. NM-TRAN would reject these; this finds them before a run.
 */
public class NonmemParameterIndexInspection extends LocalInspectionTool {
    private static final Map<String, String> RECORD = Map.of(
            NonmemModelSymbols.THETA, "$THETA", NonmemModelSymbols.ETA, "$OMEGA", NonmemModelSymbols.EPS, "$SIGMA");

    @Override
    public @NotNull PsiElementVisitor buildVisitor(@NotNull ProblemsHolder holder, boolean isOnTheFly) {
        return new NonmemVisitor() {
            @Override
            public void visitAbbrCodeVariable(@NotNull NonmemAbbrCodeVariable variable) {
                int index = NonmemModelSymbols.constantIndex(variable);
                if (index < 0) return; // computed index, e.g. THETA(I)
                NonmemModelSymbols symbols = NonmemModelSymbols.of(variable);
                if (symbols.usesMsfi) return; // estimates come from the model specification file

                PsiElement name = variable.getFirstChild();
                String kind = NonmemModelSymbols.kindOf(variable);
                if (kind != null) {
                    int defined = symbols.parameters(kind).size();
                    // A problem without any $THETA (etc.) is not checked, e.g. one that reuses estimates.
                    if (defined > 0 && (index < 1 || index > defined)) {
                        holder.registerProblem(variable, String.format("%s is not defined: %s of this problem defines %d %s",
                                variable.getText(), RECORD.get(kind), defined, defined == 1 ? kind : kind + "s"));
                    }
                } else if (name != null && "COM".equalsIgnoreCase(name.getText())
                        && symbols.comres >= 0 && (index < 1 || index > symbols.comres)) {
                    holder.registerProblem(variable,
                            String.format("%s exceeds $ABBR COMRES=%d", variable.getText(), symbols.comres));
                }
            }
        };
    }
}
