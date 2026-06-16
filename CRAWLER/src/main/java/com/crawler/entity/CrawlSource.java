package com.crawler.entity;

import java.util.List;

/**
 * 单个数据源定义
 * <p>
 * 包含列表页 URL、提取规则、输出配置，以及可选的深层爬取配置。
 */
public class CrawlSource {

    /** 来源名称（用于输出文件名和日志标识） */
    private String name;

    /** 列表页 URL，支持 {page} 分页占位符 */
    private String url;

    /** 输出文件路径（不含后缀） */
    private String outputPath;

    /** 输出格式：txt / csv / json */
    private String outputFormat = "txt";

    /** 列表页 CSS 选择器 */
    private String selector;

    /** 爬取页数 */
    private int pages = 1;

    /** 请求间隔（毫秒） */
    private int interval = 2000;

    /** 标题最小长度 */
    private int titleMinLength = 2;

    /** 灵活提取规则列表（null / 空列表 = 传统 <a> 标签模式） */
    private List<ExtractionRule> rules;

    /** 深层爬取配置（null = 不深层爬取） */
    private DeepCrawlConfig deepCrawlConfig;

    public CrawlSource() {}

    // ==================== Getters & Setters ====================

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public String getOutputPath() { return outputPath; }
    public void setOutputPath(String outputPath) { this.outputPath = outputPath; }

    public String getOutputFormat() { return outputFormat; }
    public void setOutputFormat(String outputFormat) { this.outputFormat = outputFormat; }

    public String getSelector() { return selector; }
    public void setSelector(String selector) { this.selector = selector; }

    public int getPages() { return pages; }
    public void setPages(int pages) { this.pages = pages; }

    public int getInterval() { return interval; }
    public void setInterval(int interval) { this.interval = interval; }

    public int getTitleMinLength() { return titleMinLength; }
    public void setTitleMinLength(int titleMinLength) { this.titleMinLength = titleMinLength; }

    public List<ExtractionRule> getRules() { return rules; }
    public void setRules(List<ExtractionRule> rules) { this.rules = rules; }

    public DeepCrawlConfig getDeepCrawlConfig() { return deepCrawlConfig; }
    public void setDeepCrawlConfig(DeepCrawlConfig deepCrawlConfig) { this.deepCrawlConfig = deepCrawlConfig; }
}
