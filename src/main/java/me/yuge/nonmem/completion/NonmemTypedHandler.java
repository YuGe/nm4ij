package me.yuge.nonmem.completion;

import com.intellij.codeInsight.AutoPopupController;
import com.intellij.codeInsight.editorActions.TypedHandlerDelegate;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiFile;
import me.yuge.nonmem.psi.NonmemFile;
import org.jetbrains.annotations.NotNull;

/** Opens the completion popup with record names right after '$'. */
public class NonmemTypedHandler extends TypedHandlerDelegate {
    @Override
    public @NotNull Result checkAutoPopup(char charTyped, @NotNull Project project,
                                          @NotNull Editor editor, @NotNull PsiFile file) {
        if (file instanceof NonmemFile && charTyped == '$') {
            AutoPopupController.getInstance(project).scheduleAutoPopup(editor);
            return Result.STOP;
        }
        return Result.CONTINUE;
    }
}
