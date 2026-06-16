package com.crawler;

import com.crawler.entity.Article;
import com.crawler.entity.CrawlSource;
import com.crawler.entity.DeepCrawlConfig;
import com.crawler.storage.FileStorage;
import com.crawler.util.ConfigUtil;
import com.crawler.util.CrawlEngine;
import com.crawler.util.HttpCrawler;
import com.crawler.util.MultiSourceConfig;
import com.crawler.util.PageAnalyzer;
import com.crawler.util.UrlUtil;

import java.io.File;
import java.util.List;
import java.util.Set;

/**
 * 爬虫主入口
 * <p>
 * 支持 CLI 命令行模式和 GUI 图形界面模式。
 * <p>
 * CLI 模式示例：<br>
 *   java -jar crawler.jar --gui<br>
 *   java -jar crawler.jar --url https://xxx.com/ --output json<br>
 *   java -jar crawler.jar --source sports<br>
 *   java -jar crawler.jar --analyze --url https://xxx.com/<br>
 *   java -jar crawler.jar --help
 */
public class CrawlerMain {

    public static void main(String[] args) {

        // 0. 特殊模式（GUI / 帮助 / 列表 / 分析）
        for (String arg : args) {
            if (arg.equals("--gui")) {
                com.crawler.gui.CrawlerGUI.main(new String[0]);
                return;
            }
            if (arg.equals("--help") || arg.equals("-h")) {
                printHelp();
                return;
            }
            if (arg.equals("--list-sources")) {
                listSources();
                return;
            }
            if (arg.equals("--analyze")) {
                analyzePage(args);
                return;
            }
        }

        // 1. 检查是否指定了数据源
        String sourceName = getArg(args, "--source");
        if (sourceName != null) {
            runSourceMode(sourceName);
            return;
        }

        // 2. 传统单源模式
        runLegacyMode(args);
    }

    // ==================== 多来源模式 ====================
    private static void runSourceMode(String name) {
        CrawlSource src = MultiSourceConfig.loadSource(name);
        if (src == null) {
            System.out.println("错误：未找到数据源 '" + name + "'");
            System.out.println("可用数据源：");
            listSources();
            return;
        }

        System.out.println("========== 数据源：" + src.getName() + " ==========");
        System.out.println("目标网址：" + src.getUrl());
        System.out.println("输出路径：" + src.getOutputPath());
        if (src.getDeepCrawlConfig() != null && src.getDeepCrawlConfig().isEnabled()) {
            System.out.println("深层爬取：已启用");
        }
        System.out.println("==============================\n");

        Set<Article> results = CrawlEngine.crawlSource(src, () -> false, System.out::print);

        if (results.isEmpty()) {
            System.out.println("\n未抓取到任何数据");
        } else {
            System.out.println("\n共抓取 " + results.size() + " 条数据");
            previewResults(results);
            FileStorage.save(results, src.getOutputPath(), src.getOutputFormat());
        }
        System.out.println("\n爬虫运行结束");
    }

    // ==================== 传统单源模式 ====================
    private static void runLegacyMode(String[] args) {
        String url = getArg(args, "--url");
        String pagesStr = getArg(args, "--pages");
        String output = getArg(args, "--output");
        String selector = getArg(args, "--selector");
        String outputPath = getArg(args, "--outputPath");
        boolean deep = hasArg(args, "--deep");

        if (url == null) url = ConfigUtil.get("url", "https://www.gdei.edu.cn/");
        if (output == null) output = ConfigUtil.get("output", "txt");
        if (selector == null) selector = ConfigUtil.get("selector", "ul li a");
        if (outputPath == null) {
            String domain = UrlUtil.extractDomain(url);
            outputPath = "output" + File.separator + domain + File.separator + domain;
        }

        int pages = 1;
        if (pagesStr != null) {
            try { pages = Integer.parseInt(pagesStr); } catch (NumberFormatException e) {
                System.out.println("页数参数无效，使用默认值 1");
            }
        }

        int titleMinLength = ConfigUtil.getInt("titleMinLength", 2);
        int interval = ConfigUtil.getInt("interval", 2000);

        System.out.println("========== 爬虫配置 ==========");
        System.out.println("目标网址：" + url);
        System.out.println("爬取页数：" + pages);
        System.out.println("CSS选择器：" + selector);
        System.out.println("输出格式：" + output);
        System.out.println("输出路径：" + outputPath);
        if (deep) System.out.println("深层爬取：已启用");
        System.out.println("==============================\n");

        Set<Article> allArticles = CrawlEngine.crawlListing(url, pages, selector, titleMinLength, interval);

        if (deep && !allArticles.isEmpty()) {
            DeepCrawlConfig deepConfig = buildDeepConfigFromCli(args);
            System.out.println("\n--- 开始深层爬取（最多 " + deepConfig.getMaxDetailPages() + " 条）---");
            deepCrawlLegacy(new java.util.ArrayList<>(allArticles), deepConfig);
        }

        if (allArticles.isEmpty()) {
            System.out.println("\n未抓取到任何数据");
            System.out.println("提示：可使用 --analyze 分析页面，自动推荐 CSS 选择器：");
            System.out.println("      java -jar crawler.jar --analyze --url " + url);
        } else {
            System.out.println("\n共抓取 " + allArticles.size() + " 条数据");
            previewResults(allArticles);
            FileStorage.save(allArticles, outputPath, output);
        }
        System.out.println("\n爬虫运行结束");
    }

