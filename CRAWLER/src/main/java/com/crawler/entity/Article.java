package com.crawler.entity;

/**
 * 文章实体
 */
public class Article {
    private String title;
    private String url;
    private String summary;
    private String content;       // 文章正文（深层爬取）
    private String author;        // 作者
    private String publishDate;   // 发布日期
    private String imageUrl;      // 图片链接
    private String source;        // 来源名称（多来源模式）

    public Article() {}

    public Article(String title, String url, String summary) {
        this.title = title;
        this.url = url;
        this.summary = summary;
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }

    public String getPublishDate() { return publishDate; }
    public void setPublishDate(String publishDate) { this.publishDate = publishDate; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    @Override
    public String toString() {
        return "Article{" +
                "title='" + title + '\'' +
                ", url='" + url + '\'' +
                ", source='" + source + '\'' +
                '}';
    }
}
