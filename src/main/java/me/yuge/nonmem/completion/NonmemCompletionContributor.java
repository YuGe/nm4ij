package me.yuge.nonmem.completion;

import com.intellij.codeInsight.completion.*;
import com.intellij.codeInsight.completion.util.ParenthesesInsertHandler;
import com.intellij.codeInsight.lookup.LookupElement;
import com.intellij.codeInsight.lookup.LookupElementBuilder;
import com.intellij.icons.AllIcons;
import com.intellij.patterns.PlatformPatterns;
import com.intellij.psi.PsiComment;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiWhiteSpace;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.psi.util.PsiUtilCore;
import com.intellij.util.ProcessingContext;
import me.yuge.nonmem.NonmemLanguage;
import me.yuge.nonmem.psi.NonmemTypes;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.util.List;
import java.util.Map;

/**
 * Context aware completion for NONMEM control streams.
 * <p>
 * The context is determined from leaf tokens rather than from the PSI tree, because the
 * code being typed is usually incomplete and therefore not (yet) parsed into a record.
 * <ul>
 *   <li>after {@code $}: record names</li>
 *   <li>after {@code OPTION=}: known values of the option</li>
 *   <li>in $PK / $DES / $ERROR / $PRED: THETA/ETA/EPS with their labels, defined variables,
 *       data items, reserved variables, functions and statements</li>
 *   <li>in other records: the options of that record</li>
 * </ul>
 */
public class NonmemCompletionContributor extends CompletionContributor {
    private static final double PRIORITY_MODEL = 100;
    private static final double PRIORITY_VARIABLE = 90;
    private static final double PRIORITY_KEYWORD = 50;
    private static final double PRIORITY_RESERVED = 40;
    private static final double PRIORITY_FUNCTION = 30;
    private static final double PRIORITY_STATEMENT = 20;

    public NonmemCompletionContributor() {
        extend(CompletionType.BASIC,
                PlatformPatterns.psiElement().withLanguage(NonmemLanguage.INSTANCE),
                new CompletionProvider<>() {
                    @Override
                    protected void addCompletions(@NotNull CompletionParameters parameters,
                                                  @NotNull ProcessingContext context,
                                                  @NotNull CompletionResultSet result) {
                        complete(parameters, result);
                    }
                });
    }

    private static void complete(@NotNull CompletionParameters parameters, @NotNull CompletionResultSet result) {
        PsiElement position = parameters.getPosition();
        if (position instanceof PsiComment || PsiUtilCore.getElementType(position) == NonmemTypes.STRING) return;

        PsiElement prev = prevSignificantLeaf(position);
        if (prev == null) return;
        if (PsiUtilCore.getElementType(prev) == NonmemTypes.DOLLAR) {
            addRecords(result);
            return;
        }

        String record = currentRecord(position);
        if (record == null) return;

        // Symbols come from the original file: the completion copy contains the dummy identifier.
        NonmemModelSymbols symbols = NonmemModelSymbols.collect(parameters.getOriginalFile());

        if (NonmemKeywords.CODE_RECORDS.contains(record)) {
            addCodeItems(record, symbols, result);
            return;
        }

        if (PsiUtilCore.getElementType(prev) == NonmemTypes.OP_ASSIGN) {
            if (record.equals("INPUT")) {
                addAll(result, List.of("DROP", "SKIP"), AllIcons.Nodes.Property, "", PRIORITY_KEYWORD);
                addAll(result, NonmemKeywords.DATA_ITEMS, AllIcons.Nodes.Field, "data item", PRIORITY_RESERVED);
                return;
            }
            PsiElement option = prevSignificantLeaf(prev);
            if (option != null) {
                for (String value : NonmemKeywords.optionValues(record, option.getText())) {
                    result.addElement(keyword(value, PRIORITY_KEYWORD));
                }
            }
            return;
        }

        for (String option : NonmemKeywords.RECORD_OPTIONS.getOrDefault(record, List.of())) {
            result.addElement(keyword(option, PRIORITY_KEYWORD));
        }
        switch (record) {
            case "INPUT" -> addAll(result, NonmemKeywords.DATA_ITEMS, AllIcons.Nodes.Field, "data item", PRIORITY_RESERVED);
            case "TABLE" -> {
                addAll(result, symbols.inputItems, AllIcons.Nodes.Field, "$INPUT", PRIORITY_VARIABLE);
                addAll(result, symbols.variables, AllIcons.Nodes.Variable, "variable", PRIORITY_VARIABLE);
                addAll(result, NonmemKeywords.TABLE_ITEMS, AllIcons.Nodes.Constant, "output", PRIORITY_RESERVED);
                for (int i = 1; i <= symbols.etas.size(); i++) {
                    result.addElement(indexed("ETA" + i, symbols.etas.get(i - 1)));
                }
            }
            default -> {
            }
        }
    }

    private static void addRecords(@NotNull CompletionResultSet result) {
        for (Map.Entry<String, String> e : NonmemKeywords.RECORDS.entrySet()) {
            result.addElement(PrioritizedLookupElement.withPriority(
                    LookupElementBuilder.create(e.getKey())
                            .withIcon(AllIcons.Nodes.Tag)
                            .withTypeText(e.getValue(), true)
                            .bold()
                            .withCaseSensitivity(false),
                    PRIORITY_KEYWORD));
        }
    }

