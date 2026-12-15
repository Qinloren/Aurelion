package org.bukkit.craftbukkit;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;
import com.zeeyeh.aurelion.config.AurelionRuntimeConfig;
import joptsimple.OptionParser;
import joptsimple.OptionSet;
import joptsimple.util.PathConverter;

import static java.util.Arrays.asList;

public class Main {
    public static final java.time.Instant BOOT_TIME = java.time.Instant.now(); // Paper - track initial start time
    public static boolean useJline = true;
    public static boolean useConsole = true;

    // Paper start - Reset loggers after shutdown
    static {
        System.setProperty("java.util.logging.manager", "io.papermc.paper.log.CustomLogManager");
    }
    // Paper end - Reset loggers after shutdown

    public static void main(String[] args) {
        // Aurelion start - 初始化运行配置
        final AurelionRuntimeConfig runtimeConfig = AurelionRuntimeConfig.initialize();
        runtimeConfig.initializeDirectories();
        final Path logsDirectory = runtimeConfig.logsDirectory();
        try {
            Files.createDirectories(logsDirectory);
        } catch (IOException exception) {
            throw new IllegalStateException("无法创建 Aurelion 日志目录: " + logsDirectory, exception);
        }
        System.setProperty("aurelion.logsDir", logsDirectory.toAbsolutePath().normalize().toString());
        // Aurelion end - 初始化运行配置
        if (System.getProperty("jdk.nio.maxCachedBufferSize") == null) System.setProperty("jdk.nio.maxCachedBufferSize", "262144"); // Paper - cap per-thread NIO cache size; https://www.evanjones.ca/java-bytebuffer-leak.html

        if (System.getProperty("joml.nounsafe") == null) {
            System.setProperty("joml.nounsafe", "true");
        }

        OptionParser parser = new OptionParser() {
            {
                this.acceptsAll(asList("?", "help"), "显示帮助");

                this.acceptsAll(asList("c", "config"), "指定配置文件")
                        .withRequiredArg()
                        .ofType(File.class)
                        .defaultsTo(AurelionRuntimeConfig.get().configDirectory().resolve("server.properties").toFile())
                        .describedAs("配置属性文件");

                this.acceptsAll(asList("P", "plugins"), "配置插件目录")
                        .withRequiredArg()
                        .ofType(File.class)
                        .defaultsTo(runtimeConfig.pluginsDirectory().toFile())
                        .describedAs("插件目录");

                this.acceptsAll(asList("h", "host", "server-ip"), "监听的服务器Ip")
                        .withRequiredArg()
                        .ofType(String.class)
                        .describedAs("服务器主机名或Ip");

                this.acceptsAll(asList("W", "world-dir", "universe", "world-container"), "配置世界目录")
                        .withRequiredArg()
                        .ofType(File.class)
                        .defaultsTo(runtimeConfig.worldsDirectory().toFile())
                        .describedAs("存放世界的目录");

                this.acceptsAll(asList("w", "world", "level-name"), "配置世界名称")
                        .withRequiredArg()
                        .ofType(String.class)
                        .describedAs("世界名称");

                this.acceptsAll(asList("p", "port", "server-port"), "配置监听的服务器端口")
                        .withRequiredArg()
                        .ofType(Integer.class)
                        .describedAs("服务器端口");

                this.accepts("serverId", "配置服务器Id")
                        .withRequiredArg();

                this.accepts("jfrProfile", "启用JFR分析");

                this.accepts("pidFile", "配置PID文件")
                        .withRequiredArg()
                        .withValuesConvertedBy(new PathConverter());

                this.acceptsAll(asList("o", "online-mode"), "配置是否启用正版验证")
                        .withRequiredArg()
                        .ofType(Boolean.class)
                        .describedAs("正版验证");

                this.acceptsAll(asList("s", "size", "max-players"), "配置最大玩家数")
                        .withRequiredArg()
                        .ofType(Integer.class)
                        .describedAs("最大玩家数");

                final Path configDirectory = runtimeConfig.configDirectory();
                this.acceptsAll(asList("b", "bukkit-settings"), "配置 bukkit 配置文件")
                        .withRequiredArg()
                        .ofType(File.class)
                        .defaultsTo(configDirectory.resolve("bukkit.yml").toFile())
                        .describedAs("bukkit.yml 配置文件");

                this.acceptsAll(asList("C", "commands-settings"), "配置 commands 配置文件")
                        .withRequiredArg()
                        .ofType(File.class)
                        .defaultsTo(configDirectory.resolve("commands.yml").toFile())
                        .describedAs("commands.yml 配置文件");

                this.accepts("forceUpgrade", "是否强制升级");
                this.accepts("eraseCache", "是否在世界升级是强制清除缓存");
                this.accepts("recreateRegionFiles", "在世界升级期间是否重新生成区域文件");
                this.accepts("safeMode", "是否仅加载啊原版数据表"); // Paper
                // Aurelion start - 去除 nogui 配置项
                // this.accepts("nogui", "Disables the graphical console");
                // Aurelion end - 去除 nogui 配置项
                this.accepts("nojline", "是否禁用JLine 并模拟原生控制台");

                this.accepts("noconsole", "是否禁用控制台");

                this.acceptsAll(asList("v", "version"), "显示CraftBukkit版本");

                this.accepts("demo", "演示模式");

                this.accepts("bonusChest", "是否启用奖励宝箱");

                this.accepts("initSettings", "创建配置文件后退出"); // SPIGOT-5761: Add initSettings option

                // Paper start - export-config-docs option
                this.accepts("export-config-docs", "导出 paper 配置文档至指定目录后退出")
                        .withRequiredArg()
                        .ofType(File.class)
                        .describedAs("目录路径");
                // Paper end - export-config-docs option

                this.acceptsAll(asList("S", "spigot-settings"), "配置 spigot 配置文件")
                        .withRequiredArg()
                        .ofType(File.class)
                        .defaultsTo(configDirectory.resolve("spigot.yml").toFile())
                        .describedAs("spigot.yml配置文件");

                this.acceptsAll(asList("paper-dir", "paper-settings-directory"), "配置 paper 配置目录")
                        .withRequiredArg()
                        .ofType(File.class)
                        // .defaultsTo(new File(io.papermc.paper.configuration.PaperConfigurations.CONFIG_DIR))
                        .defaultsTo(configDirectory.resolve("paper").toFile())
                        .describedAs("配置目录路径");

                this.acceptsAll(asList("paper", "paper-settings"), "配置 paper 配置文件")
                        .withRequiredArg()
                        .ofType(File.class)
                        .defaultsTo(configDirectory.resolve("paper.yml").toFile())
                        .describedAs("paper.yml 配置文件");

                this.acceptsAll(asList("add-plugin", "add-extra-plugin-jar"), "指定除 plugins 文件夹中的 JAR 文件外还需加载的额外插件 JAR 文件路径。此参数可多次指定，每个额外插件 JAR 文件路径对应一次。")
                        .withRequiredArg()
                        .ofType(File.class)
                        .defaultsTo(new File[] {})
                        .describedAs("插件 jar 文件");

                this.acceptsAll(asList("add-plugin-dir", "add-extra-plugin-dir"), "指定除插件文件夹外还需加载的额外插件目录路径。该参数可多次指定，每个额外插件目录路径对应一次。")
                        .withRequiredArg()
                        .ofType(File.class)
                        .defaultsTo(new File[] {})
                        .describedAs("插件目录");

                this.accepts("server-name", "配置服务器名称")
                        .withRequiredArg()
                        .ofType(String.class)
                        .defaultsTo("Unknown Server")
                        .describedAs("名称");
            }
        };

        OptionSet options = null;

        try {
            options = parser.parse(args);
        } catch (joptsimple.OptionException ex) {
            Logger.getLogger(Main.class.getName()).log(Level.SEVERE, ex.getLocalizedMessage());
        }

        if ((options == null) || (options.has("?"))) {
            try {
                parser.printHelpOn(System.out);
            } catch (IOException ex) {
                Logger.getLogger(Main.class.getName()).log(Level.SEVERE, null, ex);
            }
        } else if (options.has("v")) {
            System.out.println(CraftServer.class.getPackage().getImplementationVersion());
        } else {
            // Do you love Java using + and ! as string based identifiers? I sure do!
            String path = new File(".").getAbsolutePath();
            if (path.contains("!") || path.contains("+")) {
                System.err.println("Cannot run server in a directory with ! or + in the pathname. Please rename the affected folders and try again.");
                return;
            }

            // Paper start - Improve java version check
            boolean skip = Boolean.getBoolean("Paper.IgnoreJavaVersion");
            String javaVersionName = System.getProperty("java.version");
            // J2SE SDK/JRE Version String Naming Convention
            boolean isPreRelease = javaVersionName.contains("-");
            if (isPreRelease) {
                if (!skip) {
                    System.err.println("Unsupported Java detected (" + javaVersionName + "). You are running an unsupported, non official, version. Only general availability versions of Java are supported. Please update your Java version. See https://docs.papermc.io/paper/faq#unsupported-java-detected-what-do-i-do for more information.");
                    return;
                }

                System.err.println("Unsupported Java detected ("+ javaVersionName + "), but the check was skipped. Proceed with caution! ");
            }
            // Paper end - Improve java version check

            try {
                if (options.has("nojline")) {
                    useJline = false;
                }

                if (options.has("noconsole")) {
                    Main.useConsole = false;
                    useJline = false; // Paper
                }

                System.setProperty("library.jansi.version", "Paper"); // Paper - set meaningless jansi version to prevent git builds from crashing on Windows
                System.setProperty("jdk.console", "java.base"); // Paper - revert default console provider back to java.base so we can have our own jline
                io.papermc.pearl.console.log4j.ConsoleShutdown.disableDefaultHooks(); // Paper's shutdown hooks stop logging and restore the terminal once the server has stopped

                io.papermc.paper.PaperBootstrap.boot(options);
            } catch (Throwable t) {
                t.printStackTrace();
            }
        }
    }
}
