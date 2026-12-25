package me.yuge.nonmem.formatter;

import com.intellij.formatting.FormattingContext;
import com.intellij.formatting.FormattingModel;
import com.intellij.formatting.FormattingModelBuilder;
import com.intellij.formatting.FormattingModelProvider;
import com.intellij.formatting.Indent;
import org.jetbrains.annotations.NotNull;

/** Reformat Code (Ctrl+Alt+L / Cmd+Opt+L) for NONMEM control streams; see {@link NonmemBlock}. */
public class NonmemFormattingModelBuilder implements FormattingModelBuilder {
    @Override
    public @NotNull FormattingModel createModel(@NotNull FormattingContext context) {
        return FormattingModelProvider.createFormattingModelForPsiFile(
                context.getContainingFile(),
                new NonmemBlock(context.getContainingFile().getNode(), Indent.getNoneIndent(), null,
                        new NonmemSpacing(context.getCodeStyleSettings(),
                                new NonmemCommentAlignment(context.getContainingFile()))),
                context.getCodeStyleSettings());
    }
}