    private static void addCodeItems(@NotNull String record, @NotNull NonmemModelSymbols symbols,
                                     @NotNull CompletionResultSet result) {
        addIndexed(result, "THETA", symbols.thetas);
        addIndexed(result, "ETA", symbols.etas);
        addIndexed(result, "EPS", symbols.epsilons);
        addIndexed(result, "COM", symbols.coms);
        for (Map.Entry<String, String> e : NonmemKeywords.ARRAYS.entrySet()) {
            result.addElement(PrioritizedLookupElement.withPriority(
                    call(e.getKey(), AllIcons.Nodes.Parameter).withTypeText(e.getValue(), true),
                    PRIORITY_RESERVED));
        }

        addAll(result, symbols.variables, AllIcons.Nodes.Variable, "variable", PRIORITY_VARIABLE);
        addAll(result, symbols.inputItems, AllIcons.Nodes.Field, "$INPUT", PRIORITY_VARIABLE);
        List<String> reserved = record.equals("PK") || record.equals("DES")
                ? NonmemKeywords.PK_RESERVED : NonmemKeywords.ERROR_RESERVED;
        addAll(result, reserved, AllIcons.Nodes.Constant, "reserved", PRIORITY_RESERVED);

        for (String function : NonmemKeywords.FUNCTIONS) {
            result.addElement(PrioritizedLookupElement.withPriority(
                    call(function, AllIcons.Nodes.Function), PRIORITY_FUNCTION));
        }
        for (String statement : NonmemKeywords.STATEMENTS) {
            result.addElement(PrioritizedLookupElement.withPriority(
                    LookupElementBuilder.create(statement).bold().withCaseSensitivity(false), PRIORITY_STATEMENT));
        }
    }

    /** THETA(1) ; KA, THETA(2) ; CL, ... */
    private static void addIndexed(@NotNull CompletionResultSet result, @NotNull String name, @NotNull List<String> labels) {
        for (int i = 1; i <= labels.size(); i++) {
            result.addElement(indexed(name + "(" + i + ")", labels.get(i - 1)));
        }
    }

    private static @NotNull LookupElement indexed(@NotNull String text, @NotNull String label) {
        LookupElementBuilder builder = LookupElementBuilder.create(text)
                .withIcon(AllIcons.Nodes.Parameter)
                .withCaseSensitivity(false);
        if (!label.isEmpty()) builder = builder.withTailText("  " + label, true);
        return PrioritizedLookupElement.withPriority(builder, PRIORITY_MODEL);
    }

    private static @NotNull LookupElementBuilder call(@NotNull String name, @NotNull Icon icon) {
        return LookupElementBuilder.create(name)
                .withIcon(icon)
                .withTailText("()", true)
                .withCaseSensitivity(false)
                .withInsertHandler(ParenthesesInsertHandler.WITH_PARAMETERS);
    }

    /** Keywords such as {@code METHOD=} or {@code BLOCK()}; a trailing "()" puts the caret between the parentheses. */
    private static @NotNull LookupElement keyword(@NotNull String text, double priority) {
        LookupElementBuilder builder;
        if (text.endsWith("()") && text.length() > 2) {
            builder = call(text.substring(0, text.length() - 2), AllIcons.Nodes.Property);
        } else {
            builder = LookupElementBuilder.create(text).withIcon(AllIcons.Nodes.Property).withCaseSensitivity(false);
        }
        return PrioritizedLookupElement.withPriority(builder, priority);
    }

    private static void addAll(@NotNull CompletionResultSet result, @NotNull Iterable<String> items,
                               @NotNull Icon icon, @NotNull String type, double priority) {
        for (String item : items) {
            result.addElement(PrioritizedLookupElement.withPriority(
                    LookupElementBuilder.create(item).withIcon(icon).withTypeText(type, true).withCaseSensitivity(false),
                    priority));
        }
    }

    /** The full name of the record containing {@code element}, found by scanning back to the last '$'. */
    private static @Nullable String currentRecord(@NotNull PsiElement element) {
        for (PsiElement leaf = PsiTreeUtil.prevLeaf(element); leaf != null; leaf = PsiTreeUtil.prevLeaf(leaf)) {
            if (PsiUtilCore.getElementType(leaf) == NonmemTypes.DOLLAR) {
                PsiElement name = PsiTreeUtil.nextLeaf(leaf);
                return name == null ? null : NonmemKeywords.resolveRecord(name.getText());
            }
        }
        return null;
    }

    private static @Nullable PsiElement prevSignificantLeaf(@NotNull PsiElement element) {
        PsiElement leaf = PsiTreeUtil.prevLeaf(element);
        while (leaf instanceof PsiWhiteSpace || leaf instanceof PsiComment || (leaf != null && leaf.getTextLength() == 0)) {
            leaf = PsiTreeUtil.prevLeaf(leaf);
        }
        return leaf;
    }
}
