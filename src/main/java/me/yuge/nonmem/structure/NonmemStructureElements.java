package me.yuge.nonmem.structure;

import com.intellij.icons.AllIcons;
import com.intellij.ide.structureView.StructureViewTreeElement;
import com.intellij.navigation.ItemPresentation;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.pom.Navigatable;
import com.intellij.psi.PsiElement;
import me.yuge.nonmem.NonmemIcons;
import me.yuge.nonmem.model.NonmemModelSymbols;
import me.yuge.nonmem.model.NonmemModelSymbols.Parameter;
import me.yuge.nonmem.psi.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** Elements of the structure view: file → (problems →) records → parameters. */
final class NonmemStructureElements {
    private NonmemStructureElements() {
    }

    static @NotNull StructureViewTreeElement file(@NotNull NonmemFile file) {
        return new Element(file, file.getName(), null, NonmemIcons.FILE) {
            @Override
            public StructureViewTreeElement[] children() {
                List<NonmemModelSymbols> problems = NonmemModelSymbols.problems(file);
                // A single problem: its records directly; several: one node per problem.
                if (problems.size() == 1) return records(problems.get(0), null);
                return array(problems.stream().map(NonmemStructureElements::problem).toList());
            }
        };
    }

    private static @NotNull StructureViewTreeElement problem(@NotNull NonmemModelSymbols symbols) {
        NonmemRecord first = symbols.records.isEmpty() ? null : symbols.records.get(0);
        NonmemRecord problem = symbols.records.stream().filter(r -> r instanceof NonmemProblemRecord).findFirst().orElse(first);
        PsiElement value = problem != null ? problem : first;
        String title = problem instanceof NonmemProblemRecord ? firstLineAfterName(problem) : "";
        return new Element(value, "$PROBLEM", title, AllIcons.Nodes.Folder) {
            @Override
            public StructureViewTreeElement[] children() {
                return records(symbols, problem instanceof NonmemProblemRecord ? problem : null);
            }
        };
    }

    private static StructureViewTreeElement @NotNull [] records(@NotNull NonmemModelSymbols symbols, @Nullable NonmemRecord skip) {
        return array(symbols.records.stream().filter(r -> r != skip).map(r -> record(symbols, r)).toList());
    }

    private static @NotNull StructureViewTreeElement record(@NotNull NonmemModelSymbols symbols, @NotNull NonmemRecord record) {
        String name = "$" + (record.getFirstChild() == null ? "" : record.getFirstChild().getText().toUpperCase(Locale.ROOT));
        return new Element(record, name, firstLineAfterName(record), AllIcons.Nodes.Tag) {
            @Override
            public StructureViewTreeElement[] children() {
                List<Parameter> parameters = Stream.of(NonmemModelSymbols.THETA, NonmemModelSymbols.ETA, NonmemModelSymbols.EPS)
                        .flatMap(kind -> symbols.parameters(kind).stream())
                        .filter(p -> p.record() == record)
                        .toList();
                return array(parameters.stream().map(NonmemStructureElements::parameter).toList());
            }
        };
    }

    private static @NotNull StructureViewTreeElement parameter(@NotNull Parameter parameter) {
        PsiElement value = parameter.value() != null ? parameter.value() : parameter.record();
        String label = parameter.label().isEmpty() ? parameter.detail() : parameter.label();
        return new Element(value, parameter.kind() + "(" + parameter.index() + ")", label, AllIcons.Nodes.Parameter) {
            @Override
            public StructureViewTreeElement[] children() {
                return array(List.of());
            }
        };
    }

    /** "METHOD=COND INTER MAXEVAL=9999" for "$EST METHOD=COND INTER MAXEVAL=9999 ; comment". */
    private static @NotNull String firstLineAfterName(@NotNull NonmemRecord record) {
        PsiElement name = record.getFirstChild();
        String text = record.getText().substring(name == null ? 0 : name.getTextLength());
        int lineEnd = text.indexOf('\n');
        String line = (lineEnd < 0 ? text : text.substring(0, lineEnd));
        int comment = line.indexOf(';');
        if (comment >= 0) line = line.substring(0, comment);
        return StringUtil.shortenTextWithEllipsis(line.trim(), 50, 0);
    }

    private static StructureViewTreeElement @NotNull [] array(@NotNull List<StructureViewTreeElement> elements) {
        return elements.toArray(StructureViewTreeElement.EMPTY_ARRAY);
    }

    private abstract static class Element implements StructureViewTreeElement, ItemPresentation {
        private final PsiElement value;
        private final String text;
        private final String location;
        private final Icon icon;

        Element(@NotNull PsiElement value, @NotNull String text, @Nullable String location, @Nullable Icon icon) {
            this.value = value;
            this.text = text;
            this.location = location == null || location.isEmpty() ? null : location;
            this.icon = icon;
        }

        abstract StructureViewTreeElement[] children();

        @Override
        public Object getValue() {
            return value;
        }

        @Override
        public @NotNull ItemPresentation getPresentation() {
            return this;
        }

        @Override
        public StructureViewTreeElement @NotNull [] getChildren() {
            return children();
        }

        @Override
        public void navigate(boolean requestFocus) {
            if (value instanceof Navigatable navigatable) navigatable.navigate(requestFocus);
        }

        @Override
        public boolean canNavigate() {
            return value instanceof Navigatable navigatable && navigatable.canNavigate();
        }

        @Override
        public boolean canNavigateToSource() {
            return value instanceof Navigatable navigatable && navigatable.canNavigateToSource();
        }

        @Override
        public @Nullable String getPresentableText() {
            return text;
        }

        @Override
        public @Nullable String getLocationString() {
            return location;
        }

        @Override
        public @Nullable Icon getIcon(boolean unused) {
            return icon;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Element other && other.value.equals(value) && other.text.equals(text);
        }

        @Override
        public int hashCode() {
            return value.hashCode() * 31 + text.hashCode();
        }
    }
}