    private static void deepCrawlLegacy(List<Article> articles, DeepCrawlConfig config) {
        int count = 0;
        for (Article art : articles) {
            if (count >= config.getMaxDetailPages()) {
                System.out.println("已达到最大详情页数限制（" + config.getMaxDetailPages() + "）");
                break;
            }
            String detailUrl = art.getUrl();
            if (detailUrl == null || detailUrl.isEmpty()) continue;

            System.out.println("  [" + (count + 1) + "/" + Math.min(articles.size(), config.getMaxDetailPages())
                    + "] " + art.getTitle());

            com.crawler.util.AntiCrawlUtil.randomSleep(
                    config.getDetailInterval(), config.getDetailInterval() + 2000);

            String detailHtml = com.crawler.util.HttpCrawler.getHtml(detailUrl);
            if (detailHtml == null || detailHtml.isEmpty()) {
                System.out.println("    -> 详情页获取失败");
                count++;
                continue;
            }

            String content = com.crawler.util.HtmlParser.extractText(detailHtml, config.getContentSelector(), detailUrl);
            if (content != null) {
                art.setContent(content);
                System.out.println("    -> 正文 " + content.length() + " 字符");
            }
            if (config.getAuthorSelector() != null && !config.getAuthorSelector().isEmpty()) {
                String author = com.crawler.util.HtmlParser.extractText(detailHtml, config.getAuthorSelector(), detailUrl);
                if (author != null) art.setAuthor(author);
            }
            if (config.getDateSelector() != null && !config.getDateSelector().isEmpty()) {
                String date = com.crawler.util.HtmlParser.extractText(detailHtml, config.getDateSelector(), detailUrl);
                if (date != null) art.setPublishDate(date);
            }
            if (config.getImageSelector() != null && !config.getImageSelector().isEmpty()) {
                String img = com.crawler.util.HtmlParser.extractText(detailHtml, config.getImageSelector(), detailUrl);
                if (img != null) art.setImageUrl(img);
            }
            count++;
        }
    }

    private static DeepCrawlConfig buildDeepConfigFromCli(String[] args) {
        String contentSel = getArg(args, "--deep-content");
        if (contentSel == null) contentSel = "div.article-content p";

        DeepCrawlConfig config = new DeepCrawlConfig();
        config.setEnabled(true);
        config.setContentSelector(contentSel);
        config.setAuthorSelector(getArg(args, "--deep-author"));
        config.setDateSelector(getArg(args, "--deep-date"));
        config.setImageSelector(getArg(args, "--deep-image"));
        config.setMaxDetailPages(parseIntArg(args, "--max-detail", 50));
        config.setDetailInterval(parseIntArg(args, "--detail-interval", 1000));
        return config;
    }

    // ==================== 页面分析 ====================
    private static void analyzePage(String[] args) {
        String url = getArg(args, "--url");
        if (url == null) url = ConfigUtil.get("url", "https://www.gdei.edu.cn/");

        System.out.println("正在分析页面：" + url + "\n");

        String html = HttpCrawler.getHtml(url);
        if (html == null || html.isEmpty()) {
            System.out.println("页面获取失败！请检查网址是否正确、网络是否连通。");
            return;
        }
        System.out.println(PageAnalyzer.analyzeAndFormat(html, url));
    }

