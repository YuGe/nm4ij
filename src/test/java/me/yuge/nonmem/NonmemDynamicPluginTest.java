package me.yuge.nonmem;

import com.intellij.ide.plugins.DynamicPlugins;
import com.intellij.ide.plugins.PluginMainDescriptor;
import com.intellij.ide.plugins.PluginManagerCore;
import com.intellij.openapi.extensions.PluginId;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

/**
 * The plugin must stay a "dynamic plugin" (installed / uninstalled without restarting the IDE):
 * only dynamic extension points, no components, ... The platform logs the reason when this fails.
 */
public class NonmemDynamicPluginTest extends BasePlatformTestCase {
    public void testPluginCanBeLoadedAndUnloadedWithoutRestart() {
        var descriptor = PluginManagerCore.getPlugin(PluginId.getId("me.yuge.nm4ij"));
        assertNotNull("plugin not loaded in the test IDE", descriptor);
        PluginMainDescriptor main = (PluginMainDescriptor) descriptor;
        assertTrue("checkCanUnloadWithoutRestart", DynamicPlugins.INSTANCE.checkCanUnloadWithoutRestart(main));
        assertTrue("checkCanLoadWithoutRestart", DynamicPlugins.INSTANCE.checkCanLoadWithoutRestart(main));
    }
}
