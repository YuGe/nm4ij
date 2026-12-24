package me.yuge.nonmem.completion;

import com.intellij.openapi.util.text.StringUtil;
import com.intellij.util.text.EditDistance;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Static NONMEM vocabulary used by code completion.
 * Keep in sync with Nonmem.bnf when the grammar learns new options.
 */
public final class NonmemKeywords {
    private NonmemKeywords() {
    }

    /** Record name → short description shown in the completion popup. */
    public static final Map<String, String> RECORDS = new LinkedHashMap<>();

    static {
        RECORDS.put("PROBLEM", "Problem title");
        RECORDS.put("INPUT", "Data item labels");
        RECORDS.put("DATA", "Data file");
        RECORDS.put("SUBROUTINES", "ADVAN / TRANS selection");
        RECORDS.put("MODEL", "Compartment definitions");
        RECORDS.put("ABBR", "Abbreviated code options");
        RECORDS.put("PK", "PK abbreviated code");
        RECORDS.put("DES", "Differential equations");
        RECORDS.put("ERROR", "Error model");
        RECORDS.put("PRED", "User supplied PRED");
        RECORDS.put("THETA", "Initial fixed effects");
        RECORDS.put("OMEGA", "Initial inter-individual variances");
        RECORDS.put("SIGMA", "Initial residual variances");
        RECORDS.put("ESTIMATION", "Estimation step");
        RECORDS.put("COVARIANCE", "Covariance step");
        RECORDS.put("SIMULATION", "Simulation step");
        RECORDS.put("TABLE", "Output table");
        RECORDS.put("SIZES", "Array sizes");
        RECORDS.put("PRIOR", "Prior information");
        RECORDS.put("THETAP", "Prior THETA");
        RECORDS.put("THETAPV", "Prior THETA variances");
        RECORDS.put("OMEGAP", "Prior OMEGA");
        RECORDS.put("OMEGAPD", "Prior OMEGA degrees of freedom");
        RECORDS.put("SIGMAP", "Prior SIGMA");
        RECORDS.put("SIGMAPD", "Prior SIGMA degrees of freedom");
        RECORDS.put("INFN", "Initialization / finalization code");
        RECORDS.put("AES", "Equilibrium compartment amounts");
        RECORDS.put("AESINITIAL", "Initial equilibrium amounts");
        RECORDS.put("MIX", "Mixture model");
        RECORDS.put("MSFI", "Model specification file input");
        RECORDS.put("NONPARAMETRIC", "Nonparametric step");
        RECORDS.put("SCATTERPLOT", "Scatter plots");
        RECORDS.put("ETAS", "Initial ETA values");
        RECORDS.put("PHIS", "Initial PHI values");
        RECORDS.put("INCLUDE", "Include a file");
        RECORDS.put("ANNEAL", "Simulated annealing of OMEGA");
        RECORDS.put("LEVEL", "Nested random effect levels");
        RECORDS.put("OMIT", "Omit random variables");
        RECORDS.put("SUPER", "Superproblem");
        RECORDS.put("BIND", "Bind data items to variables");
        RECORDS.put("CONTR", "Contribution to the objective");
        RECORDS.put("DEFAULT", "Default options");
        RECORDS.put("THETAI", "THETA transformation (in)");
        RECORDS.put("THETAR", "THETA transformation (out)");
        RECORDS.put("WARNINGS", "Warning options");
        RECORDS.put("CHAIN", "Initial estimates from a chain file");
        RECORDS.put("DESIGN", "Optimal design");
        RECORDS.put("FORMAT", "Output number format");
    }

    /** Records whose body is abbreviated (Fortran like) code. */
    public static final List<String> CODE_RECORDS = List.of("PK", "DES", "ERROR", "PRED", "INFN", "AES", "AESINITIAL", "MIX");

