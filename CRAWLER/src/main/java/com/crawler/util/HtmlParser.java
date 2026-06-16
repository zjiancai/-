package com.crawler.util;

import com.crawler.entity.Article;
import com.crawler.entity.ExtractionRule;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * HTML 解析器
 * <p>
 * 基于 Jsoup，支持传统模式与灵活规则模式。
 */
public class HtmlParser {

    // ==================== 传统接口 ====================

    /**
     * 解析 HTML，提取文章列表（传统 <a> 标签模式）
     */
    public static List<Article> parseArticle(String html, String cssSelector, int titleMinLength) {
        return parseArticle(html, cssSelector, titleMinLength, null);
    }

    public static List<Article> parseArticle(String html, String cssSelector, int titleMinLength, String baseUrl) {
        List<ExtractionRule> rules = new ArrayList<>();
        rules.add(new ExtractionRule("title", "", "text", true));
        rules.add(new ExtractionRule("url", "", "href", true));
        return parseElementsWithRow(html, cssSelector, rules, titleMinLength, baseUrl);
    }

    // ==================== 灵活规则提取 ====================

    public static List<Article> parseElements(String html, List<ExtractionRule> rules, int titleMinLength) {
        return parseElements(html, rules, titleMinLength, null);
    }

    public static List<Article> parseElements(String html, List<ExtractionRule> rules, int titleMinLength, String baseUrl) {
        String rowSelector = rules.isEmpty() ? "a" : rules.get(0).getCssSelector();
        return parseElementsWithRow(html, rowSelector, rules, titleMinLength, baseUrl);
    }

    /**
     * 通用提取：明确指定行选择器和字段规则
     *
     * @param html           原始 HTML
     * @param rowSelector    行容器 CSS 选择器
     * @param rules          提取规则列表
     * @param titleMinLength 标题最小长度
     * @param baseUrl        页面 URL（用于解析相对路径）
     */
    public static List<Article> parseElementsWithRow(String html, String rowSelector,
                                                      List<ExtractionRule> rules,
                                                      int titleMinLength, String baseUrl) {
        List<Article> articleList = new ArrayList<>();
        if (rules == null || rules.isEmpty()) return articleList;

        Document doc = baseUrl != null && !baseUrl.isEmpty()
                ? Jsoup.parse(html, baseUrl)
                : Jsoup.parse(html);

        Elements rows = doc.select(rowSelector);

        for (Element row : rows) {
            Article art = new Article();
            boolean skip = false;

            for (ExtractionRule rule : rules) {
                String value = extractField(row, rule);
                if (rule.isRequired() && (value == null || value.isEmpty())) {
                    skip = true;
                    break;
                }
                setArticleField(art, rule.getFieldName(), value);
            }
            if (skip) continue;

            String url = art.getUrl();
            String title = art.getTitle();
            if (url != null && !isValidUrl(url)) continue;
            if (title != null && title.length() <= titleMinLength) continue;

            if (art.getSummary() == null && title != null) {
                art.setSummary(title.length() > 50 ? title.substring(0, 50) + "..." : title);
            }

            articleList.add(art);
        }

        return deduplicateByUrl(articleList);
    }

    // ==================== 单字段提取 ====================

    public static String extractField(Element container, ExtractionRule rule) {
        String childSelector = rule.getCssSelector();
        String attr = rule.getAttribute();

        Element target;
        if (childSelector == null || childSelector.isEmpty()) {
            target = container;
        } else {
            target = container.selectFirst(childSelector);
        }
        if (target == null) return null;

        switch (attr) {
            case "text":
                String text = target.text().trim();
                return text.isEmpty() ? null : text;
            case "href":
                String absUrl = target.absUrl("href");
                return absUrl.isEmpty() ? null : absUrl;
            case "src":
                String absSrc = target.absUrl("src");
                return absSrc.isEmpty() ? null : absSrc;
            default:
                String val = target.attr(attr).trim();
                return val.isEmpty() ? null : val;
        }
    }

    // ==================== 详情页正文提取 ====================

    /**
     * 从详情页 HTML 中提取正文文本
     */
    public static String extractText(String html, String contentSelector) {
        return extractText(html, contentSelector, null);
    }

    public static String extractText(String html, String contentSelector, String baseUrl) {
        if (contentSelector == null || contentSelector.isEmpty()) return null;
        Document doc = baseUrl != null && !baseUrl.isEmpty()
                ? Jsoup.parse(html, baseUrl)
                : Jsoup.parse(html);
        Elements elements = doc.select(contentSelector);
        if (elements.isEmpty()) return null;

        StringBuilder sb = new StringBuilder();
        for (Element el : elements) {
            String text = el.text().trim();
            if (!text.isEmpty()) {
                if (sb.length() > 0) sb.append("\n");
                sb.append(text);
            }
        }
        return sb.length() > 0 ? sb.toString() : null;
    }

    // ==================== 内部辅助 ====================

    private static void setArticleField(Article art, String fieldName, String value) {
        if (fieldName == null || value == null) return;
        switch (fieldName) {
            case "title":       art.setTitle(value);       break;
            case "url":         art.setUrl(value);         break;
            case "summary":     art.setSummary(value);     break;
            case "content":     art.setContent(value);     break;
            case "author":      art.setAuthor(value);      break;
            case "publishDate": art.setPublishDate(value); break;
            case "imageUrl":    art.setImageUrl(value);    break;
            case "source":      art.setSource(value);      break;
        }
    }

    private static boolean isValidUrl(String url) {
        return url != null && (url.startsWith("http://") || url.startsWith("https://"));
    }

    private static List<Article> deduplicateByUrl(List<Article> list) {
        List<Article> distinct = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Article a : list) {
            String url = a.getUrl();
            if (url != null && seen.add(url)) {
                distinct.add(a);
            }
        }
        return distinct;
    }
}
