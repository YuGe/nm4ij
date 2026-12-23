package me.yuge.nonmem.parser;

import com.intellij.lang.PsiBuilder;
import com.intellij.lang.parser.GeneratedParserUtilBase;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.psi.TokenType;
import com.intellij.psi.tree.IElementType;
import me.yuge.nonmem.psi.NonmemTypes;
import org.jetbrains.annotations.NotNull;

public class NonmemParserUtil extends GeneratedParserUtilBase {

    /**
     * Consumes tokens while {@code condition} holds. From the second token on, {@code nextCondition}
     * (if present) must hold as well. Succeeds if at least one token was consumed.
     */
    public static boolean anything(PsiBuilder builder, int level, Parser condition) {
        return anything(builder, level, condition, null);
    }

    public static boolean anything(PsiBuilder builder, int level, Parser condition, Parser nextCondition) {
        int count = 0;
        while (!builder.eof()) {
            if (nextCondition != null && count > 0 && !nextCondition.parse(builder, level + 1)) break;
            if (!condition.parse(builder, level + 1)) break;
            if (!TOKEN_ADVANCER.parse(builder, level + 1)) break;
            count++;
        }
        return count > 0;
    }

    /** True if the current token is preceded by whitespace (or we are at the end of the file). */
    public static boolean isSpace(@NotNull PsiBuilder builder, int level) {
        return builder.eof() || builder.rawLookup(-1) == TokenType.WHITE_SPACE;
    }

    /**
     * True if a line break separates the current token from the previous significant token,
     * looking through any whitespace and comments in between. A line break directly after a
     * '&' line continuation does not count.
     */
    public static boolean isNewline(@NotNull PsiBuilder builder, int level) {
        if (builder.eof()) return true;
        CharSequence text = builder.getOriginalText();
        boolean lineBreak = false;
        for (int i = -1; ; i--) {
            IElementType type = builder.rawLookup(i);
            if (type == null) return true; // start of file
            if (type == TokenType.WHITE_SPACE) {
                int start = builder.rawTokenTypeStart(i);
                int end = builder.rawTokenTypeStart(i + 1);
                if (StringUtil.contains(text, start, end, '\n')) lineBreak = true;
            } else if (type == NonmemTypes.LINE_CONTINUATION) {
                lineBreak = false;
            } else if (type != NonmemTypes.COMMENT) {
                return lineBreak;
            }
        }
    }

    /**
     * Matches {@code template} or an abbreviation of it of at least three characters, ignoring case,
     * e.g. "EST" or "est" for "ESTIMATION". Shorter names only match when complete ("PK").
     */
    public static boolean prefixOf(@NotNull PsiBuilder builder, int level, @NotNull String template) {
        String text = builder.getTokenText();
        if (text == null) return false;
        boolean matches = text.equalsIgnoreCase(template)
                || (text.length() >= 3 && StringUtil.startsWithIgnoreCase(template, text));
        return matches && TOKEN_ADVANCER.parse(builder, level + 1);
    }

    /**
     * Error recovery for abbreviated code: wraps the rest of the current line in an error element with
     * {@code message}, so that parsing continues with the next statement. Never crosses a record ('$').
     */
    public static boolean errorLine(@NotNull PsiBuilder builder, int level, @NotNull String message) {
        if (builder.eof() || builder.getTokenType() == NonmemTypes.DOLLAR) return false;
        PsiBuilder.Marker marker = builder.mark();
        do {
            builder.advanceLexer();
        } while (!builder.eof() && builder.getTokenType() != NonmemTypes.DOLLAR && !isNewline(builder, level));
        marker.error(message);
        return true;
    }
}
