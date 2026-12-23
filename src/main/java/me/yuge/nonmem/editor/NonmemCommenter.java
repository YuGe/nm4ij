package me.yuge.nonmem.editor;

import com.intellij.lang.Commenter;

/** Enables Comment with Line Comment (Ctrl+/ or Cmd+/) using NONMEM's ';' comments. */
public class NonmemCommenter implements Commenter {
    @Override
    public String getLineCommentPrefix() {
        return ";";
    }

    @Override
    public String getBlockCommentPrefix() {
        return null;
    }

    @Override
    public String getBlockCommentSuffix() {
        return null;
    }

    @Override
    public String getCommentedBlockCommentPrefix() {
        return null;
    }

    @Override
    public String getCommentedBlockCommentSuffix() {
        return null;
    }
}
