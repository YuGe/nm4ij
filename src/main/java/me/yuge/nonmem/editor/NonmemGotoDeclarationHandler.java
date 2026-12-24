package me.yuge.nonmem.editor;

import com.intellij.codeInsight.navigation.actions.GotoDeclarationHandler;
import com.intellij.openapi.editor.Editor;
import com.intellij.psi.PsiElement;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.psi.util.PsiUtilCore;
import me.yuge.nonmem.model.NonmemModelSymbols;
import me.yuge.nonmem.model.NonmemModelSymbols.Parameter;
import me.yuge.nonmem.psi.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Go to Declaration (Ctrl+click / Ctrl+B), within the problem of the element:
 * <ul>
 *   <li>THETA(n), ETA(n), EPS(n) → its initial estimate in $THETA / $OMEGA / $SIGMA;</li>
 *   <li>COM(n) → its first assignment;</li>
 *   <li>a name in the code, in $TABLE or in IGNORE=/ACCEPT= → its $INPUT item, its $ABBR DECLARE,
 *       or its first assignment.</li>
 * </ul>
 */
public class NonmemGotoDeclarationHandler implements GotoDeclarationHandler {
    @Override
    public PsiElement @Nullable [] getGotoDeclarationTargets(@Nullable PsiElement source, int offset, Editor editor) {
        if (source == null || !(source.getContainingFile() instanceof NonmemFile)) return null;
        PsiElement target = target(source);
        // Already at the declaration (e.g. the first assignment itself): nothing to go to.
        if (target == null || PsiTreeUtil.isAncestor(target, source, false)) return null;
        return new PsiElement[]{target};
    }

    private static @Nullable PsiElement target(@NotNull PsiElement source) {
        PsiElement parent = source.getParent();
        if (parent == null) return null;

        // THETA(2): the name or the index literal
        NonmemAbbrCodeVariable variable = PsiTreeUtil.getParentOfType(source, NonmemAbbrCodeVariable.class, false);
        if (variable != null && (parent == variable || parent.getParent() == variable)) {
            return parameterTarget(variable);
        }

        if (!isName(source)) return null;
        // KA, IPRED, ID are parsed as reserved names: the name is the reserved parameter node.
        PsiElement name = parent instanceof NonmemPkReservedParam || parent instanceof NonmemErrorReservedParam
                || parent instanceof NonmemInputReservedParam ? parent : source;
        PsiElement context = name.getParent();
        boolean isReference = context instanceof NonmemAbbrCodeReference
                || (context instanceof NonmemAbbrCodeFunction && context.getFirstChild() == name) // DOSE(I)
                || context instanceof NonmemTableRecord
                || (context instanceof NonmemDataNamedParam && context.getFirstChild() != name); // IGNORE=(STN.EQ.1)
        return isReference ? NonmemModelSymbols.of(name).definitionOf(name.getText()) : null;
    }

    private static @Nullable PsiElement parameterTarget(@NotNull NonmemAbbrCodeVariable variable) {
        int index = NonmemModelSymbols.constantIndex(variable);
        if (index < 1) return null;
        NonmemModelSymbols symbols = NonmemModelSymbols.of(variable);
        String kind = NonmemModelSymbols.kindOf(variable);
        if (kind != null) {
            Parameter parameter = symbols.parameter(kind, index);
            if (parameter == null) return null;
            return parameter.value() != null ? parameter.value() : parameter.record(); // SAME block: the record
        }
        PsiElement name = variable.getFirstChild();
        return name != null && "COM".equalsIgnoreCase(name.getText()) ? symbols.comAssignment(index) : null;
    }

    private static boolean isName(@NotNull PsiElement leaf) {
        return PsiUtilCore.getElementType(leaf) == NonmemTypes.ID;
    }
}
