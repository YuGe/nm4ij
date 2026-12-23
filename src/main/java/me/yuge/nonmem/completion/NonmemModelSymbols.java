package me.yuge.nonmem.completion;

import com.intellij.openapi.util.text.StringUtil;
import com.intellij.psi.PsiComment;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiWhiteSpace;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.psi.util.PsiUtilCore;
import me.yuge.nonmem.psi.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Symbols declared by a NONMEM control stream: THETA/ETA/EPS indices (labelled by the trailing
 * comment of their initial value), COM(n) global variables, variables assigned in abbreviated code
 * and $INPUT data items.
 */
public final class NonmemModelSymbols {
    /** Labels of THETA(1), THETA(2), ...; an empty label means "no comment". */
    public final List<String> thetas = new ArrayList<>();
    public final List<String> etas = new ArrayList<>();
    public final List<String> epsilons = new ArrayList<>();
    /**
     * Labels of COM(1), COM(2), ...: as many as reserved by $ABBR COMRES=n or used in the code, labelled by
     * the right-hand side of the first "COM(i) = ..." assignment.
     */
    public final List<String> coms = new ArrayList<>();
    /** Variables assigned in $PK / $DES / $ERROR / $PRED or declared in $ABBR. */
    public final Set<String> variables = new LinkedHashSet<>();
    /** Data items from $INPUT that are not dropped. */
    public final Set<String> inputItems = new LinkedHashSet<>();

    private NonmemModelSymbols() {
    }

    public static @NotNull NonmemModelSymbols collect(@NotNull PsiFile file) {
        NonmemModelSymbols s = new NonmemModelSymbols();
        int comres = 0;
        for (NonmemRecord record : PsiTreeUtil.getChildrenOfTypeAsList(file, NonmemRecord.class)) {
            if (record instanceof NonmemThetaRecord theta) {
                for (NonmemInitialValue value : theta.getInitialValueList()) {
                    s.thetas.add(labelOf(value));
                }
            } else if (record instanceof NonmemOmegaRecord omega) {
                addRandomEffects(s.etas, omega.getOmegaIntParam(), omega.getOmegaOptionParamList(), omega.getInitialValueList());
            } else if (record instanceof NonmemSigmaRecord sigma) {
                addRandomEffects(s.epsilons, sigma.getOmegaIntParam(), sigma.getOmegaOptionParamList(), sigma.getInitialValueList());
            } else if (record instanceof NonmemInputRecord) {
                collectInputItems(record, s.inputItems);
            } else if (record instanceof NonmemAbbrRecord) {
                comres = Math.max(comres, comres(record));
                for (NonmemAbbrParam param : PsiTreeUtil.findChildrenOfType(record, NonmemAbbrParam.class)) {
                    PsiElement first = param.getFirstChild();
                    if (first != null && "DECLARE".equals(first.getText())) {
                        for (PsiElement child = first.getNextSibling(); child != null; child = child.getNextSibling()) {
                            if (PsiUtilCore.getElementType(child) == NonmemTypes.ID && !"DOWHILE".equalsIgnoreCase(child.getText())
                                    && !"INTEGER".equalsIgnoreCase(child.getText())) {
                                s.variables.add(child.getText());
                            }
                        }
                    }
                }
            }
        }
        for (NonmemAbbrCodeEquation equation : PsiTreeUtil.findChildrenOfType(file, NonmemAbbrCodeEquation.class)) {
            if (equation.getFirstChild() instanceof NonmemAbbrCodeReference ref) {
                s.variables.add(ref.getText());
            }
        }
        collectComs(file, comres, s.coms);
        return s;
    }

    /** n of "$ABBR COMRES=n", or 0. */
    private static int comres(@NotNull NonmemRecord record) {
        int n = 0;
        for (NonmemOptionParam option : PsiTreeUtil.findChildrenOfType(record, NonmemOptionParam.class)) {
            String text = option.getText();
            int eq = text.indexOf('=');
            if (eq > 0 && "COMRES".equalsIgnoreCase(text.substring(0, eq).trim())) {
                n = Math.max(n, StringUtil.parseInt(text.substring(eq + 1).trim(), 0));
            }
        }
        return n;
    }

    private static void collectComs(@NotNull PsiFile file, int reserved, @NotNull List<String> out) {
        Map<Integer, String> labels = new HashMap<>();
        int max = reserved;
        for (NonmemAbbrCodeVariable variable : PsiTreeUtil.findChildrenOfType(file, NonmemAbbrCodeVariable.class)) {
            PsiElement name = variable.getFirstChild();
            if (name == null || !"COM".equalsIgnoreCase(name.getText())) continue;
            int index = constantIndex(variable);
            if (index <= 0) continue;
            max = Math.max(max, index);
            if (variable.getParent() instanceof NonmemAbbrCodeEquation equation && equation.getFirstChild() == variable) {
                String text = equation.getText();
                String rhs = text.substring(text.indexOf('=') + 1).trim();
                labels.putIfAbsent(index, "= " + StringUtil.shortenTextWithEllipsis(rhs, 30, 0));
            }
        }
        for (int i = 1; i <= max; i++) out.add(labels.getOrDefault(i, ""));
    }

    /** 3 for "COM(3)", -1 if the index is not a number literal. */
    private static int constantIndex(@NotNull NonmemAbbrCodeVariable variable) {
        NonmemAbbrCodeLiteral literal = PsiTreeUtil.getChildOfType(variable, NonmemAbbrCodeLiteral.class);
        return literal == null ? -1 : StringUtil.parseInt(literal.getText(), -1);
    }

    private static void collectInputItems(@NotNull NonmemRecord record, @NotNull Set<String> out) {
        for (NonmemInputNamedParam param : PsiTreeUtil.findChildrenOfType(record, NonmemInputNamedParam.class)) {
            List<String> names = new ArrayList<>();
            for (PsiElement child = param.getFirstChild(); child != null; child = child.getNextSibling()) {
                if (child instanceof PsiWhiteSpace || child instanceof PsiComment) continue;
                if (PsiUtilCore.getElementType(child) == NonmemTypes.OP_ASSIGN) continue;
                names.add(child.getText());
            }
            if (names.contains("DROP") || names.contains("SKIP")) continue;
            out.addAll(names);
        }
    }

    /**
     * $OMEGA / $SIGMA: "BLOCK(n)" declares n random effects with n(n+1)/2 values (label taken from the
     * last value of each row), "BLOCK(n) SAME" repeats n effects, otherwise one effect per value.
     */
    private static void addRandomEffects(@NotNull List<String> out,
                                         @Nullable NonmemOmegaIntParam intParam,
                                         @NotNull List<NonmemOmegaOptionParam> options,
                                         @NotNull List<NonmemInitialValue> values) {
        int size = intParam == null || intParam.getNumber() == null
                ? -1 : StringUtil.parseInt(intParam.getNumber().getText(), -1);
        boolean block = intParam != null && intParam.getText().toUpperCase().startsWith("BLOCK");
        boolean same = options.stream().anyMatch(o -> "SAME".equalsIgnoreCase(o.getText()));

        if (size > 0 && (same || block)) {
            for (int row = 1; row <= size; row++) {
                int last = row * (row + 1) / 2 - 1;
                out.add(!same && last < values.size() ? labelOf(values.get(last)) : "");
            }
        } else {
            for (NonmemInitialValue value : values) out.add(labelOf(value));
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