    // ==================== 辅助方法 ====================
    private static void previewResults(Set<Article> articles) {
        int count = 0;
        for (Article a : articles) {
            if (count >= 5) {
                System.out.println("... 以及其他 " + (articles.size() - 5) + " 条");
                break;
            }
            System.out.print("  [" + a.getTitle() + "] -> " + a.getUrl());
            if (a.getSource() != null) System.out.print(" (" + a.getSource() + ")");
            System.out.println();
            count++;
        }
    }

    private static void listSources() {
        List<String> names = MultiSourceConfig.getSourceNames();
        if (names.isEmpty()) {
            System.out.println("未配置多数据源。请在 config.properties 中设置 crawler.sources。");
            System.out.println("当前使用传统单源模式（url=" + ConfigUtil.get("url", "") + "）");
            return;
        }
        System.out.println("已配置的数据源：");
        System.out.println("------------------");
        for (String name : names) {
            CrawlSource src = MultiSourceConfig.loadSource(name);
            if (src != null) {
                System.out.printf("  %-15s -> %s", name, src.getUrl());
                if (src.getDeepCrawlConfig() != null && src.getDeepCrawlConfig().isEnabled()) {
                    System.out.print(" [深层]");
                }
                System.out.println();
            }
        }
    }

    private static String getArg(String[] args, String key) {
        for (int i = 0; i < args.length - 1; i++) {
            if (args[i].equals(key)) return args[i + 1];
        }
        return null;
    }

    private static boolean hasArg(String[] args, String key) {
        for (String arg : args) {
            if (arg.equals(key)) return true;
        }
        return false;
    }

    private static int parseIntArg(String[] args, String key, int defaultValue) {
        String val = getArg(args, key);
        if (val != null) {
            try { return Integer.parseInt(val); } catch (NumberFormatException ignored) {}
        }
        return defaultValue;
    }

    private static void printHelp() {
        System.out.println("========== Java 爬虫工具 v2.0 ==========");
        System.out.println();
        System.out.println("用法：java -jar crawler.jar [选项]");
        System.out.println();
        System.out.println("选项：");
        System.out.println("  --gui                 启动图形界面");
        System.out.println("  --url <网址>           目标网址（用 {page} 作页码占位符）");
        System.out.println("  --pages <数量>         爬取页数（默认1）");
        System.out.println("  --output <格式>        输出格式：txt / csv / json（默认txt）");
        System.out.println("  --selector <选择器>    CSS选择器（默认 ul li a）");
        System.out.println("  --outputPath <路径>    输出文件路径（默认自动按域名生成）");
        System.out.println("  --source <名称>        运行指定数据源（多来源模式）");
        System.out.println("  --list-sources         列出所有已配置的数据源");
        System.out.println("  --deep                 启用深层爬取（进入详情页抓正文）");
        System.out.println("  --deep-content <sel>   正文CSS选择器（配合 --deep）");
        System.out.println("  --deep-author  <sel>   作者CSS选择器（配合 --deep）");
        System.out.println("  --deep-date    <sel>   日期CSS选择器（配合 --deep）");
        System.out.println("  --deep-image   <sel>   图片CSS选择器（配合 --deep）");
        System.out.println("  --max-detail   <N>     最大详情页数（配合 --deep，默认50）");
        System.out.println("  --detail-interval <ms> 详情页请求间隔（配合 --deep，默认1000）");
        System.out.println("  --analyze              分析页面结构，推荐 CSS 选择器");
        System.out.println("  --help, -h             显示帮助信息");
        System.out.println();
        System.out.println("示例：");
        System.out.println("  java -jar crawler.jar --gui");
        System.out.println("  java -jar crawler.jar --url https://www.gdei.edu.cn/ --output json");
        System.out.println("  java -jar crawler.jar --source sports");
        System.out.println("  java -jar crawler.jar --analyze --url https://www.gdei.edu.cn/");
        System.out.println("  java -jar crawler.jar --url https://xxx.com/ --deep --deep-content div.article-body");
        System.out.println();
        System.out.println("如不传参数，程序将读取 config.properties 配置文件运行。");
        System.out.println("==========================================");
    }
}
