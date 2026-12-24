package me.yuge.nonmem.structure;

import com.intellij.ide.structureView.StructureViewBuilder;
import com.intellij.ide.structureView.StructureViewModel;
import com.intellij.ide.structureView.StructureViewModelBase;
import com.intellij.ide.structureView.StructureViewTreeElement;
import com.intellij.ide.structureView.TreeBasedStructureViewBuilder;
import com.intellij.lang.PsiStructureViewFactory;
import com.intellij.openapi.editor.Editor;
import com.intellij.psi.PsiFile;
import me.yuge.nonmem.psi.NonmemFile;
import me.yuge.nonmem.psi.NonmemInitialValue;
import me.yuge.nonmem.psi.NonmemRecord;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Structure tool window: problems, their records, and the parameters of $THETA / $OMEGA / $SIGMA. */
public class NonmemStructureViewFactory implements PsiStructureViewFactory {
    @Override
    public @Nullable StructureViewBuilder getStructureViewBuilder(@NotNull PsiFile psiFile) {
        if (!(psiFile instanceof NonmemFile file)) return null;
        return new TreeBasedStructureViewBuilder() {
            @Override
            public @NotNull StructureViewModel createStructureViewModel(@Nullable Editor editor) {
                return new Model(file, editor);
            }

            @Override
            public boolean isRootNodeShown() {
                return false;
            }
        };
    }

    private static final class Model extends StructureViewModelBase implements StructureViewModel.ElementInfoProvider {
        Model(@NotNull NonmemFile file, @Nullable Editor editor) {
            super(file, editor, NonmemStructureElements.file(file));
            // Autoscroll from source selects the record / parameter at the caret.
            withSuitableClasses(NonmemRecord.class, NonmemInitialValue.class);
        }

        @Override
        public boolean isAlwaysShowsPlus(StructureViewTreeElement element) {
            return false;
        }

        @Override
        public boolean isAlwaysLeaf(StructureViewTreeElement element) {
            return false;
        }
    }
}
