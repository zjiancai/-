package com.crawler.util;

import com.crawler.entity.Article;
import com.crawler.entity.CrawlSource;
import com.crawler.entity.DeepCrawlConfig;
import com.crawler.entity.ExtractionRule;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * 爬取编排器
 * <p>
 * 协调列表页抓取、可选深层抓取、去重、频率控制。
 * 通过 cancelCheck 和 logger 解耦 CLI / GUI 环境。
 */
public class CrawlEngine {

    // ==================== 简单爬取（传统模式） ====================

    /** 传统简单爬取（无取消、无日志回调） */
    public static Set<Article> crawlListing(String url, int pages, String selector,
                                            int titleMinLength, int interval) {
        return crawlListing(url, pages, selector, titleMinLength, interval,
                () -> false, msg -> {}, p -> {});
    }

    /** 传统简单爬取（带取消和日志回调） */
    public static Set<Article> crawlListing(String url, int pages, String selector,
                                            int titleMinLength, int interval,
                                            Callable<Boolean> cancelCheck,
                                            Consumer<String> logger) {
        return crawlListing(url, pages, selector, titleMinLength, interval,
                cancelCheck, logger, p -> {});
    }

    /** 传统简单爬取（带取消、日志、进度回调） */
    public static Set<Article> crawlListing(String url, int pages, String selector,
                                            int titleMinLength, int interval,
                                            Callable<Boolean> cancelCheck,
                                            Consumer<String> logger,
                                            Consumer<Integer> progressCallback) {
        List<ExtractionRule> rules = new ArrayList<>();
        rules.add(new ExtractionRule("title", "", "text", true));
        rules.add(new ExtractionRule("url", "", "href", true));
        return crawlWithRules(url, pages, selector, rules, titleMinLength, interval,
                cancelCheck, logger, progressCallback);
    }

    // ==================== 灵活规则爬取 ====================

    /** 使用灵活规则爬取 */
    public static Set<Article> crawlWithRules(String url, int pages,
                                              String rowSelector,
                                              List<ExtractionRule> rules,
                                              int titleMinLength, int interval,
                                              Callable<Boolean> cancelCheck,
                                              Consumer<String> logger) {
        return crawlWithRules(url, pages, rowSelector, rules, titleMinLength, interval,
                cancelCheck, logger, p -> {});
    }

    /** 使用灵活规则爬取（带进度回调） */
    public static Set<Article> crawlWithRules(String url, int pages,
                                              String rowSelector,
                                              List<ExtractionRule> rules,
                                              int titleMinLength, int interval,
                                              Callable<Boolean> cancelCheck,
                                              Consumer<String> logger,
                                              Consumer<Integer> progressCallback) {
        Set<Article> allArticles = new LinkedHashSet<>();
        List<String> urlList = buildUrlList(url, pages);

        for (int i = 0; i < urlList.size(); i++) {
            String pageUrl = urlList.get(i);

            try {
                if (cancelCheck.call()) {
                    logger.accept("\n爬取已取消。\n");
                    return allArticles;
                }
            } catch (Exception e) {
                return allArticles;
            }

            logger.accept("正在抓取：" + pageUrl + "\n");

            AntiCrawlUtil.randomSleep(interval, interval + 2000);

            String html = HttpCrawler.getHtml(pageUrl);
            if (html == null || html.isEmpty()) {
                logger.accept("  -> 页面获取失败，跳过\n");
                progressCallback.accept((i + 1) * 100 / urlList.size());
                continue;
            }

            List<Article> list = HtmlParser.parseElementsWithRow(html, rowSelector, rules, titleMinLength, pageUrl);
            logger.accept("  -> 解析到 " + list.size() + " 条数据\n");

            allArticles.addAll(list);
            progressCallback.accept((i + 1) * 100 / urlList.size());
        }
        return allArticles;
    }

    // ==================== 完整爬取（含深层抓取） ====================

    /** 按数据源完整爬取 */
    public static Set<Article> crawlSource(CrawlSource source,
                                           Callable<Boolean> cancelCheck,
                                           Consumer<String> logger) {
        return crawlSource(source, cancelCheck, logger, p -> {});
    }

