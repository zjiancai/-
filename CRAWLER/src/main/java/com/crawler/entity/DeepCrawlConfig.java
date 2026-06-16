package com.crawler.entity;

/**
 * 深层爬取配置
 * <p>
 * 控制是否进入详情页、提取哪些字段、速率与数量限制。
 */
public class DeepCrawlConfig {

    /** 是否启用深层爬取 */
    private boolean enabled = false;

    /** 详情页正文 CSS 选择器，如 "div.article-body p" */
    private String contentSelector;

    /** 作者选择器（可选） */
    private String authorSelector;

    /** 发布日期选择器（可选） */
    private String dateSelector;

    /** 图片选择器（可选），取 src 属性 */
    private String imageSelector;

    /** 每来源最多爬取多少条详情页（防止链接爆炸） */
    private int maxDetailPages = 50;

    /** 详情页间请求间隔（毫秒） */
    private int detailInterval = 1000;

    public DeepCrawlConfig() {}

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public String getContentSelector() { return contentSelector; }
    public void setContentSelector(String contentSelector) { this.contentSelector = contentSelector; }

    public String getAuthorSelector() { return authorSelector; }
    public void setAuthorSelector(String authorSelector) { this.authorSelector = authorSelector; }

    public String getDateSelector() { return dateSelector; }
    public void setDateSelector(String dateSelector) { this.dateSelector = dateSelector; }

    public String getImageSelector() { return imageSelector; }
    public void setImageSelector(String imageSelector) { this.imageSelector = imageSelector; }

    public int getMaxDetailPages() { return maxDetailPages; }
    public void setMaxDetailPages(int maxDetailPages) { this.maxDetailPages = maxDetailPages; }

    public int getDetailInterval() { return detailInterval; }
    public void setDetailInterval(int detailInterval) { this.detailInterval = detailInterval; }
}
