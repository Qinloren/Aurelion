package com.zeeyeh.aurelion.config;

import org.bukkit.configuration.file.YamlConfiguration;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Aurelion 运行时配置
 * @author Qinloren
 * @date 2026/12/15 14:16
 */
public class AurelionRuntimeConfig {

    private static final String CONFIG_FILE = "aurelion.yml";

    private static AurelionRuntimeConfig instance;
    private final Path workingDirectory;
    private final YamlConfiguration configuration;

    private AurelionRuntimeConfig(final Path workingDirectory, final YamlConfiguration configuration) {
        this.workingDirectory = workingDirectory;
        this.configuration = configuration;
    }

    public static synchronized AurelionRuntimeConfig initialize() {
        if (instance != null) {
            return instance;
        }
        final Path workingDirectory = Path.of("").toAbsolutePath().normalize();
        final Path configDirectory = workingDirectory.resolve("config");
        try {
            Files.createDirectories(configDirectory);
        } catch (IOException exception) {
            throw new IllegalStateException("无法创建 Aurelion 配置目录: " + configDirectory, exception);
        }
        final Path configPath = configDirectory.resolve(CONFIG_FILE);
        try {
            Files.createDirectories(workingDirectory);
            if (Files.notExists(configPath)) {
                Files.createFile(configPath);
            }
        } catch (final IOException exception) {
            throw new IllegalStateException("无法创建 Aurelion 配置文件：" + configPath, exception);
        }
        final YamlConfiguration configuration = YamlConfiguration.loadConfiguration(configPath.toFile());
        setDefault(configuration, "config-version", 1);
        setDefault(configuration, "runtime.directories.plugins", "plugins");
        setDefault(configuration, "runtime.directories.config", "config");
        setDefault(configuration, "runtime.directories.logs", "logs/server");
        setDefault(configuration, "runtime.directories.worlds", "worlds");
        setDefault(configuration, "runtime.directories.cache", "cache");
        setDefault(configuration, "runtime.directories.crash-reports", "logs/crash-reports");
        setDefault(configuration, "runtime.directories.backups", "backups");
        try {
            configuration.save(configPath.toFile());
        } catch (final IOException exception) {
            throw new IllegalStateException("无法保存 Aurelion 配置文件: " + configPath, exception);
        }
        instance = new AurelionRuntimeConfig(workingDirectory, configuration);
        return instance;
    }

    public void initializeDirectories() {
        final Path[] directories = {
            this.pluginsDirectory(),
            this.configDirectory(),
            this.logsDirectory(),
            this.worldsDirectory(),
            this.cacheDirectory(),
            this.crashReportsDirectory(),
            this.backupsDirectory()
        };
        for (final Path directory : directories) {
            try {
                Files.createDirectories(directory);
                if (!Files.isDirectory(directory)) {
                    throw new IllegalStateException("Aurelion 目录路径不是有效目录: " + directory);
                }
            } catch (final IOException exception) {
                throw new IllegalStateException("无法初始化 Aurelion 运行目录" + directory, exception);
            }
        }
    }

    private static void setDefault(final YamlConfiguration configuration, final String path, final Object value) {
        if (!configuration.contains(path)) {
            configuration.set(path, value);
        }
    }

    public static AurelionRuntimeConfig get() {
        return Objects.requireNonNull(instance, "AureRuntimeConfig 尚未初始化");
    }

    public Path workingDirectory() {
        return workingDirectory;
    }

    public Path pluginsDirectory() {
        return resolveDirectory("plugins");
    }

    public Path configDirectory() {
        return resolveDirectory("config");
    }

    public Path logsDirectory() {
        return resolveDirectory("logs");
    }

    public Path worldsDirectory() {
        return resolveDirectory("worlds");
    }

    public Path cacheDirectory() {
        return resolveDirectory("cache");
    }

    public Path crashReportsDirectory() {
        return resolveDirectory("crash-reports");
    }

    public Path backupsDirectory() {
        return resolveDirectory("backups");
    }

    private Path resolveDirectory(final String name) {
        final String configurePath = this.configuration.getString("runtime.directories." + name);
        if (configurePath == null || configurePath.isBlank()) {
            throw new IllegalStateException("Aurelion 目录配置无效: " + name);
        }
        final Path path;
        try {
            path = Path.of(configurePath);
        } catch (final InvalidPathException exception) {
            throw new IllegalStateException("Aurelion 目录路径格式错误: " + name, exception);
        }
        return ((path.isAbsolute()) ? path : this.workingDirectory().resolve(path))
            .toAbsolutePath().normalize();
    }
}
