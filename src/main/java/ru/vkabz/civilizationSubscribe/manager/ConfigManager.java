package ru.vkabz.civilizationSubscribe.manager;

import ru.vkabz.civilizationSubscribe.CivilizationSubscribe;
import ru.vkabz.civilizationSubscribe.config.PluginConfig;
import space.arim.dazzleconf.ConfigurationFactory;
import space.arim.dazzleconf.ConfigurationOptions;
import space.arim.dazzleconf.error.InvalidConfigException;
import space.arim.dazzleconf.ext.snakeyaml.SnakeYamlConfigurationFactory;
import space.arim.dazzleconf.ext.snakeyaml.SnakeYamlOptions;
import space.arim.dazzleconf.helper.ConfigurationHelper;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * Загружает и обновляет конфигурации плагина через dazzleconf.
 */
public class ConfigManager {

    private final CivilizationSubscribe plugin;
    private PluginConfig pluginConfig;
    private ConfigurationHelper<PluginConfig> pluginConfigHelper;

    public ConfigManager(CivilizationSubscribe plugin) {
        this.plugin = plugin;
    }

    public void load() {
        Path folder = plugin.getDataFolder().toPath();
        SnakeYamlOptions yamlOptions = new SnakeYamlOptions.Builder().build();

        pluginConfig = loadConfig(
            folder,
            "config.yml",
            PluginConfig.class,
            yamlOptions,
            helper -> this.pluginConfigHelper = helper
        );

        plugin.getLogger().info("✓ Конфигурация загружена");
    }

    public void reload() {
        if (pluginConfigHelper == null) {
            load();
            return;
        }
        try {
            pluginConfig = pluginConfigHelper.reloadConfigData();
            plugin.getLogger().info("✓ Конфигурация перезагружена");
        } catch (IOException | InvalidConfigException e) {
            plugin.getLogger().severe("✗ Ошибка перезагрузки config.yml: " + e.getMessage());
        }
    }

    private <T> T loadConfig(
        Path folder,
        String fileName,
        Class<T> configClass,
        SnakeYamlOptions yamlOptions,
        java.util.function.Consumer<ConfigurationHelper<T>> helperConsumer
    ) {
        createDirectoriesIfMissing(folder);

        ConfigurationFactory<T> factory = SnakeYamlConfigurationFactory.create(
            configClass,
            ConfigurationOptions.defaults(),
            yamlOptions
        );

        ConfigurationHelper<T> helper = new ConfigurationHelper<>(folder, fileName, factory);
        helperConsumer.accept(helper);

        try {
            Path targetFile = folder.resolve(fileName);
            writeDefaultsIfMissing(targetFile, factory);

            T data = helper.reloadConfigData();
            plugin.getLogger().info("  ✓ " + fileName + " загружен");
            return data;
        } catch (IOException ex) {
            plugin.getLogger().warning("  ⚠ " + fileName + " не найден, использую значения по умолчанию");
            return factory.loadDefaults();
        } catch (InvalidConfigException ex) {
            plugin.getLogger().severe("  ✗ Неверный формат " + fileName + ": " + ex.getMessage());
            return factory.loadDefaults();
        }
    }

    private void createDirectoriesIfMissing(Path folder) {
        try {
            Files.createDirectories(folder);
        } catch (IOException ex) {
            plugin.getLogger().severe("  ✗ Не удалось создать папку конфигов " + folder + ": " + ex.getMessage());
        }
    }

    private <T> void writeDefaultsIfMissing(Path file, ConfigurationFactory<T> factory) throws IOException {
        if (Files.exists(file)) {
            return;
        }

        createDirectoriesIfMissing(file.getParent());
        T defaults = factory.loadDefaults();
        try (OutputStream outputStream = Files.newOutputStream(file, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            factory.write(defaults, outputStream);
            plugin.getLogger().info("  ✓ " + file.getFileName() + " создан по умолчанию");
        }
    }

    public PluginConfig getConfig() {
        return pluginConfig;
    }
}
