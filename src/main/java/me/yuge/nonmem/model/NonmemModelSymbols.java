package me.yuge.nonmem.model;

import com.intellij.openapi.util.TextRange;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.psi.PsiComment;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiWhiteSpace;
import com.intellij.psi.util.CachedValueProvider;
import com.intellij.psi.util.CachedValuesManager;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.psi.util.PsiUtilCore;
import me.yuge.nonmem.psi.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Symbols of one problem of a NONMEM control stream (a file may contain several $PROBLEMs, each with its own
 * parameters): THETA/ETA/EPS with the initial value defining them and its label (the trailing comment), COM(n)
 * global variables, variables assigned in abbreviated code, $INPUT data items, and the parameter indices used
 * by the code. Computed once per file version, see {@link #problems(PsiFile)}.
 */
public final class NonmemModelSymbols {
    public static final String THETA = "THETA";
    public static final String ETA = "ETA";
    public static final String EPS = "EPS";

    /**
     * THETA(n), ETA(n) or EPS(n).
     *
     * @param value  the initial value defining the parameter (the diagonal element of a block), null for a SAME block
     * @param record the $THETA / $OMEGA / $SIGMA record
     * @param label  the comment after the initial value, or ""
     * @param detail e.g. "BLOCK(2), row 1", or ""
     */
    public record Parameter(@NotNull String kind, int index, @Nullable NonmemInitialValue value,
                            @NotNull NonmemRecord record, @NotNull String label, @NotNull String detail) {
    }

    /** Text range of the problem: from its first record up to the next $PROBLEM. */
    public final TextRange range;
    public final List<Parameter> thetaParameters = new ArrayList<>();
    public final List<Parameter> etaParameters = new ArrayList<>();
    public final List<Parameter> epsParameters = new ArrayList<>();
    /**
     * Labels of COM(1), COM(2), ...: as many as reserved by $ABBR COMRES=n or used in the code, labelled by
     * the right-hand side of the first "COM(i) = ..." assignment.
     */
    public final List<String> coms = new ArrayList<>();
    /** n of $ABBR COMRES=n, or -1 if not declared. */
    public int comres = -1;
    /** Variables assigned in $PK / $DES / $ERROR / $PRED or declared in $ABBR. */
    public final Set<String> variables = new LinkedHashSet<>();
    /** Data items from $INPUT that are not dropped. */
    public final Set<String> inputItems = new LinkedHashSet<>();
    /** Estimates come from a model specification file: the problem's own $THETA/$OMEGA/$SIGMA may be absent. */
    public boolean usesMsfi;
    /** The problem contains abbreviated code ($PK, $ERROR, $PRED, ...). */
    public boolean hasCode;
    /** The code contains verbatim Fortran ('"' lines), which may define further variables. */
    public boolean hasVerbatim;
    /** The records of this problem, in order. */
    public final List<NonmemRecord> records = new ArrayList<>();

    /** Upper case name → its $INPUT item, its $ABBR DECLARE, its first assignment in the code. */
    private final Map<String, PsiElement> inputDefinitions = new HashMap<>();
    private final Map<String, PsiElement> declarations = new HashMap<>();
    private final Map<String, PsiElement> assignments = new HashMap<>();
    /** n → the first "COM(n) = ..." */
    private final Map<Integer, NonmemAbbrCodeVariable> comAssignments = new HashMap<>();

    private final Map<String, BitSet> usedIndices = new HashMap<>();
    /** Kinds also used with a computed index, e.g. THETA(I): their usage can not be checked. */
    private final Set<String> computedIndexKinds = new HashSet<>();

    private NonmemModelSymbols(@NotNull TextRange range) {
        this.range = range;
    }

    // ------------------------------------------------------------------------------------------ access

    /** All problems of {@code file}, in order. Cached until the file changes. */
    public static @NotNull List<NonmemModelSymbols> problems(@NotNull PsiFile file) {
        return CachedValuesManager.getCachedValue(file, () ->
                CachedValueProvider.Result.create(compute(file), file));
    }

    /** The problem containing {@code offset} (the first one for a file without $PROBLEM). */
    public static @NotNull NonmemModelSymbols at(@NotNull PsiFile file, int offset) {
        List<NonmemModelSymbols> problems = problems(file);
        for (NonmemModelSymbols problem : problems) {
            if (offset < problem.range.getEndOffset()) return problem;
        }
        return problems.get(problems.size() - 1);
    }

    public static @NotNull NonmemModelSymbols of(@NotNull PsiElement element) {
        return at(element.getContainingFile(), element.getTextRange().getStartOffset());
    }

    /** "THETA", "ETA" or "EPS" for THETA(n), ETA(n), EPS(n) / ERR(n); null for other variables. */
    public static @Nullable String kindOf(@NotNull NonmemAbbrCodeVariable variable) {
        PsiElement name = variable.getFirstChild();
        if (name == null) return null;
        return switch (name.getText().toUpperCase(Locale.ROOT)) {
            case "THETA" -> THETA;
            case "ETA" -> ETA;
            case "EPS", "ERR" -> EPS;
            default -> null;
        };
    }

    /** 3 for "THETA(3)", -1 if the index is not a number literal (THETA(I), THETA(1+I)). */
    public static int constantIndex(@NotNull NonmemAbbrCodeVariable variable) {
        // The index expression is a direct child; in THETA(1+I) the literal is nested in a PlusExpr.
        NonmemAbbrCodeLiteral literal = PsiTreeUtil.getChildOfType(variable, NonmemAbbrCodeLiteral.class);
        return literal == null ? -1 : StringUtil.parseInt(literal.getText(), -1);
    }

    public @NotNull List<Parameter> parameters(@NotNull String kind) {
        return switch (kind) {
            case THETA -> thetaParameters;
            case ETA -> etaParameters;
            default -> epsParameters;
        };
    }

    /** The parameter THETA(index) etc., or null if not defined. */
    public @Nullable Parameter parameter(@NotNull String kind, int index) {
        List<Parameter> parameters = parameters(kind);
        return index >= 1 && index <= parameters.size() ? parameters.get(index - 1) : null;
    }

    public boolean isUsed(@NotNull String kind, int index) {
        BitSet used = usedIndices.get(kind);
        return used != null && used.get(index);
    }

    /** True if the code uses {@code kind} with a computed index (THETA(I)), so usages are not known. */
    public boolean hasComputedIndex(@NotNull String kind) {
        return computedIndexKinds.contains(kind);
    }

    /**
     * Where {@code name} is defined in this problem: its $INPUT item, else its $ABBR DECLARE, else its first
     * assignment in the abbreviated code. Case-insensitive; null if not defined (or a reserved name).
     */
    public @Nullable PsiElement definitionOf(@NotNull String name) {
        String key = name.toUpperCase(Locale.ROOT);
        PsiElement definition = inputDefinitions.get(key);
        if (definition == null) definition = declarations.get(key);
        if (definition == null) definition = assignments.get(key);
        return definition;
    }

    /** The first "COM(n) = ...", or null. */
    public @Nullable NonmemAbbrCodeVariable comAssignment(int index) {
        return comAssignments.get(index);
    }

    /** Labels of THETA(1), THETA(2), ... ("" if there is no comment). */
    public @NotNull List<String> labels(@NotNull String kind) {
        return parameters(kind).stream().map(Parameter::label).toList();
    }

    // ------------------------------------------------------------------------------------------ computation

    private static @NotNull List<NonmemModelSymbols> compute(@NotNull PsiFile file) {
        // A problem starts with $PROBLEM; records before the first $PROBLEM belong to the first problem.
        List<List<NonmemRecord>> groups = new ArrayList<>();
        List<NonmemRecord> current = new ArrayList<>();
        boolean currentHasProblem = false;
        for (NonmemRecord record : PsiTreeUtil.getChildrenOfTypeAsList(file, NonmemRecord.class)) {
            if (record instanceof NonmemProblemRecord) {
                if (currentHasProblem) {
                    groups.add(current);
                    current = new ArrayList<>();
                }
                currentHasProblem = true;
            }
            current.add(record);
        }
        groups.add(current);

        List<NonmemModelSymbols> problems = new ArrayList<>();
        for (int i = 0; i < groups.size(); i++) {
            int start = i == 0 ? 0 : groups.get(i).get(0).getTextRange().getStartOffset();
            int end = i + 1 < groups.size() ? groups.get(i + 1).get(0).getTextRange().getStartOffset() : Integer.MAX_VALUE;
            NonmemModelSymbols symbols = new NonmemModelSymbols(new TextRange(start, end));
            symbols.collect(groups.get(i));
            problems.add(symbols);
        }
        return problems;
    }

    private void collect(@NotNull List<NonmemRecord> records) {
        Map<Integer, String> comLabels = new HashMap<>();
        int maxComUsed = 0;
        this.records.addAll(records);
        for (NonmemRecord record : records) {
            if (record instanceof NonmemThetaRecord theta) {
                for (NonmemInitialValue value : theta.getInitialValueList()) {
                    thetaParameters.add(new Parameter(THETA, thetaParameters.size() + 1, value, record, labelOf(value), ""));
                }
            } else if (record instanceof NonmemOmegaRecord omega) {
                addRandomEffects(ETA, etaParameters, record, omega.getOmegaIntParam(), omega.getOmegaOptionParamList(),
                        omega.getInitialValueList());
            } else if (record instanceof NonmemSigmaRecord sigma) {
                addRandomEffects(EPS, epsParameters, record, sigma.getOmegaIntParam(), sigma.getOmegaOptionParamList(),
                        sigma.getInitialValueList());
            } else if (record instanceof NonmemInputRecord) {
                collectInputItems(record);
            } else if (record instanceof NonmemAbbrRecord) {
                comres = Math.max(comres, comres(record));
                collectDeclarations(record);
            } else if (record instanceof NonmemFileRecord && record.getFirstChild() != null
                    && StringUtil.startsWithIgnoreCase("MSFI", record.getFirstChild().getText())) {
                usesMsfi = true;
            }
            if (isCodeRecord(record)) {
                hasCode = true;
                if (PsiTreeUtil.findChildOfType(record, NonmemAbbrCodeVerbatim.class) != null) hasVerbatim = true;
                for (NonmemAbbrCodeEquation equation : PsiTreeUtil.findChildrenOfType(record, NonmemAbbrCodeEquation.class)) {
                    PsiElement assigned = equation.getFirstChild();
                    if (assigned instanceof NonmemAbbrCodeReference ref) {
                        variables.add(ref.getText());
                        assignments.putIfAbsent(ref.getText().toUpperCase(Locale.ROOT), ref);
                    } else if (assigned instanceof NonmemAbbrCodeFunction array && array.getFirstChild() != null) {
                        // DOSE(N) = AMT: element of an array
                        assignments.putIfAbsent(array.getFirstChild().getText().toUpperCase(Locale.ROOT), array.getFirstChild());
                    }
                }
                for (NonmemAbbrCodeVariable variable : PsiTreeUtil.findChildrenOfType(record, NonmemAbbrCodeVariable.class)) {
                    maxComUsed = Math.max(maxComUsed, collectUsage(variable, comLabels));
                }
            }
        }
        for (int i = 1; i <= Math.max(comres, maxComUsed); i++) coms.add(comLabels.getOrDefault(i, ""));
    }

    /** Records THETA/ETA/EPS usages; returns the index of a COM(n), else 0. */
    private int collectUsage(@NotNull NonmemAbbrCodeVariable variable, @NotNull Map<Integer, String> comLabels) {
        int index = constantIndex(variable);
        String kind = kindOf(variable);
        if (kind != null) {
            if (index > 0) usedIndices.computeIfAbsent(kind, k -> new BitSet()).set(index);
            else computedIndexKinds.add(kind);
            return 0;
        }
        PsiElement name = variable.getFirstChild();
        if (name == null || !"COM".equalsIgnoreCase(name.getText()) || index <= 0) return 0;
        if (variable.getParent() instanceof NonmemAbbrCodeEquation equation && equation.getFirstChild() == variable) {
            comAssignments.putIfAbsent(index, variable);
            String text = equation.getText();
            String rhs = text.substring(text.indexOf('=') + 1).trim();
            comLabels.putIfAbsent(index, "= " + StringUtil.shortenTextWithEllipsis(rhs, 30, 0));
        }
        return index;
    }

    public static boolean isCodeRecord(@NotNull PsiElement record) {
        return record instanceof NonmemPkRecord || record instanceof NonmemDesRecord || record instanceof NonmemErrorRecord
                || record instanceof NonmemPredRecord || record instanceof NonmemCodeRecord;
    }

    /** n of "$ABBR COMRES=n", or -1. */
    private static int comres(@NotNull NonmemRecord record) {
        int n = -1;
        for (NonmemOptionParam option : PsiTreeUtil.findChildrenOfType(record, NonmemOptionParam.class)) {
            String text = option.getText();
            int eq = text.indexOf('=');
            if (eq > 0 && "COMRES".equalsIgnoreCase(text.substring(0, eq).trim())) {
                n = Math.max(n, StringUtil.parseInt(text.substring(eq + 1).trim(), -1));
            }
        }
        return n;
    }

    private void collectDeclarations(@NotNull NonmemRecord record) {
        for (NonmemAbbrParam param : PsiTreeUtil.findChildrenOfType(record, NonmemAbbrParam.class)) {
            PsiElement first = param.getFirstChild();
            if (first == null || !"DECLARE".equalsIgnoreCase(first.getText())) continue;
            for (PsiElement child = first.getNextSibling(); child != null; child = child.getNextSibling()) {
                if (PsiUtilCore.getElementType(child) == NonmemTypes.ID && !"DOWHILE".equalsIgnoreCase(child.getText())
                        && !"INTEGER".equalsIgnoreCase(child.getText())) {
                    variables.add(child.getText());
                    declarations.putIfAbsent(child.getText().toUpperCase(Locale.ROOT), child);
                }
            }
        }
    }

    private void collectInputItems(@NotNull NonmemRecord record) {
        for (NonmemInputNamedParam param : PsiTreeUtil.findChildrenOfType(record, NonmemInputNamedParam.class)) {
            List<PsiElement> names = new ArrayList<>();
            for (PsiElement child = param.getFirstChild(); child != null; child = child.getNextSibling()) {
                if (child instanceof PsiWhiteSpace || child instanceof PsiComment) continue;
                if (PsiUtilCore.getElementType(child) == NonmemTypes.OP_ASSIGN) continue;
                names.add(child);
            }
            if (names.stream().anyMatch(n -> n.getText().equalsIgnoreCase("DROP") || n.getText().equalsIgnoreCase("SKIP"))) continue;
            for (PsiElement name : names) {
                inputItems.add(name.getText());
                inputDefinitions.putIfAbsent(name.getText().toUpperCase(Locale.ROOT), name);
            }
        }
    }

    /**
     * $OMEGA / $SIGMA: "BLOCK(n)" declares n random effects with n(n+1)/2 values (the diagonal element, i.e. the
     * last value of each row, defines the effect and gives the label), "BLOCK(n) SAME" repeats n effects,
     * otherwise one effect per value.
     */
    private static void addRandomEffects(@NotNull String kind, @NotNull List<Parameter> out, @NotNull NonmemRecord record,
                                         @Nullable NonmemOmegaIntParam intParam,
                                         @NotNull List<NonmemOmegaOptionParam> options,
                                         @NotNull List<NonmemInitialValue> values) {
        int size = intParam == null || intParam.getNumber() == null
                ? -1 : StringUtil.parseInt(intParam.getNumber().getText(), -1);
        boolean block = intParam != null && intParam.getText().toUpperCase(Locale.ROOT).startsWith("BLOCK");
        boolean same = options.stream().anyMatch(o -> "SAME".equalsIgnoreCase(o.getText()));

        if (size > 0 && (same || block)) {
            for (int row = 1; row <= size; row++) {
                int diagonal = row * (row + 1) / 2 - 1;
                NonmemInitialValue value = !same && diagonal < values.size() ? values.get(diagonal) : null;
                String detail = same ? "BLOCK(" + size + ") SAME, row " + row : "BLOCK(" + size + "), row " + row;
                out.add(new Parameter(kind, out.size() + 1, value, record, value == null ? "" : labelOf(value), detail));
            }
        } else {
            for (NonmemInitialValue value : values) {
                out.add(new Parameter(kind, out.size() + 1, value, record, labelOf(value), ""));
            }
        }
    }

    /** The comment following {@code value} on the same line, if {@code value} is the last item of that line. */
    private static @NotNull String labelOf(@NotNull PsiElement value) {
        for (PsiElement leaf = PsiTreeUtil.nextLeaf(value); leaf != null; leaf = PsiTreeUtil.nextLeaf(leaf)) {
            if (leaf instanceof PsiWhiteSpace) {
                if (leaf.textContains('\n')) return "";
                continue;
            }
            if (leaf instanceof PsiComment) {
                return StringUtil.trimLeading(leaf.getText(), ';').trim();
            }
            return "";
        }
        return "";
    }
}
