package me.yuge.nonmem.inspection;

import com.intellij.codeInspection.LocalInspectionTool;
import com.intellij.codeInspection.ProblemsHolder;
import com.intellij.psi.PsiComment;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementVisitor;
import com.intellij.psi.PsiWhiteSpace;
import com.intellij.psi.util.PsiUtilCore;
import me.yuge.nonmem.completion.NonmemKeywords;
import me.yuge.nonmem.model.NonmemModelSymbols;
import me.yuge.nonmem.psi.*;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Reports $TABLE items that are neither a $INPUT data item, a variable of the model, nor an output NONMEM
 * computes (PRED, CWRES, ETA1, ...). Problems with verbatim Fortran code or without abbreviated code are
 * not checked, as their variables are not all known.
 */
public class NonmemUndefinedTableItemInspection extends LocalInspectionTool {
    /** Names that are always available: reserved PK/error variables, data items and NONMEM outputs. */
    private static final Set<String> BUILT_IN = Stream.of(NonmemKeywords.TABLE_ITEMS, NonmemKeywords.PK_RESERVED,
                    NonmemKeywords.ERROR_RESERVED, NonmemKeywords.DATA_ITEMS)
            .flatMap(java.util.Collection::stream)
            .collect(Collectors.toUnmodifiableSet());

    @Override
    public @NotNull PsiElementVisitor buildVisitor(@NotNull ProblemsHolder holder, boolean isOnTheFly) {
        return new NonmemVisitor() {
            @Override
            public void visitTableRecord(@NotNull NonmemTableRecord record) {
                NonmemModelSymbols symbols = NonmemModelSymbols.of(record);
                if (!symbols.hasCode || symbols.hasVerbatim) return;
                for (PsiElement item = record.getFirstChild().getNextSibling(); item != null; item = item.getNextSibling()) {
                    if (!isItem(item)) continue;
                    String name = item.getText();
                    if (isDefined(name, symbols)) continue;
                    holder.registerProblem(item, "'" + name + "' is not defined: not a $INPUT item, a variable of the model or a NONMEM output");
                }
            }
        };
    }

    /** Plain names ("CL", "ID"); options (FILE=..., NOPRINT is a plain name but a known option) are skipped. */
    private static boolean isItem(@NotNull PsiElement element) {
        if (element instanceof PsiWhiteSpace || element instanceof PsiComment || element instanceof NonmemOptionParam) return false;
        if (element instanceof NonmemInputReservedParam || element instanceof NonmemPkReservedParam
                || element instanceof NonmemErrorReservedParam) {
            return true;
        }
        return PsiUtilCore.getElementType(element) == NonmemTypes.ID && !NonmemKeywords.isKnownOption("TABLE", element.getText());
    }

    private static boolean isDefined(@NotNull String name, @NotNull NonmemModelSymbols symbols) {
        String upper = name.toUpperCase(Locale.ROOT);
        return BUILT_IN.contains(upper) || NonmemKeywords.isTableEta(upper) || symbols.definitionOf(upper) != null
                || symbols.inputItems.stream().anyMatch(upper::equalsIgnoreCase)
                || symbols.variables.stream().anyMatch(upper::equalsIgnoreCase);
    }
}
