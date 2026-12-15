package com.zeeyeh.aurelion.hybrid.loader;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Aurelion 同意模组加载器生命周期协调器
 * @author Qinloren
 * @date 2026/12/15 16:10
 */
public final class ModLoaderCoordinator {
    private final List<ModLoaderAdapter> adapters = new ArrayList<>();
    private final Set<ModLoader> registeredLoaders = EnumSet.noneOf(ModLoader.class);
    private boolean discovered;
    private boolean prepared;
    private boolean initialized;

    /**
     * 注册加载器适配器
     */
    public void register(final ModLoaderAdapter adapter) {
        if (adapter == null) {
            throw new IllegalArgumentException("模组加载适配器不能为空");
        }
        if (discovered) {
            throw new IllegalStateException("在发现后无法注册适配器");
        }
        if (!registeredLoaders.add(adapter.loader())) {
            throw new IllegalStateException("重复的模组加载器: " + adapter.loader());
        }
        this.adapters.add(adapter);
    }

    /**
     * 发现所有加载器的模组
     */
    public void discoverAll() throws Exception {
        this.checkNotDiscovered();
        for (final ModLoaderAdapter adapter : this.adapters) {
            adapter.discover();
        }
        this.discovered = true;
    }

    /**
     * 准备所有加载器的运行环境
     */
    public void prepareAll() throws Exception {
        if (!this.discovered || this.prepared) {
            throw new IllegalStateException("无效的模组加载器准备状态");
        }
        for (final ModLoaderAdapter adapter : this.adapters) {
            adapter.prepare();
        }
        this.prepared = true;
    }

    /**
     * 初始化所有加载器
     */
    public void initializeAll() throws Exception {
        if (!this.prepared || this.initialized) {
            throw new IllegalStateException("无效的模组加载器初始化状态");
        }
        for (final ModLoaderAdapter adapter : this.adapters) {
            adapter.initialize();
        }
        this.initialized = true;
    }

    /**
     * 逆序关闭加载器
     */
    public void shutdownAll() throws Exception {
        Exception failure = null;
        final List<ModLoaderAdapter> reversed = new ArrayList<>(this.adapters);
        Collections.reverse(reversed);
        for (final ModLoaderAdapter adapter : reversed) {
            try {
                adapter.shutdown();
            } catch (Exception exception) {
                if (failure == null) {
                    failure = exception;
                } else {
                    failure.addSuppressed(exception);
                }
            }
        }
        this.initialized = false;
        if (failure != null) {
            throw failure;
        }
    }

    private void checkNotDiscovered() {
        if (this.discovered) {
            throw new IllegalStateException("模组加载器已被发现");
        }
    }

    public boolean isInitialized() {
        return this.initialized;
    }
}
