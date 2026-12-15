package com.zeeyeh.aurelion.hybrid.loader;

/**
 * 模组加载器适配接口
 * @author Qinloren
 * @date 2026/12/15 15:54
 */
public interface ModLoaderAdapter {

    /**
     * 获取加载器类型
     * @return 模组加载器类型
     */
    ModLoader loader();

    /**
     * 发现并解析模组
     */
    void discover() throws Exception;

    /**
     * 准备模组运行环境
     */
    void prepare() throws Exception;

    /**
     * 初始化模组
     */
    void initialize() throws Exception;

    /**
     * 关闭加载器
     */
    void shutdown() throws Exception;
}