    /**
     * Record specific options, used for completion and by NonmemUnknownOptionInspection.
     * Entries ending with '=' expect a value, entries ending with "()" take arguments.
     */
    public static final Map<String, List<String>> RECORD_OPTIONS = Map.ofEntries(
            Map.entry("DATA", List.of(
                    "IGNORE=", "ACCEPT=", "NOREWIND", "REWIND", "NOWIDE", "WIDE", "NULL=", "RECORDS=", "NRECS=",
                    "LRECL=", "CHECKOUT", "NOOPEN", "LAST20=", "TRANSLATE=", "BLANKOK", "PRED_IGNORE_DATA")),
            Map.entry("SUBROUTINES", List.of(
                    "ADVAN1", "ADVAN2", "ADVAN3", "ADVAN4", "ADVAN5", "ADVAN6", "ADVAN7", "ADVAN8", "ADVAN9",
                    "ADVAN10", "ADVAN11", "ADVAN12", "ADVAN13", "ADVAN14", "ADVAN15", "ADVAN16", "ADVAN17", "ADVAN18",
                    "TRANS1", "TRANS2", "TRANS3", "TRANS4", "TRANS5", "TRANS6",
                    "TOL=", "ATOL=", "SSTOL=", "SSATOL=", "OTHER=", "CONTR=", "CCONTR=", "MIX=", "INFN=", "PRIOR=",
                    "PRED=", "PK=", "ERROR=", "DES=", "AES=", "SS=", "CRIT=", "FIXEDTOL")),
            Map.entry("MODEL", List.of("COMPARTMENT=", "NCOMPARTMENTS=", "NEQUILIBRIUM=", "NPARAMETERS=", "LINK")),
            Map.entry("ABBR", List.of("DECLARE", "DERIV1=", "DERIV2=", "COMRES=", "COMSAV=", "REPLACE", "PROTECT", "FUNCTION", "VECTOR")),
            Map.entry("OMEGA", List.of("BLOCK()", "DIAGONAL()", "SAME", "FIX", "VARIANCE", "STANDARD", "COVARIANCE", "CORRELATION", "CHOLESKY")),
            Map.entry("SIGMA", List.of("BLOCK()", "DIAGONAL()", "SAME", "FIX", "VARIANCE", "STANDARD", "COVARIANCE", "CORRELATION", "CHOLESKY")),
            Map.entry("THETA", List.of("FIX")),
            Map.entry("ESTIMATION", List.of(
                    "METHOD=", "INTERACTION", "NOINTERACTION", "LAPLACIAN", "LIKELIHOOD", "NUMERICAL", "SLOW", "NOSLOW",
                    "CENTERING", "NOCENTERING", "POSTHOC", "NOPOSTHOC", "PREDICTION", "ABORT", "NOABORT", "NOHABORT",
                    "OMITTED", "REPEAT", "REPEAT1", "REPEAT2", "SORT", "FAST", "LNTWOPI", "PRIORC",
                    "ETABARCHECK", "NOETABARCHECK", "THETABOUNDTEST", "OMEGABOUNDTEST", "SIGMABOUNDTEST",
                    "NOTHETABOUNDTEST", "NOOMEGABOUNDTEST", "NOSIGMABOUNDTEST",
                    "MAXEVALS=", "PRINT=", "MSFO=", "SIGDIGITS=", "NSIG=", "SIGL=", "SIGLO=", "FNLETA=", "ETADER=",
                    "MCETA=", "OPTMAP=", "FORMAT=", "DELIM=", "FILE=", "NOTITLE=", "NOLABEL=", "ORDER=", "CONSTRAIN=",
                    "AUTO=", "NBURN=", "NITER=", "ISAMPLE=", "ISAMPLE_M1=", "ISAMPLE_M1A=", "ISAMPLE_M1B=", "ISAMPLE_M2=",
                    "ISAMPLE_M3=", "IACCEPT=", "IACCEPTL=", "ISCALE_MIN=", "ISCALE_MAX=", "PSCALE_MIN=", "PSCALE_MAX=",
                    "CTYPE=", "CITER=", "CALPHA=", "CINTERVAL=", "CNSAMP=", "NOCOV=", "NOPRIOR=", "SEED=", "RANMETHOD=",
                    "GRD=", "PHITYPE=", "PACCEPT=", "PSAMPLE_M1=", "PSAMPLE_M2=", "PSAMPLE_M3=", "OSAMPLE_M1=",
                    "OSAMPLE_M2=", "OACCEPT=", "KAPPA=", "EONLY=", "MAPITER=", "MAPINTER=", "MUM=", "MAPCOV=",
                    "PARAFILE=", "FPARAFILE=", "DF=", "DFS=", "ATOL=", "MADAPT=", "DERCONT=", "KNUTHSUMOFF=", "STDOBJ=",
                    "IKAPPA=", "STIELTJES=", "SADDLE_RESET=", "SADDLE_HESS=", "OLKJDF=", "OVARF=", "SLKJDF=", "SVARF=",
                    "TTDF=", "NUTS_DELTA=", "NUTS_MASS=", "NUTS_TEST=", "NUTS_INIT=", "NUTS_BASE=", "NUTS_STEPITER=",
                    "NUTS_STEPINTER=", "NUTS_EPARAM=", "NUTS_OPARAM=", "NUTS_SPARAM=", "NUTS_REG=", "NUTS_MAXDEPTH=",
                    "NUTS_TRANSFORM=", "NUTS_GAMMA=", "NUTS_KAPPA=", "NUTS_TO=")),
            Map.entry("COVARIANCE", List.of(
                    "MATRIX=", "PRINT=", "SPECIAL", "COMPRESS", "SLOW", "NOSLOW", "UNCONDITIONAL", "CONDITIONAL",
                    "OMITTED", "RESUME", "NOFCOV", "SIGL=", "SIGLO=", "TOL=", "ATOL=", "FPOSDEF=", "CHOLROFF=",
                    "KNUTHSUMOFF=", "PRECOND=", "PRECONDS=", "PFCOND=", "PRETYPE=", "IACCEPT=", "THBND=", "PARAFILE=",
                    "FPARAFILE=")),
            Map.entry("SIMULATION", List.of(
                    "ONLYSIMULATION", "SUBPROBLEMS=", "TRUE=", "REQUESTFIRST", "REQUESTSECOND", "PREDICTION",
                    "NOPREDICTION", "OMITTED", "NEW", "UNIFORM", "NORMAL", "NONPARAMETRIC", "BOOTSTRAP=", "REPLACE",
                    "NOREPLACE", "STRAT=", "STRATF=", "SUPRESET", "NOSUPRESET", "PARAFILE=", "NOPRIOR=", "TTDF=",
                    "OLKJDF=", "OVARF=", "SLKJDF=", "SVARF=")),
            Map.entry("TABLE", List.of(
                    "FILE=", "NOPRINT", "PRINT", "ONEHEADER", "ONEHEADERALL", "NOHEADER", "NOTITLE", "NOLABEL",
                    "NOAPPEND", "APPEND", "FIRSTONLY", "LASTONLY", "FIRSTLASTONLY", "FORWARD", "NOFORWARD",
                    "FORMAT=", "LFORMAT=", "RFORMAT=", "IDFORMAT=", "NOSUB=", "ESAMPLE=", "WRESCHOL", "SEED=",
                    "RANMETHOD=", "CLOCKSEED=", "VARCALC=", "FIXEDETAS=", "NPDTYPE=", "UNCONDITIONAL", "CONDITIONAL",
                    "OMITTED", "PARAFILE=", "EXCLUDE_BY")),
            Map.entry("SIZES", List.of(
                    "LTH=", "LVR=", "LVR2=", "NO=", "MMX=", "LNP4=", "LSUPP=", "LIM1=", "LIM2=", "LIM3=", "LIM4=",
                    "LIM5=", "LIM6=", "LIM7=", "LIM8=", "LIM11=", "LIM13=", "LIM15=", "LIM16=", "LWS3=", "MAXIDS=",
                    "MAXRECID=", "PC=", "PCT=", "PIR=", "PD=", "PDT=", "PAL=", "MAXFCN=", "DIMTMP=", "DIMCNS=",
                    "DIMNEW=", "DIMVRB=", "PL=", "NPOPMIXMAX=", "MAXOMEG=", "MAXPTHETA=", "MAXITER=", "ISAMPLEMAX=",
                    "MAXSIDL=", "PNM_MAXNODES=", "LADD_MAX=", "MAXXNAME=", "MAXPRESETS=", "MAXFTEXT=", "NMPD4=")));

