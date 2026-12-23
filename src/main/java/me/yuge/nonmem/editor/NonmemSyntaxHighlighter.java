package me.yuge.nonmem.editor;

import com.intellij.lexer.Lexer;
import com.intellij.openapi.editor.DefaultLanguageHighlighterColors;
import com.intellij.openapi.editor.HighlighterColors;
import com.intellij.openapi.editor.colors.TextAttributesKey;
import com.intellij.openapi.fileTypes.SyntaxHighlighterBase;
import com.intellij.psi.TokenType;
import com.intellij.psi.tree.IElementType;
import me.yuge.nonmem.parser.NonmemLexerAdapter;
import me.yuge.nonmem.psi.NonmemTokenSets;
import me.yuge.nonmem.psi.NonmemTypes;
import org.jetbrains.annotations.NotNull;

import static com.intellij.openapi.editor.colors.TextAttributesKey.createTextAttributesKey;

public class NonmemSyntaxHighlighter extends SyntaxHighlighterBase {
    // Lexer based
    public static final TextAttributesKey COMMA = createTextAttributesKey("NONMEM_COMMA", DefaultLanguageHighlighterColors.COMMA);
    public static final TextAttributesKey COMMENT = createTextAttributesKey("NONMEM_COMMENT", DefaultLanguageHighlighterColors.LINE_COMMENT);
    public static final TextAttributesKey PARENTHESES = createTextAttributesKey("NONMEM_PARENTHESES", DefaultLanguageHighlighterColors.PARENTHESES);
    public static final TextAttributesKey NUMBER = createTextAttributesKey("NONMEM_NUMBER", DefaultLanguageHighlighterColors.NUMBER);
    public static final TextAttributesKey OPERATION = createTextAttributesKey("NONMEM_OPERATION_SIGN", DefaultLanguageHighlighterColors.OPERATION_SIGN);
    public static final TextAttributesKey STRING = createTextAttributesKey("NONMEM_STRING", DefaultLanguageHighlighterColors.STRING);
    public static final TextAttributesKey VERBATIM = createTextAttributesKey("NONMEM_VERBATIM", DefaultLanguageHighlighterColors.TEMPLATE_LANGUAGE_COLOR);
    public static final TextAttributesKey ILLEGAL = createTextAttributesKey("NONMEM_ILLEGAL", HighlighterColors.BAD_CHARACTER);

    // Annotator based (see NonmemAnnotator)
    public static final TextAttributesKey RECORD = createTextAttributesKey("NONMEM_RECORD", DefaultLanguageHighlighterColors.FUNCTION_DECLARATION);
    public static final TextAttributesKey INPUT = createTextAttributesKey("NONMEM_INPUT", DefaultLanguageHighlighterColors.KEYWORD);
    public static final TextAttributesKey PK = createTextAttributesKey("NONMEM_PK", DefaultLanguageHighlighterColors.METADATA);
    public static final TextAttributesKey ERROR = createTextAttributesKey("NONMEM_ERROR", DefaultLanguageHighlighterColors.METADATA);
    public static final TextAttributesKey CODE_VARIABLE = createTextAttributesKey("NONMEM_CODE_VARIABLE", DefaultLanguageHighlighterColors.FUNCTION_DECLARATION);
    // External name kept as is so that users' existing color settings still apply.
    public static final TextAttributesKey CODE_FUNCTION = createTextAttributesKey("NONMEM_CODE_EXPONENTIAL", DefaultLanguageHighlighterColors.KEYWORD);

    private static final TextAttributesKey[] COMMA_KEYS = pack(COMMA);
    private static final TextAttributesKey[] COMMENT_KEYS = pack(COMMENT);
    private static final TextAttributesKey[] PARENTHESES_KEYS = pack(PARENTHESES);
    private static final TextAttributesKey[] NUMBER_KEYS = pack(NUMBER);
    private static final TextAttributesKey[] OPERATION_KEYS = pack(OPERATION);
    private static final TextAttributesKey[] STRING_KEYS = pack(STRING);
    private static final TextAttributesKey[] ILLEGAL_KEYS = pack(ILLEGAL);
    private static final TextAttributesKey[] RECORD_KEYS = pack(RECORD);
    private static final TextAttributesKey[] VERBATIM_KEYS = pack(VERBATIM);

    @NotNull
    @Override
    public Lexer getHighlightingLexer() {
        return new NonmemLexerAdapter();
    }

    @Override
    public TextAttributesKey @NotNull [] getTokenHighlights(IElementType type) {
        if (type == TokenType.BAD_CHARACTER) return ILLEGAL_KEYS;
        if (type == NonmemTypes.COMMA) return COMMA_KEYS;
        if (type == NonmemTypes.DOLLAR) return RECORD_KEYS;
        if (type == NonmemTypes.VERBATIM) return VERBATIM_KEYS;
        if (type == NonmemTypes.LINE_CONTINUATION) return OPERATION_KEYS;
        if (NonmemTokenSets.COMMENTS.contains(type)) return COMMENT_KEYS;
        if (NonmemTokenSets.STRINGS.contains(type)) return STRING_KEYS;
        if (NonmemTokenSets.NUMBERS.contains(type)) return NUMBER_KEYS;
        if (NonmemTokenSets.OPERATORS.contains(type)) return OPERATION_KEYS;
        if (NonmemTokenSets.PARENTHESES.contains(type)) return PARENTHESES_KEYS;
        return TextAttributesKey.EMPTY_ARRAY;
    }
}
