package com.crawler.util;

import com.crawler.entity.CrawlSource;
import com.crawler.entity.DeepCrawlConfig;
import com.crawler.entity.ExtractionRule;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * 多来源配置解析器
 * <p>
 * 从 config.properties 读取多来源爬取配置。
 */
public class MultiSourceConfig {

    private static final Properties props = new Properties();
    private static boolean loaded = false;

    /** 加载（或重新加载）配置文件 */
    public static void reload() {
        loaded = false;
        props.clear();
        load();
    }

    private static void load() {
        if (loaded) return;
        try (FileInputStream fis = new FileInputStream("config.properties")) {
            props.load(fis);
        } catch (IOException e) {
            // 配置文件不存在
        }
        loaded = true;
    }

    /** 获取所有已配置的来源名称 */
    public static List<String> getSourceNames() {
        load();
        List<String> names = new ArrayList<>();
        String sourcesStr = props.getProperty("crawler.sources");
        if (sourcesStr == null || sourcesStr.trim().isEmpty()) return names;

        for (String name : sourcesStr.split(",")) {
            String trimmed = name.trim();
            if (!trimmed.isEmpty()) names.add(trimmed);
        }
        return names;
    }

    /** 按名称加载单个数据源 */
    public static CrawlSource loadSource(String name) {
        load();
        String prefix = "crawler.source." + name + ".";
        String url = props.getProperty(prefix + "url");
        if (url == null || url.trim().isEmpty()) return null;

        CrawlSource src = new CrawlSource();
        src.setName(name);
        src.setUrl(url.trim());
        src.setSelector(getProp(prefix + "selector", "ul li a"));
        src.setOutputPath(getProp(prefix + "outputPath", name + "_output"));
        src.setOutputFormat(getProp(prefix + "outputFormat", "txt"));
        src.setPages(getIntProp(prefix + "pages", 1));
        src.setInterval(getIntProp(prefix + "interval", 2000));
        src.setTitleMinLength(getIntProp(prefix + "titleMinLength", 2));
        src.setRules(loadRules(prefix));
        src.setDeepCrawlConfig(loadDeepConfig(prefix));
        return src;
    }

    /** 加载所有已配置的来源 */
    public static List<CrawlSource> loadAllSources() {
        List<CrawlSource> sources = new ArrayList<>();
        for (String name : getSourceNames()) {
            CrawlSource src = loadSource(name);
            if (src != null) {
                sources.add(src);
            } else {
                System.out.println("[WARN] 来源 '" + name + "' 缺少 url，已跳过");
            }
        }
        return sources;
    }

    // ==================== 提取规则解析 ====================

    private static List<ExtractionRule> loadRules(String sourcePrefix) {
        int count = getIntProp(sourcePrefix + "rules.count", 0);
        if (count <= 0) return null;

        List<ExtractionRule> rules = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            String rp = sourcePrefix + "rules." + i + ".";
            String fieldName = props.getProperty(rp + "field");
            String selector = props.getProperty(rp + "selector");
            if (fieldName == null || selector == null) continue;

            ExtractionRule rule = new ExtractionRule();
            rule.setFieldName(fieldName.trim());
            rule.setCssSelector(selector.trim());
            rule.setAttribute(getProp(rp + "attribute", "text"));
            rule.setRequired("true".equalsIgnoreCase(getProp(rp + "required", "false")));
            rules.add(rule);
        }
        return rules.isEmpty() ? null : rules;
    }

    // ==================== 深层爬取配置解析 ====================

    private static DeepCrawlConfig loadDeepConfig(String sourcePrefix) {
        String dp = sourcePrefix + "deep.";
        if (!"true".equalsIgnoreCase(props.getProperty(dp + "enabled"))) return null;

        DeepCrawlConfig config = new DeepCrawlConfig();
        config.setEnabled(true);
        config.setContentSelector(props.getProperty(dp + "contentSelector"));
        config.setAuthorSelector(props.getProperty(dp + "authorSelector"));
        config.setDateSelector(props.getProperty(dp + "dateSelector"));
        config.setImageSelector(props.getProperty(dp + "imageSelector"));
        config.setMaxDetailPages(getIntProp(dp + "maxDetailPages", 50));
        config.setDetailInterval(getIntProp(dp + "detailInterval", 1000));
        return config;
    }

    // ==================== 辅助方法 ====================

    private static String getProp(String key, String defaultValue) {
        String val = props.getProperty(key);
        return (val != null && !val.trim().isEmpty()) ? val.trim() : defaultValue;
    }

    private static int getIntProp(String key, int defaultValue) {
        String val = props.getProperty(key);
        if (val != null) {
            try { return Integer.parseInt(val.trim()); } catch (NumberFormatException ignored) {}
        }
        return defaultValue;
    }
}
