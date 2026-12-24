package me.yuge.nonmem.editor;

import com.intellij.lang.documentation.AbstractDocumentationProvider;
import com.intellij.lang.documentation.DocumentationMarkup;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.psi.PsiComment;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiWhiteSpace;
import com.intellij.psi.util.PsiTreeUtil;
import me.yuge.nonmem.completion.NonmemKeywords;
import me.yuge.nonmem.model.NonmemModelSymbols;
import me.yuge.nonmem.model.NonmemModelSymbols.Parameter;
import me.yuge.nonmem.psi.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Quick documentation (Ctrl+Q / F1, or on mouse hover) for THETA(n), ETA(n), EPS(n): label, initial estimate,
 * bounds, FIX and where it is defined; for COM(n): its assignment; for record names: what the record is for.
 */
public class NonmemDocumentationProvider extends AbstractDocumentationProvider {
    @Override
    public @Nullable PsiElement getCustomDocumentationElement(@NotNull Editor editor, @NotNull PsiFile file,
                                                              @Nullable PsiElement contextElement, int targetOffset) {
        if (contextElement == null || !(file instanceof NonmemFile)) return null;
        NonmemAbbrCodeVariable variable = PsiTreeUtil.getParentOfType(contextElement, NonmemAbbrCodeVariable.class, false);
        // Only the name and the index of THETA(1), not a variable nested in the index expression.
        PsiElement parent = contextElement.getParent();
        if (variable != null && parent != null && (parent == variable || parent.getParent() == variable)) {
            return variable;
        }
        if (parent instanceof NonmemRecord record && record.getFirstChild() == contextElement) {
            return contextElement;
        }
        return null;
    }

    @Override
    public @Nullable String generateDoc(@Nullable PsiElement element, @Nullable PsiElement originalElement) {
        if (element instanceof NonmemAbbrCodeVariable variable) return variableDoc(variable);
        if (element != null && element.getParent() instanceof NonmemRecord record && record.getFirstChild() == element) {
            return recordDoc(element.getText());
        }
        return null;
    }

    private static @Nullable String variableDoc(@NotNull NonmemAbbrCodeVariable variable) {
        int index = NonmemModelSymbols.constantIndex(variable);
        String kind = NonmemModelSymbols.kindOf(variable);
        NonmemModelSymbols symbols = NonmemModelSymbols.of(variable);
        String name = variable.getFirstChild().getText().toUpperCase(Locale.ROOT) + "(" + (index > 0 ? index : "…") + ")";

        if (kind == null) {
            if (!"COM".equalsIgnoreCase(variable.getFirstChild().getText())) return null;
            List<String[]> rows = new ArrayList<>();
            if (index >= 1 && index <= symbols.coms.size() && !symbols.coms.get(index - 1).isEmpty()) {
                rows.add(new String[]{"Assigned", "<code>" + StringUtil.escapeXmlEntities(symbols.coms.get(index - 1)) + "</code>"});
            }
            if (symbols.comres >= 0) rows.add(new String[]{"Reserved", "$ABBR COMRES=" + symbols.comres});
            return doc(name, "Global variable", rows);
        }
        if (index < 1) return doc(name, description(kind), List.of());

        Parameter parameter = symbols.parameter(kind, index);
        if (parameter == null) {
            return doc(name, description(kind), List.<String[]>of(new String[]{"Not defined",
                    symbols.parameters(kind).size() + " defined in this problem"}));
        }
        List<String[]> rows = new ArrayList<>();
        if (parameter.value() != null) rows.addAll(estimateRows(kind, parameter.value()));
        if (!parameter.detail().isEmpty()) rows.add(new String[]{"Block", parameter.detail()});
        rows.add(new String[]{"Defined in", "$" + parameter.record().getFirstChild().getText().toUpperCase(Locale.ROOT)
                + ", line " + (line(parameter.value() != null ? parameter.value() : parameter.record()) + 1)});
        String content = parameter.label().isEmpty() ? description(kind)
                : "<b>" + StringUtil.escapeXmlEntities(parameter.label()) + "</b><br>" + description(kind);
        return doc(name, content, rows);
    }

