package me.yuge.nonmem;

import com.intellij.openapi.fileTypes.FileTypeManager;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

public class NonmemFileTypeTest extends BasePlatformTestCase {
    public void testCtlAndModAreNonmemFiles() {
        FileTypeManager manager = FileTypeManager.getInstance();
        assertSame(NonmemFileType.INSTANCE, manager.getFileTypeByFileName("run001.ctl"));
        assertSame(NonmemFileType.INSTANCE, manager.getFileTypeByFileName("run001.mod"));
        assertSame(NonmemFileType.INSTANCE, manager.getFileTypeByFileName("RUN001.MOD"));
    }

    public void testModFileIsParsedAsNonmem() {
        myFixture.configureByText("run001.mod", """
                $PROBLEM mod file
                $PK
                CL = THETA(1)
                $THETA (0, 1)
                """);
        assertInstanceOf(myFixture.getFile(), me.yuge.nonmem.psi.NonmemFile.class);
        myFixture.checkHighlighting();
    }
}