    /**
     * Records whose option names are checked by NonmemUnknownOptionInspection. Not checked: $ABBR (REPLACE takes
     * arbitrary names) and records not listed in {@link #RECORD_OPTIONS}.
     */
    private static final Set<String> CHECKED_RECORDS =
            Set.of("SIZES", "DATA", "SUBROUTINES", "MODEL", "ESTIMATION", "COVARIANCE", "SIMULATION", "TABLE");

    public static boolean isOptionChecked(@NotNull String record) {
        return CHECKED_RECORDS.contains(record);
    }

    /**
     * Whether {@code name} is an option of {@code record}: the full name, or (like NM-TRAN) an abbreviation
     * of at least three characters, ignoring case, e.g. METH for METHOD, SIGDIG for SIGDIGITS.
     */
    public static boolean isKnownOption(@NotNull String record, @NotNull String name) {
        List<String> options = OPTION_NAMES.get(record);
        if (options == null) return true;
        String upper = name.toUpperCase(Locale.ROOT);
        for (String known : options) {
            if (known.equals(upper) || (upper.length() >= 3 && known.startsWith(upper))) return true;
        }
        return false;
    }

    /**
     * Options of {@code record} similar to the unknown {@code name}, best first (at most 3): a small edit distance
     * to the option or to its abbreviation of the same length, so that SIGDGI suggests SIGDIGITS.
     */
    public static @NotNull List<String> suggestOptions(@NotNull String record, @NotNull String name) {
        List<String> options = OPTION_NAMES.getOrDefault(record, List.of());
        String upper = name.toUpperCase(Locale.ROOT);
        int maxDistance = upper.length() <= 4 ? 1 : 2;
        Map<String, Integer> distances = new HashMap<>();
        for (String known : options) {
            String abbreviation = known.substring(0, Math.min(known.length(), upper.length()));
            int distance = Math.min(EditDistance.optimalAlignment(upper, known, true),
                    EditDistance.optimalAlignment(upper, abbreviation, true));
            if (distance <= maxDistance) distances.put(known, distance);
        }
        return distances.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey()))
                .limit(3)
                .map(Map.Entry::getKey)
                .toList();
    }

    /** RECORD_OPTIONS without the "=" / "()" markers, e.g. METHOD, BLOCK. */
    private static final Map<String, List<String>> OPTION_NAMES = new HashMap<>();

    static {
        RECORD_OPTIONS.forEach((record, options) -> OPTION_NAMES.put(record, options.stream()
                .map(option -> StringUtil.trimEnd(StringUtil.trimEnd(option, "="), "()"))
                .toList()));
    }

    /** Values offered after "{record} {option}=". */
    private static final Map<String, List<String>> OPTION_VALUES = Map.of(
            "ESTIMATION.METHOD", List.of("0", "1", "ZERO", "COND", "HYBRID", "ITS", "IMP", "IMPMAP", "SAEM", "BAYES", "DIRECT", "NUTS", "CHAIN"),
            "COVARIANCE.MATRIX", List.of("R", "S"),
            "COVARIANCE.PRINT", List.of("E", "R", "S"),
            "DATA.IGNORE", List.of("@", "#", "C"),
            "MODEL.COMPARTMENT", List.of("()"),
            "TABLE.FORMAT", List.of("s1PE11.4", "s1PE13.6", ",1PE11.4", "tF10.3"));

    /** Data items with a special meaning in $INPUT / $TABLE. */
    public static final List<String> DATA_ITEMS = List.of(
            "ID", "TIME", "DATE", "DAT1", "DAT2", "DAT3", "DV", "MDV", "AMT", "RATE", "EVID", "CMT", "II", "ADDL", "SS", "PCMT", "CALL", "DROP", "SKIP");

    /** Variables NM-TRAN recognises in $PK. */
    public static final List<String> PK_RESERVED = List.of(
            "KA", "CL", "V", "V1", "V2", "V3", "Q", "Q2", "Q3", "K", "K10", "K12", "K21",
            "S1", "S2", "S3", "F1", "F2", "R1", "R2", "D1", "D2", "ALAG1", "ALAG2", "MTIME", "MTDIFF", "NEWIND", "ICALL");

    /** Variables NM-TRAN recognises in $ERROR / $PRED. */
    public static final List<String> ERROR_RESERVED = List.of(
            "F", "Y", "IPRED", "IRES", "IWRES", "PRED", "RES", "WRES", "CWRES", "CIWRES", "CIPRED", "NPDE", "EWRES");

    /** Outputs NONMEM computes for $TABLE, besides data items and model variables (ETA1, ETA2, ... too). */
    public static final List<String> TABLE_ITEMS = List.of(
            "PRED", "IPRED", "RES", "WRES", "CWRES", "IWRES", "CIWRES", "CIPRED", "NPDE", "NPD", "EPRED", "ERES",
            "EWRES", "ECWRES", "NPRED", "NRES", "NWRES", "CPRED", "CRES", "CPREDI", "CRESI", "CWRESI", "CIPREDI",
            "CIRES", "CIRESI", "CIWRESI", "PREDI", "RESI", "WRESI", "OBJI", "MIXNUM", "MIXEST", "ETAS(1:LAST)");

    /** True for ETA1, ETA12, ... (individual ETAs in $TABLE). */
    public static boolean isTableEta(@NotNull String name) {
        return name.length() > 3 && name.regionMatches(true, 0, "ETA", 0, 3) && name.substring(3).chars().allMatch(Character::isDigit);
    }

    /** Array like variables used in abbreviated code, with a description. */
    public static final Map<String, String> ARRAYS = new LinkedHashMap<>();

    static {
        ARRAYS.put("THETA", "Fixed effect");
        ARRAYS.put("ETA", "Inter-individual random effect");
        ARRAYS.put("EPS", "Residual random effect");
        ARRAYS.put("ERR", "Residual random effect");
        ARRAYS.put("A", "Compartment amount");
        ARRAYS.put("DADT", "Compartment derivative ($DES)");
        ARRAYS.put("A_0", "Initial amount");
        ARRAYS.put("COM", "Global variable ($ABBR COMRES=n)");
        ARRAYS.put("MTIME", "Model event time");
    }

    /** Intrinsic functions. */
    public static final List<String> FUNCTIONS = List.of(
            "EXP", "LOG", "LOG10", "SQRT", "ABS", "SIN", "COS", "TAN", "ASIN", "ACOS", "ATAN",
            "MIN", "MAX", "MOD", "INT", "DEXP", "PHI", "GAMLN");

    /** Statement keywords. */
    public static final List<String> STATEMENTS = List.of(
            "IF", "THEN", "ELSE", "ENDIF", "DOWHILE", "ENDDO", "EXIT", "CALL");

    public static final List<String> LOGIC_OPERATORS = List.of(
            ".EQ.", ".NE.", ".GT.", ".GE.", ".LT.", ".LE.", ".AND.", ".OR.", ".NOT.");

    /** Resolves an abbreviation like "EST" or "SUBROUTINE" to the full record name, if any. */
    public static @Nullable String resolveRecord(@Nullable String text) {
        if (text == null) return null;
        String upper = text.toUpperCase();
        // Same rule as NonmemParserUtil.prefixOf: full name, or an abbreviation of at least 3 characters.
        if (RECORDS.containsKey(upper)) return upper;
        if (upper.length() < 3) return null;
        for (String name : RECORDS.keySet()) {
            if (name.startsWith(upper)) return name;
        }
        return null;
    }

    /** Known values of {@code record}'s {@code option}; the option may be abbreviated (METH= for METHOD=). */
    public static @NotNull List<String> optionValues(@NotNull String record, @NotNull String option) {
        if (option.length() < 2) return List.of();
        String upper = option.toUpperCase();
        for (Map.Entry<String, List<String>> e : OPTION_VALUES.entrySet()) {
            String[] parts = e.getKey().split("\\.");
            if (parts[0].equals(record) && parts[1].startsWith(upper)) return e.getValue();
        }
        return List.of();
    }
}
