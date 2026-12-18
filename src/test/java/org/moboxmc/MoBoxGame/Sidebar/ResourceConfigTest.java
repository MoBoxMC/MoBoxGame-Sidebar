package org.moboxmc.MoBoxGame.Sidebar;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.moboxmc.MoBoxGame.Lib.Config.Config;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfig;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfigService;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * 内置资源、插件描述文件与模板释放测试。
 */
public class ResourceConfigTest {
    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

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
    public void freshDataDirectoryReleasesSidebarTemplates() throws Exception {
        Path dataDirectory = temporaryFolder.newFolder("fresh-data").toPath().resolve("not-created-yet");
        assertFalse(Files.exists(dataDirectory));

        YamlConfigService service = new YamlConfigService(
                dataDirectory,
                MoBoxGameSidebar.CONFIG_RESOURCE,
                MoBoxGameSidebar.MESSAGES_RESOURCE,
                MoBoxGameSidebar.class);
        Config config = service.getConfig();
        Config messages = service.getMessages();

        assertTrue(Files.isRegularFile(dataDirectory.resolve("config.yml")));
        assertTrue(Files.isRegularFile(dataDirectory.resolve("messages.yml")));
        assertEquals(1,config.getInt("config-version",-1));
        assertTrue(config.contains("overrides.servers"));
        assertTrue(config.getString("integrations.vip.level-format","").contains("{level}"));
        assertFalse(config.contains("server-id"));
        assertEquals("&b[MoBoxGame] &r",messages.getString("prefix",""));
        assertTrue(messages.contains("command.toggle-on"));
        assertTrue(messages.contains("admin.status"));
    }

    @Test
    public void anchorClassLoaderIsUsedForSubpluginResources() throws Exception {
        URLClassLoader isolatedLoader = createIsolatedTemplateLoader();
        try {
            Class<?> anchor = Class.forName(SidebarTemplateAnchor.class.getName(),true,isolatedLoader);
            assertSame(isolatedLoader,anchor.getClassLoader());
            Path dataDirectory = temporaryFolder.newFolder("isolated-data").toPath();

            YamlConfigService service = new YamlConfigService(
                    dataDirectory,
                    "moboxgame/sidebar/isolated-config.yml",
                    "moboxgame/sidebar/isolated-messages.yml",
                    anchor);

            assertEquals("isolated-sidebar-anchor",
                    service.getConfig().getString("source",""));
            assertEquals("&d[IsolatedSidebar] &r",
                    service.getMessages().getString("prefix",""));
            assertTrue(Files.isRegularFile(dataDirectory.resolve("config.yml")));
            assertTrue(Files.isRegularFile(dataDirectory.resolve("messages.yml")));
        } finally {
            isolatedLoader.close();
        }
    }

    @Test
    public void existingConfigAndMessagesAreNotOverwritten() throws Exception {
        Path dataDirectory = temporaryFolder.newFolder("existing-data").toPath();
        YamlConfigService first = new YamlConfigService(
                dataDirectory,
                MoBoxGameSidebar.CONFIG_RESOURCE,
                MoBoxGameSidebar.MESSAGES_RESOURCE,
                MoBoxGameSidebar.class);

        Path configFile = dataDirectory.resolve("config.yml");
        Path messagesFile = dataDirectory.resolve("messages.yml");
        String customConfig = new String(Files.readAllBytes(configFile),StandardCharsets.UTF_8)
                .replace("title: \"&b&lMoBoxGame\"","title: \"&aUserTitle\"")
                + "\n# user-config-marker\n";
        String customMessages = new String(Files.readAllBytes(messagesFile),StandardCharsets.UTF_8)
                .replace("prefix: \"&b[MoBoxGame] &r\"","prefix: \"&d[UserSidebar] &r\"")
                + "\n# user-messages-marker\n";
        Files.write(configFile,customConfig.getBytes(StandardCharsets.UTF_8));
        Files.write(messagesFile,customMessages.getBytes(StandardCharsets.UTF_8));
        assertEquals(1,first.getConfig().getInt("config-version",-1));

        YamlConfigService second = new YamlConfigService(
                dataDirectory,
                MoBoxGameSidebar.CONFIG_RESOURCE,
                MoBoxGameSidebar.MESSAGES_RESOURCE,
                MoBoxGameSidebar.class);

        assertEquals(customConfig,new String(Files.readAllBytes(configFile),StandardCharsets.UTF_8));
        assertEquals(customMessages,new String(Files.readAllBytes(messagesFile),StandardCharsets.UTF_8));
        assertEquals("&aUserTitle",second.getConfig().getString("sidebar.title",""));
        assertEquals("&d[UserSidebar] &r",second.getMessages().getString("prefix",""));
    }

    private URLClassLoader createIsolatedTemplateLoader() throws Exception {
        Path jarFile = temporaryFolder.newFile("sidebar-template-anchor.jar").toPath();
        Map<String,byte[]> entries = new LinkedHashMap<String,byte[]>();
        entries.put(SidebarTemplateAnchor.class.getName().replace('.','/') + ".class",
                readResourceBytes(SidebarTemplateAnchor.class.getName().replace('.','/') + ".class"));
        entries.put("moboxgame/sidebar/isolated-config.yml",utf8(
                "config-version: 1\n"
                        + "messages:\n"
                        + "  file: \"messages.yml\"\n"
                        + "source: \"isolated-sidebar-anchor\"\n"));
        entries.put("moboxgame/sidebar/isolated-messages.yml",utf8(
                "prefix: \"&d[IsolatedSidebar] &r\"\n"));

        JarOutputStream output = new JarOutputStream(Files.newOutputStream(jarFile));
        try {
            for (Map.Entry<String,byte[]> entry : entries.entrySet()) {
                output.putNextEntry(new JarEntry(entry.getKey()));
                output.write(entry.getValue());
                output.closeEntry();
            }
        } finally {
            output.close();
        }
        return new URLClassLoader(new URL[]{jarFile.toUri().toURL()},null);
    }

    private byte[] utf8(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private byte[] readResourceBytes(String resource) throws Exception {
        InputStream input = getClass().getClassLoader().getResourceAsStream(resource);
        assertNotNull("缺少资源：" + resource,input);
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = input.read(buffer)) >= 0) {
                output.write(buffer,0,read);
            }
            return output.toByteArray();
        } finally {
            input.close();
        }
    }

    private Path resourcePath(String resource) throws Exception {
        URL url = getClass().getClassLoader().getResource(resource);
        assertNotNull("缺少资源：" + resource,url);
        return Paths.get(url.toURI());
    }
}
