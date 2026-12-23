package me.yuge.nonmem;

import com.intellij.lang.ASTNode;
import com.intellij.lang.ParserDefinition;
import com.intellij.lang.PsiParser;
import com.intellij.lexer.Lexer;
import com.intellij.openapi.project.Project;
import com.intellij.psi.FileViewProvider;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.tree.IFileElementType;
import com.intellij.psi.tree.TokenSet;
import me.yuge.nonmem.parser.NonmemLexerAdapter;
import me.yuge.nonmem.parser.NonmemParser;
import me.yuge.nonmem.psi.NonmemFile;
import me.yuge.nonmem.psi.NonmemTokenSets;
import me.yuge.nonmem.psi.NonmemTypes;
import org.jetbrains.annotations.NotNull;

public final class NonmemParserDefinition implements ParserDefinition {
    public static final IFileElementType FILE = new IFileElementType(NonmemLanguage.INSTANCE);

    @NotNull
    @Override
    public Lexer createLexer(Project project) {
        return new NonmemLexerAdapter();
    }

    @NotNull
    @Override
    public TokenSet getCommentTokens() {
        return NonmemTokenSets.COMMENTS;
    }

    @NotNull
    @Override
    public TokenSet getStringLiteralElements() {
        return NonmemTokenSets.STRINGS;
    }

    @NotNull
    @Override
    public PsiParser createParser(Project project) {
        return new NonmemParser();
    }

    @NotNull
    @Override
    public IFileElementType getFileNodeType() {
        return FILE;
    }

    @NotNull
    @Override
    public PsiFile createFile(@NotNull FileViewProvider viewProvider) {
        return new NonmemFile(viewProvider);
    }

    @NotNull
    @Override
    public PsiElement createElement(ASTNode node) {
        return NonmemTypes.Factory.createElement(node);
    }
}