    /** "(0, 16.9, 100) FIX" → lower bound, initial estimate, upper bound, fixed; OMEGA/SIGMA: variance. */
    private static @NotNull List<String[]> estimateRows(@NotNull String kind, @NotNull NonmemInitialValue value) {
        List<String> numbers = new ArrayList<>();
        boolean fixed = false;
        String sign = "";
        for (PsiElement leaf = PsiTreeUtil.firstChild(value); leaf != null && value.getTextRange().contains(leaf.getTextRange());
             leaf = PsiTreeUtil.nextLeaf(leaf)) {
            if (leaf instanceof PsiWhiteSpace || leaf instanceof PsiComment) continue;
            String text = leaf.getText();
            if (text.equals("-")) {
                sign = "-";
            } else if (leaf.getNode().getElementType() == NonmemTypes.NUMBER || text.equalsIgnoreCase("INF")) {
                numbers.add(sign + text);
                sign = "";
            } else if (text.length() >= 3 && StringUtil.startsWithIgnoreCase("FIXED", text)) {
                fixed = true;
            }
        }
        List<String[]> rows = new ArrayList<>();
        if (kind.equals(NonmemModelSymbols.THETA) && numbers.size() >= 2) {
            rows.add(new String[]{"Initial estimate", numbers.get(1)});
            rows.add(new String[]{"Lower bound", numbers.get(0)});
            if (numbers.size() >= 3) rows.add(new String[]{"Upper bound", numbers.get(2)});
        } else if (!numbers.isEmpty()) {
            rows.add(new String[]{kind.equals(NonmemModelSymbols.THETA) ? "Initial estimate" : "Initial variance",
                    numbers.get(0)});
        }
        if (fixed) rows.add(new String[]{"Fixed", "yes"});
        return rows;
    }

    private static @NotNull String description(@NotNull String kind) {
        return switch (kind) {
            case NonmemModelSymbols.THETA -> "Fixed effect ($THETA)";
            case NonmemModelSymbols.ETA -> "Inter-individual random effect ($OMEGA)";
            default -> "Residual random effect ($SIGMA)";
        };
    }

    private static @Nullable String recordDoc(@NotNull String name) {
        String record = NonmemKeywords.resolveRecord(name);
        if (record == null) return null;
        String description = NonmemKeywords.RECORDS.get(record);
        List<String[]> rows = new ArrayList<>();
        List<String> options = NonmemKeywords.RECORD_OPTIONS.get(record);
        if (options != null && !options.isEmpty()) {
            String shown = String.join(", ", options.subList(0, Math.min(12, options.size())));
            rows.add(new String[]{"Options", StringUtil.escapeXmlEntities(shown + (options.size() > 12 ? ", …" : ""))});
        }
        return doc("$" + record, description == null ? "" : StringUtil.escapeXmlEntities(description), rows);
    }

    private static @NotNull String doc(@NotNull String definition, @NotNull String content, @NotNull List<String[]> rows) {
        StringBuilder sb = new StringBuilder()
                .append(DocumentationMarkup.DEFINITION_START).append(StringUtil.escapeXmlEntities(definition))
                .append(DocumentationMarkup.DEFINITION_END)
                .append(DocumentationMarkup.CONTENT_START).append(content).append(DocumentationMarkup.CONTENT_END);
        if (!rows.isEmpty()) {
            sb.append(DocumentationMarkup.SECTIONS_START);
            for (String[] row : rows) {
                sb.append(DocumentationMarkup.SECTION_HEADER_START).append(row[0]).append(":")
                        .append(DocumentationMarkup.SECTION_SEPARATOR).append(row[1]).append(DocumentationMarkup.SECTION_END);
            }
            sb.append(DocumentationMarkup.SECTIONS_END);
        }
        return sb.toString();
    }

    private static int line(@NotNull PsiElement element) {
        Document document = PsiDocumentManager.getInstance(element.getProject()).getDocument(element.getContainingFile());
        return document == null ? 0 : document.getLineNumber(element.getTextRange().getStartOffset());
    }
}
