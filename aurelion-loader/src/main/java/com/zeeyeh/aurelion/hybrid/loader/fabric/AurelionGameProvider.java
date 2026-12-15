package com.zeeyeh.aurelion.hybrid.loader.fabric;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.impl.FabricLoaderImpl;
import net.fabricmc.loader.impl.game.GameProvider;
import net.fabricmc.loader.impl.game.LibClassifier;
import net.fabricmc.loader.impl.game.minecraft.patch.BrandingPatch;
import net.fabricmc.loader.impl.game.patch.GameTransformer;
import net.fabricmc.loader.impl.launch.FabricLauncher;
import net.fabricmc.loader.impl.launch.MappingConfiguration;
import net.fabricmc.loader.impl.metadata.BuiltinModMetadata;
import net.fabricmc.loader.impl.util.Arguments;
import net.fabricmc.loader.impl.util.LoaderUtil;
import net.fabricmc.loader.impl.util.SystemProperties;
import net.fabricmc.loader.impl.util.UrlUtil;

/** Paper-specific game layout and entry point; mod loading remains in Fabric's Knot. */
public final class AurelionGameProvider implements GameProvider {
    private static final String ENTRYPOINT = "org.bukkit.craftbukkit.Main";
    private static final Set<String> SENSITIVE_OPTIONS = Set.of(
        "accesstoken", "clientid", "profileproperties", "proxypass", "proxyuser",
        "username", "userproperties", "uuid", "xuid", "password", "token", "secret"
    );

    // The source-level FabricRuntime hooks replace the vanilla EntrypointPatch.
    // Native branding, class tweakers and Mixin transformation remain enabled.
    private final GameTransformer transformer = new GameTransformer(new BrandingPatch());
    private final Arguments arguments = new Arguments();
    private String[] launchArguments = new String[0];
    private String gameVersion;
    private List<Path> gamePaths = List.of();
    private List<Path> targetPaths = List.of();
    private Set<Path> parentPaths = Set.of();
    private final Path launchDirectory = Path.of("").toAbsolutePath().normalize();

    // Markers specific to Paper's compiled server and split development resources.
    private enum Library implements LibClassifier.LibraryType {
        MINECRAFT("net/minecraft/server/MinecraftServer.class"),
        PAPER("org/bukkit/craftbukkit/Main.class"),
        VERSION("version.json");

        private final String[] paths;

        Library(final String... paths) {
            this.paths = paths;
        }

        @Override
        public boolean isApplicable(final EnvType env) {
            return env == EnvType.SERVER;
        }

        @Override
        public String[] getPaths() {
            return this.paths.clone();
        }
    }

    @Override
    public boolean locateGame(final FabricLauncher launcher, final String[] args) {
        if (launcher.getEnvironmentType() != EnvType.SERVER) {
            return false;
        }
        this.launchArguments = args.clone();
        this.arguments.parse(args.clone());
        this.gameVersion = System.getProperty(SystemProperties.GAME_VERSION);
        if (this.gameVersion == null || this.gameVersion.isBlank()) {
            throw new IllegalStateException("Missing -Dfabric.gameVersion (set by Aurelion Gradle run tasks)");
        }
        try {
            final LibClassifier<Library> classifier = new LibClassifier<>(Library.class, EnvType.SERVER, this);
            classifier.process(launcher.getClassPath());
            final Path minecraft = classifier.getOrigin(Library.MINECRAFT);
            final Path paper = classifier.getOrigin(Library.PAPER);
            if (minecraft == null || paper == null) {
                System.err.println("[Aurelion/Fabric] Missing Minecraft or Paper code source");
                return false;
            }
            final Path provider = LoaderUtil.normalizeExistingPath(UrlUtil.getCodeSource(getClass()));
            if (provider.equals(minecraft) || provider.equals(paper)) {
                throw new IllegalStateException("Loader and server must be on separate code sources");
            }
            final LinkedHashSet<Path> game = new LinkedHashSet<>();
            game.add(minecraft);
            game.add(paper);
            final Path resources = classifier.getOrigin(Library.VERSION);
            if (resources != null) {
                game.add(resources);
            }
            this.gamePaths = List.copyOf(game);
            this.parentPaths = Set.copyOf(classifier.getSystemLibraries());
            final LinkedHashSet<Path> target = new LinkedHashSet<>();
            for (final Path entry : launcher.getClassPath()) {
                final Path path = LoaderUtil.normalizeExistingPath(entry);
                if (!this.parentPaths.contains(path)) {
                    target.add(path);
                }
            }
            if (!target.containsAll(this.gamePaths)) {
                throw new IllegalStateException("Game paths are not all in the target classpath: " + this.gamePaths);
            }
            this.targetPaths = List.copyOf(target);
            System.out.println("[Aurelion/Fabric] Provider: " + provider);
            System.out.println("[Aurelion/Fabric] Game: " + this.gamePaths);
            System.out.println("[Aurelion/Fabric] Parent libraries: " + this.parentPaths.size()
                + ", target paths: " + this.targetPaths.size());
            return true;
        } catch (final IOException exception) {
            throw new IllegalStateException("Cannot classify Aurelion runtime", exception);
        }
    }