    /** 按数据源完整爬取（带进度回调 0–100） */
    public static Set<Article> crawlSource(CrawlSource source,
                                           Callable<Boolean> cancelCheck,
                                           Consumer<String> logger,
                                           Consumer<Integer> progressCallback) {
        String srcName = source.getName();
        logger.accept("========== 数据源：" + srcName + " ==========\n");

        // 确定规则
        String rowSelector = source.getSelector();
        List<ExtractionRule> rules = source.getRules();
        if (rules == null || rules.isEmpty()) {
            rules = new ArrayList<>();
            rules.add(new ExtractionRule("title", "", "text", true));
            rules.add(new ExtractionRule("url", "", "href", true));
        }

        // 判断是否有深层爬取（列表阶段占 40%，深层阶段占 60%）
        DeepCrawlConfig deep = source.getDeepCrawlConfig();
        boolean hasDeep = deep != null && deep.isEnabled();
        int listWeight = hasDeep ? 40 : 100;

        // Step 1: 列表页爬取
        Set<Article> articles = crawlWithRules(
                source.getUrl(), source.getPages(), rowSelector, rules,
                source.getTitleMinLength(), source.getInterval(),
                cancelCheck, logger,
                progress -> progressCallback.accept(progress * listWeight / 100));

        if (articles.isEmpty()) {
            logger.accept("列表页未解析到数据。\n");
            progressCallback.accept(100);
            return articles;
        }

        logger.accept("列表页共获取 " + articles.size() + " 条记录\n");
        progressCallback.accept(listWeight);

        // 标记来源
        for (Article a : articles) {
            a.setSource(srcName);
        }

        // Step 2: 深层爬取
        if (hasDeep) {
            logger.accept("\n--- 开始深层爬取（最多 " + deep.getMaxDetailPages() + " 条）---\n");
            int total = Math.min(articles.size(), deep.getMaxDetailPages());
            deepCrawlArticles(articles, deep, cancelCheck, logger,
                    progress -> {
                        int pct = listWeight + (progress * (100 - listWeight) / 100);
                        progressCallback.accept(Math.min(pct, 99));
                    });
        }

        progressCallback.accept(100);
        logger.accept("========== 数据源 " + srcName + " 完成，共 " + articles.size() + " 条 ==========\n\n");
        return articles;
    }

    // ==================== 深层爬取核心逻辑 ====================

    private static void deepCrawlArticles(Set<Article> articles, DeepCrawlConfig config,
                                          Callable<Boolean> cancelCheck,
                                          Consumer<String> logger) {
        deepCrawlArticles(articles, config, cancelCheck, logger, p -> {});
    }

    private static void deepCrawlArticles(Set<Article> articles, DeepCrawlConfig config,
                                          Callable<Boolean> cancelCheck,
                                          Consumer<String> logger,
                                          Consumer<Integer> progressCallback) {
        int count = 0;
        int total = Math.min(articles.size(), config.getMaxDetailPages());

        for (Article art : articles) {
            if (count >= config.getMaxDetailPages()) {
                logger.accept("已达到最大详情页数限制（" + config.getMaxDetailPages() + "）。\n");
                break;
            }

            try {
                if (cancelCheck.call()) {
                    logger.accept("爬取已取消。\n");
                    return;
                }
            } catch (Exception e) {
                return;
            }

            String detailUrl = art.getUrl();
            if (detailUrl == null || detailUrl.isEmpty()) {
                count++;
                progressCallback.accept(count * 100 / total);
                continue;
            }

            logger.accept("  [" + (count + 1) + "/" + total + "] " + art.getTitle() + "\n");

            AntiCrawlUtil.randomSleep(config.getDetailInterval(), config.getDetailInterval() + 2000);

            String detailHtml = HttpCrawler.getHtml(detailUrl);
            if (detailHtml == null || detailHtml.isEmpty()) {
                logger.accept("    -> 详情页获取失败\n");
                count++;
                progressCallback.accept(count * 100 / total);
                continue;
            }

            // 提取正文
            String content = HtmlParser.extractText(detailHtml, config.getContentSelector(), detailUrl);
            if (content != null) {
                art.setContent(content);
                logger.accept("    -> 正文 " + content.length() + " 字符\n");
            }

            // 可选字段
            if (config.getAuthorSelector() != null && !config.getAuthorSelector().isEmpty()) {
                String author = HtmlParser.extractText(detailHtml, config.getAuthorSelector(), detailUrl);
                if (author != null) art.setAuthor(author);
            }
            if (config.getDateSelector() != null && !config.getDateSelector().isEmpty()) {
                String date = HtmlParser.extractText(detailHtml, config.getDateSelector(), detailUrl);
                if (date != null) art.setPublishDate(date);
            }
            if (config.getImageSelector() != null && !config.getImageSelector().isEmpty()) {
                String img = HtmlParser.extractText(detailHtml, config.getImageSelector(), detailUrl);
                if (img != null) art.setImageUrl(img);
            }

            count++;
            progressCallback.accept(count * 100 / total);
        }
    }

    // ==================== 工具方法 ====================

    static List<String> buildUrlList(String url, int pages) {
        List<String> list = new ArrayList<>();
        if (pages <= 1) {
            list.add(url);
        } else {
            for (int i = 1; i <= pages; i++) {
                list.add(url.replace("{page}", String.valueOf(i)));
            }
        }
        return list;
    }
}
