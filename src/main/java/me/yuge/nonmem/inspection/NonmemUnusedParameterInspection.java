package me.yuge.nonmem.inspection;

import com.intellij.codeInspection.InspectionManager;
import com.intellij.codeInspection.LocalInspectionTool;
import com.intellij.codeInspection.ProblemDescriptor;
import com.intellij.codeInspection.ProblemHighlightType;
import com.intellij.psi.PsiFile;
import me.yuge.nonmem.model.NonmemModelSymbols;
import me.yuge.nonmem.model.NonmemModelSymbols.Parameter;
import me.yuge.nonmem.psi.NonmemFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Reports THETA, ETA and EPS whose initial estimate is defined but that no abbreviated code of the problem uses,
 * e.g. a parameter left over after removing a covariate. The initial value is shown as unused (grey).
 */
public class NonmemUnusedParameterInspection extends LocalInspectionTool {
    @Override
    public ProblemDescriptor @Nullable [] checkFile(@NotNull PsiFile file, @NotNull InspectionManager manager, boolean isOnTheFly) {
        if (!(file instanceof NonmemFile)) return null;
        List<ProblemDescriptor> problems = new ArrayList<>();
        for (NonmemModelSymbols symbols : NonmemModelSymbols.problems(file)) {
            if (symbols.usesMsfi || !symbols.hasCode) continue;
            for (String kind : List.of(NonmemModelSymbols.THETA, NonmemModelSymbols.ETA, NonmemModelSymbols.EPS)) {
                if (symbols.hasComputedIndex(kind)) continue; // THETA(I): usages unknown
                for (Parameter parameter : symbols.parameters(kind)) {
                    if (parameter.value() == null || symbols.isUsed(kind, parameter.index())) continue;
                    String name = kind + "(" + parameter.index() + ")";
                    String label = parameter.label().isEmpty() ? "" : " (" + parameter.label() + ")";
                    problems.add(manager.createProblemDescriptor(parameter.value(), name + label + " is never used",
                            isOnTheFly, null, ProblemHighlightType.LIKE_UNUSED_SYMBOL));
                }
            }
        }
        return problems.toArray(ProblemDescriptor.EMPTY_ARRAY);
    }
}
