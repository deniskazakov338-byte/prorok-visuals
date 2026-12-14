package com.prorok.visuals;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Запоминает выбранную тему меню между запусками игры. */
public final class GuiConfig {
    private GuiConfig() {}

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("prorokvisuals.properties");
    }

    public static int loadTheme() {
        try (InputStream in = Files.newInputStream(path())) {
            Properties props = new Properties();
            props.load(in);
            int v = Integer.parseInt(props.getProperty("theme", "0"));
            return Math.max(0, Math.min(v, Theme.ALL.length - 1));
        } catch (Exception e) {
            return 0;
        }
    }

    public static void saveTheme(int index) {
        try (OutputStream out = Files.newOutputStream(path())) {
            Properties props = new Properties();
            props.setProperty("theme", String.valueOf(index));
            props.store(out, "Prorok Visuals");
        } catch (IOException ignored) {
            // тему не удалось сохранить, это не критично
        }
    }
}
