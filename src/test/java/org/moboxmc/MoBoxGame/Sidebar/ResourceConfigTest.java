package org.moboxmc.MoBoxGame.Sidebar;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Config.Config;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfig;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfigService;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 内置资源与插件描述文件测试。
 */
public class ResourceConfigTest {
    @Test
    public void pluginDescriptorIsUsable() throws Exception {
        YamlConfig plugin = new YamlConfig(resourcePath("plugin.yml"));

        assertEquals("MoBoxGame-Sidebar",plugin.getString("name",""));
        assertEquals("org.moboxmc.MoBoxGame.Sidebar.MoBoxGameSidebar",plugin.getString("main",""));
        assertTrue(plugin.getStringList("depend").contains("MoBoxGame-Lib"));
        assertTrue(plugin.getStringList("softdepend").contains("MoBoxGame-Points"));
        assertTrue(plugin.getSection("commands").contains("sidebar"));
        assertTrue(plugin.getSection("permissions").asMap().containsKey("moboxgame.sidebar.admin.reload"));
    }

    @Test
    public void defaultConfigAndMessagesUseLibTemplates() throws Exception {
        Path dataDirectory = Files.createTempDirectory("moboxgame-sidebar-config-");
        try {
            YamlConfigService service = new YamlConfigService(dataDirectory,
                    "moboxgame/sidebar/config.yml","moboxgame/sidebar/messages.yml");
            Config config = service.getConfig();
            Config messages = service.getMessages();

            assertEquals(1,config.getInt("config-version",-1));
            assertTrue(config.contains("overrides.servers"));
            assertTrue(config.getString("integrations.vip.level-format","").contains("{level}"));
            assertFalse(config.contains("server-id"));
            assertEquals("&b[MoBoxGame] &r",messages.getString("prefix",""));
            assertTrue(messages.contains("command.toggle-on"));
            assertTrue(messages.contains("admin.status"));
        } finally {
            deleteIfExists(dataDirectory.resolve("config.yml"));
            deleteIfExists(dataDirectory.resolve("messages.yml"));
            deleteIfExists(dataDirectory);
        }
    }

    private Path resourcePath(String resource) throws Exception {
        URL url = getClass().getClassLoader().getResource(resource);
        assertNotNull("缺少资源：" + resource,url);
        return Paths.get(url.toURI());
    }

    private void deleteIfExists(Path path) throws Exception {
        if (path != null) {
            Files.deleteIfExists(path);
        }
    }
}