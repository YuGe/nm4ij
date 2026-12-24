package me.yuge.nonmem.editor;

import com.intellij.codeInsight.hints.declarative.*;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import kotlin.Unit;
import me.yuge.nonmem.model.NonmemModelSymbols;
import me.yuge.nonmem.model.NonmemModelSymbols.Parameter;
import me.yuge.nonmem.psi.NonmemAbbrCodeEquation;
import me.yuge.nonmem.psi.NonmemAbbrCodeVariable;
import me.yuge.nonmem.psi.NonmemFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Inlay hint after THETA(n), ETA(n), EPS(n) with the label of the parameter, i.e. the comment after its initial
 * estimate: {@code TVCL = THETA(1)} shows {@code THETA(1) CL} when $THETA has {@code (0, 5) ; CL}.
 */
public class NonmemParameterHintsProvider implements InlayHintsProvider {
    private static final int MAX_LENGTH = 25;

    @Override
    public @Nullable InlayHintsCollector createCollector(@NotNull PsiFile file, @NotNull Editor editor) {
        return file instanceof NonmemFile ? new Collector() : null;
    }

    private static final class Collector implements SharedBypassCollector {
        @Override
        public void collectFromElement(@NotNull PsiElement element, @NotNull InlayTreeSink sink) {
            if (!(element instanceof NonmemAbbrCodeVariable variable)) return;
            String kind = NonmemModelSymbols.kindOf(variable);
            int index = NonmemModelSymbols.constantIndex(variable);
            if (kind == null || index < 1) return;
            Parameter parameter = NonmemModelSymbols.of(variable).parameter(kind, index);
            if (parameter == null || parameter.label().isEmpty() || repeatsAssignedName(variable, parameter.label())) return;

            String text = StringUtil.shortenTextWithEllipsis(parameter.label(), MAX_LENGTH, 0);
            sink.addPresentation(new InlineInlayPosition(variable.getTextRange().getEndOffset(), true, 0),
                    null, parameter.label(), HintFormat.Companion.getDefault(), builder -> {
                        builder.text(text, null);
                        return Unit.INSTANCE;
                    });
        }

        /** "CL = THETA(1)*EXP(ETA(1))" with THETA(1) labelled "CL": the hint would only repeat the name. */
        private static boolean repeatsAssignedName(@NotNull NonmemAbbrCodeVariable variable, @NotNull String label) {
            NonmemAbbrCodeEquation equation = PsiTreeUtil.getParentOfType(variable, NonmemAbbrCodeEquation.class);
            PsiElement assigned = equation == null ? null : equation.getFirstChild();
            return assigned != null && assigned != variable && assigned.getText().equalsIgnoreCase(label);
        }
    }
}