    @Override
    public String getGameId() {
        return "minecraft";
    }

    @Override
    public String getGameName() {
        return "Aurelion";
    }

    @Override
    public String getRawGameVersion() {
        return this.gameVersion;
    }

    @Override
    public String getNormalizedGameVersion() {
        return this.gameVersion;
    }

    @Override
    public Collection<BuiltinMod> getBuiltinMods() {
        return List.of(new BuiltinMod(this.gamePaths,
            new BuiltinModMetadata.Builder(getGameId(), getNormalizedGameVersion()).setName("Minecraft").build()));
    }

    @Override
    public String getEntrypoint() {
        return ENTRYPOINT;
    }

    @Override
    public Path getLaunchDirectory() {
        return this.launchDirectory;
    }

    @Override
    public boolean requiresUrlClassLoader() {
        return false;
    }

    @Override
    public Set<BuiltinTransform> getBuiltinTransforms(final String className) {
        if (className.startsWith("net.minecraft.") || className.startsWith("com.mojang.blaze3d.")
            || className.startsWith("com.mojang.math.") || className.startsWith("com.mojang.renderpearl.")) {
            return Set.of(BuiltinTransform.WIDEN_ALL_PACKAGE_ACCESS, BuiltinTransform.CLASS_TWEAKS);
        }
        return Set.of(BuiltinTransform.STRIP_ENVIRONMENT);
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public String getRuntimeNamespace(final String defaultNamespace) {
        return MappingConfiguration.OFFICIAL_NAMESPACE;
    }

    @Override
    public String getDefaultModDistributionNamespace(final String defaultNamespace) {
        return MappingConfiguration.OFFICIAL_NAMESPACE;
    }

    @Override
    public void initialize(final FabricLauncher launcher) {
        launcher.setValidParentClassPath(this.parentPaths);
        final MappingConfiguration mappings = launcher.getMappingConfiguration();
        if (!MappingConfiguration.OFFICIAL_NAMESPACE.equals(mappings.getRuntimeNamespace())
            || !MappingConfiguration.OFFICIAL_NAMESPACE.equals(mappings.getDefaultModDistributionNamespace())) {
            throw new IllegalStateException("Aurelion 26.4 expects official (unobfuscated) mappings");
        }
        final var share = FabricLoaderImpl.INSTANCE.getObjectShare();
        share.put("fabric-loader:inputGameJar", this.gamePaths.get(0));
        share.put("fabric-loader:inputGameJars", this.gamePaths);
        this.transformer.locateEntrypoints(launcher, this.gamePaths);
        // Keep Fabric's built-in logger until Paper configures its custom Log4j stack.
        // In particular, do not resolve Paper classes or Log4j appenders before unlock.
        System.out.println("[Aurelion/Fabric] Game transformer prepared; namespace=official");
    }

    @Override
    public GameTransformer getEntrypointTransformer() {
        return this.transformer;
    }

    @Override
    public void unlockClassPath(final FabricLauncher launcher) {
        for (final Path path : this.targetPaths) {
            launcher.addToClassPath(path);
        }
        System.out.println("[Aurelion/Fabric] Game classpath unlocked");
    }

    @Override
    public void launch(final ClassLoader loader) {
        try {
            // Load through Knot, never through the application classloader.
            final Class<?> main = Class.forName(ENTRYPOINT, false, loader);
            if (main.getClassLoader() != loader) {
                throw new IllegalStateException("Paper did not resolve through the Knot loader");
            }
            FabricRuntime.activate(loader);
            System.out.println("[Aurelion/Fabric] Paper classloader: " + loader);
            main.getMethod("main", String[].class).invoke(null, (Object) this.launchArguments.clone());
        } catch (final InvocationTargetException exception) {
            throw new IllegalStateException("Paper startup failed", exception.getCause());
        } catch (final ReflectiveOperationException exception) {
            throw new IllegalStateException("Cannot invoke Paper entry point", exception);
        }
    }

    @Override
    public Arguments getArguments() {
        return this.arguments;
    }

    @Override
    public String[] getLaunchArguments(final boolean sanitize) {
        if (!sanitize) {
            return this.launchArguments.clone();
        }
        final List<String> safe = new ArrayList<>();
        for (int index = 0; index < this.launchArguments.length; index++) {
            final String argument = this.launchArguments[index];
            if (argument.startsWith("--")) {
                final String option = argument.substring(2);
                final int equals = option.indexOf('=');
                final String key = (equals < 0 ? option : option.substring(0, equals)).toLowerCase(Locale.ROOT);
                if (SENSITIVE_OPTIONS.contains(key)) {
                    if (equals < 0 && index + 1 < this.launchArguments.length && !this.launchArguments[index + 1].startsWith("-")) {
                        index++;
                    }
                    continue;
                }
            }
            safe.add(argument);
        }
        return safe.toArray(String[]::new);
    }

    @Override
    public boolean canOpenErrorGui() {
        return false;
    }
}
