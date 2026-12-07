package org.moboxmc.MoBoxGame.Sidebar.Config;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfig;

import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 主配置解析与覆盖测试。
 */
public class SidebarSettingsTest {
    @Test
    public void defaultConfigLoadsAllCoreSections() throws Exception {
        SidebarSettings settings = SidebarSettings.load(new YamlConfig(resourcePath(
                "moboxgame/sidebar/config.yml")));

        assertEquals(1,settings.getConfigVersion());
        assertTrue(settings.isDefaultEnabled());
        assertEquals(20,settings.getUpdateIntervalTicks());
        assertEquals(32,settings.getMaxLineLength());
        assertEquals(10,settings.getProfile("world","lobby-01").getLines().size());
        assertTrue(settings.getPointsSettings().isEnabled());
        assertTrue(settings.getVipSettings().isEnabled());
        assertTrue(settings.isPlaceholderApiEnabled());
    }

    @Test
    public void serverOverrideBuildsOnWorldOverride() throws Exception {
        String source = new String(Files.readAllBytes(resourcePath(
                "moboxgame/sidebar/config.yml")),StandardCharsets.UTF_8);
        source = source.replace("  worlds: {}",
                "  worlds:\n"
                        + "    world_nether:\n"
                        + "      title: \"&c&lNether\"\n"
                        + "      lines:\n"
                        + "        - \"&7Nether {player}\"\n"
                        + "        - \"\"");
        source = source.replace("  servers: {}",
                "  servers:\n"
                        + "    lobby-01:\n"
                        + "      title: \"&b&lLobby\"");
        Path file = Files.createTempFile("moboxgame-sidebar-settings-",".yml");
        try {
            Files.write(file,source.getBytes(StandardCharsets.UTF_8));
            SidebarSettings settings = SidebarSettings.load(new YamlConfig(file));
            DisplayProfile profile = settings.getProfile("world_nether","lobby-01");

            assertEquals("&b&lLobby",profile.getTitle());
            assertEquals(2,profile.getLines().size());
            assertEquals("&7Nether {player}",profile.getLines().get(0));
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void futureConfigVersionIsRejected() throws Exception {
        String source = new String(Files.readAllBytes(resourcePath(
                "moboxgame/sidebar/config.yml")),StandardCharsets.UTF_8);
        source = source.replace("config-version: 1","config-version: 2");
        Path file = Files.createTempFile("moboxgame-sidebar-future-",".yml");
        try {
            Files.write(file,source.getBytes(StandardCharsets.UTF_8));
            SidebarSettings.load(new YamlConfig(file));
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    public void defaultOverridesAreEmpty() throws Exception {
        SidebarSettings settings = SidebarSettings.load(new YamlConfig(resourcePath(
                "moboxgame/sidebar/config.yml")));
        assertFalse(settings.getWorldOverrides().containsKey("world"));
        assertFalse(settings.getServerOverrides().containsKey("lobby-01"));
    }

    private Path resourcePath(String resource) throws Exception {
        URL url = getClass().getClassLoader().getResource(resource);
        assertNotNull("缺少资源：" + resource,url);
        return Paths.get(url.toURI());
    }
}