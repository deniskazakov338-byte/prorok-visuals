package com.prorok.visuals;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

/**
 * Сохранение и загрузка настроек визуала, обмен ими по коду.
 * В конфиг попадают только настройки этого мода (включённые функции, их параметры, тема, плащ и костюм).
 */
public final class ConfigManager {
    private ConfigManager() {}

    /** Публичный сервис, куда выкладываются конфиги. Любой, у кого есть код, может его скачать. */
    private static final String PASTE_HOST = "https://paste.rs";
    private static final int MAX_CONFIG_CHARS = 60_000;
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private static volatile String status = "";

    public static String status() { return status; }

    private static void setStatus(String s) { status = s; }

    // ---------------------------------------------------------------- файлы

    private static Path baseDir() {
        return FabricLoader.getInstance().getConfigDir().resolve("prorokvisuals");
    }

    private static Path configsDir() {
        return baseDir().resolve("configs");
    }

    public static String cleanName(String raw) {
        String n = raw == null ? "" : raw.trim().replaceAll("[^A-Za-z0-9 _-]", "");
        if (n.length() > 24) n = n.substring(0, 24);
        return n.isEmpty() ? "config" : n;
    }

    public static List<String> listNames() {
        List<String> names = new ArrayList<>();
        try {
            if (!Files.isDirectory(configsDir())) return names;
            try (Stream<Path> files = Files.list(configsDir())) {
                files.forEach(p -> {
                    String f = p.getFileName().toString();
                    if (f.endsWith(".json")) names.add(f.substring(0, f.length() - 5));
                });
            }
        } catch (IOException ignored) {
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    public static void save(String rawName) {
        String name = cleanName(rawName);
        try {
            Files.createDirectories(configsDir());
            Files.writeString(configsDir().resolve(name + ".json"), export().toString(), StandardCharsets.UTF_8);
            setStatus("Saved config \"" + name + "\"");
        } catch (IOException e) {
            setStatus("Could not save: " + e.getMessage());
        }
    }

    public static void load(String name) {
        try {
            String text = Files.readString(configsDir().resolve(cleanName(name) + ".json"), StandardCharsets.UTF_8);
            applyText(text);
            setStatus("Loaded config \"" + name + "\"");
        } catch (Exception e) {
            setStatus("Could not load: " + e.getMessage());
        }
    }

    public static void delete(String name) {
        try {
            Files.deleteIfExists(configsDir().resolve(cleanName(name) + ".json"));
            setStatus("Deleted \"" + name + "\"");
        } catch (IOException e) {
            setStatus("Could not delete: " + e.getMessage());
        }
    }

    /** Автосохранение: настройки сохраняются при закрытии меню и выходе из игры. */
    public static void saveLast() {
        try {
            Files.createDirectories(baseDir());
            Files.writeString(baseDir().resolve("last.json"), export().toString(), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    public static void loadLast() {
        try {
            Path p = baseDir().resolve("last.json");
            if (Files.exists(p)) applyText(Files.readString(p, StandardCharsets.UTF_8));
        } catch (Exception ignored) {
        }
    }

    // ---------------------------------------------------------------- формат

    public static JsonObject export() {
        JsonObject root = new JsonObject();
        root.addProperty("version", 1);
        root.addProperty("theme", ClickGuiScreen.themeName());
        root.addProperty("cape", Cosmetics.capeName());
        root.addProperty("costume", Cosmetics.costumeName());

        JsonObject modules = new JsonObject();
        for (Module m : ModuleManager.all()) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.isEnabled());
            JsonObject st = new JsonObject();
            for (Setting s : m.settings) {
                if (s instanceof BoolSetting b) st.addProperty(s.name, b.value);
                else if (s instanceof NumberSetting n) st.addProperty(s.name, n.value);
                else if (s instanceof ModeSetting md) st.addProperty(s.name, md.current());
            }
            o.add("settings", st);
            modules.add(m.name, o);
        }
        root.add("modules", modules);
        return root;
    }

    /** Применяет конфиг. Читает только известные настройки и ограничивает значения допустимыми. */
    public static void applyText(String text) {
        if (text == null || text.length() > MAX_CONFIG_CHARS) throw new IllegalArgumentException("Config is too large");
        JsonElement parsed = JsonParser.parseString(text);
        if (!parsed.isJsonObject()) throw new IllegalArgumentException("Not a config");
        JsonObject root = parsed.getAsJsonObject();

        if (root.has("theme")) {
            try { ClickGuiScreen.applyThemeName(root.get("theme").getAsString()); } catch (Exception ignored) {}
        }
        if (root.has("cape")) {
            try { Cosmetics.setCapeByName(root.get("cape").getAsString()); } catch (Exception ignored) {}
        }
        if (root.has("costume")) {
            try { Cosmetics.setCostumeByName(root.get("costume").getAsString()); } catch (Exception ignored) {}
        }

        if (!root.has("modules") || !root.get("modules").isJsonObject()) return;
        JsonObject modules = root.getAsJsonObject("modules");

        for (Module m : ModuleManager.all()) {
            JsonElement el = modules.get(m.name);
            if (el == null || !el.isJsonObject()) continue;
            JsonObject o = el.getAsJsonObject();

            if (o.has("settings") && o.get("settings").isJsonObject()) {
                JsonObject st = o.getAsJsonObject("settings");
                for (Setting s : m.settings) {
                    JsonElement v = st.get(s.name);
                    if (v == null || v.isJsonNull()) continue;
                    try {
                        if (s instanceof BoolSetting b) {
                            b.value = v.getAsBoolean();
                        } else if (s instanceof NumberSetting n) {
                            n.set(v.getAsDouble());
                        } else if (s instanceof ModeSetting md) {
                            int i = md.modes.indexOf(v.getAsString());
                            if (i >= 0) md.index = i;
                        }
                        m.onSettingChanged(s);
                    } catch (Exception ignored) {
                    }
                }
            }
            if (o.has("enabled")) {
                try { m.setEnabled(o.get("enabled").getAsBoolean()); } catch (Exception ignored) {}
            }
        }
    }

    // ---------------------------------------------------------------- обмен кодом

    public static void copyToClipboard() {
        MinecraftClient.getInstance().keyboard.setClipboard(export().toString());
        setStatus("Config copied to clipboard");
    }

    public static void applyClipboard() {
        try {
            applyText(MinecraftClient.getInstance().keyboard.getClipboard());
            setStatus("Config applied from clipboard");
        } catch (Exception e) {
            setStatus("Clipboard does not contain a valid config");
        }
    }

    /** Выкладывает текущий конфиг на публичный сервис и копирует короткий код в буфер обмена. */
    public static void publish() {
        final String body = export().toString();
        setStatus("Publishing...");
        Thread t = new Thread(() -> {
            try {
                HttpRequest req = HttpRequest.newBuilder(URI.create(PASTE_HOST))
                        .timeout(Duration.ofSeconds(15))
                        .header("Content-Type", "text/plain; charset=utf-8")
                        .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                        .build();
                HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
                String url = res.body() == null ? "" : res.body().trim();
                String code = url.substring(url.lastIndexOf('/') + 1);
                if (res.statusCode() / 100 != 2 || !code.matches("[A-Za-z0-9]{2,16}")) {
                    throw new IOException("unexpected response (" + res.statusCode() + ")");
                }
                MinecraftClient client = MinecraftClient.getInstance();
                client.execute(() -> client.keyboard.setClipboard(code));
                setStatus("Published! Share code: " + code + " (copied)");
            } catch (Exception e) {
                setStatus("Publish failed: " + e.getMessage());
            }
        }, "prorokvisuals-config-upload");
        t.setDaemon(true);
        t.start();
    }

    /** Скачивает чужой конфиг по короткому коду и применяет его. */
    public static void download(String rawCode) {
        final String code = rawCode == null ? "" : rawCode.trim();
        if (!code.matches("[A-Za-z0-9]{2,16}")) {
            setStatus("Type a valid share code first");
            return;
        }
        setStatus("Downloading...");
        Thread t = new Thread(() -> {
            try {
                HttpRequest req = HttpRequest.newBuilder(URI.create(PASTE_HOST + "/" + code))
                        .timeout(Duration.ofSeconds(15)).GET().build();
                HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() / 100 != 2) throw new IOException("code not found (" + res.statusCode() + ")");
                final String text = res.body();
                MinecraftClient client = MinecraftClient.getInstance();
                client.execute(() -> {
                    try {
                        applyText(text);
                        setStatus("Downloaded and applied config " + code);
                    } catch (Exception e) {
                        setStatus("That code is not a valid config");
                    }
                });
            } catch (Exception e) {
                setStatus("Download failed: " + e.getMessage());
            }
        }, "prorokvisuals-config-download");
        t.setDaemon(true);
        t.start();
    }
}
