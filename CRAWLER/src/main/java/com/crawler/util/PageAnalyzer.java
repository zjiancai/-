package com.crawler.util;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.*;

/**
 * 页面结构分析器
 * <p>
 * 自动扫描页面中所有有效链接，按 CSS 选择器路径分组，
 * 给出最可能的内容列表选择器建议。
 */
public class PageAnalyzer {

    /** 分析结果条目 */
    public static class SelectorSuggestion {
        public String selector;
        public int count;
        public List<String> samples;

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append(String.format("  %-45s → %d 条链接\n", selector, count));
            for (int i = 0; i < samples.size(); i++) {
                sb.append(String.format("      %d. %s\n", i + 1, samples.get(i)));
            }
            return sb.toString();
        }
    }

    /** 分析页面 HTML，返回按匹配数量降序的选择器建议列表 */
    public static List<SelectorSuggestion> analyze(String html) {
        Document doc = Jsoup.parse(html);
        Elements allLinks = doc.select("a[href]");
        Map<String, List<String>> selectorMap = new LinkedHashMap<>();

        for (Element a : allLinks) {
            String href = a.attr("href").trim();
            String text = a.text().trim();

            if (href.isEmpty() || text.isEmpty()) continue;
            if (href.startsWith("javascript:") || href.equals("#")) continue;
            if (text.length() < 2) continue;

            String selector = findListContainer(a);
            if (selector == null) continue;

            selectorMap.computeIfAbsent(selector, k -> new ArrayList<>()).add(text);
        }

        List<SelectorSuggestion> suggestions = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : selectorMap.entrySet()) {
            SelectorSuggestion s = new SelectorSuggestion();
            s.selector = entry.getKey() + " a";
            s.count = entry.getValue().size();
            Set<String> unique = new LinkedHashSet<>(entry.getValue());
            s.samples = new ArrayList<>();
            int i = 0;
            for (String t : unique) {
                if (i >= 5) break;
                s.samples.add(t.length() > 40 ? t.substring(0, 40) + "..." : t);
                i++;
            }
            suggestions.add(s);
        }

        suggestions.sort((a, b) -> Integer.compare(score(b), score(a)));
        return deduplicateSuggestions(suggestions);
    }

    /** 计算选择器推荐分数 */
    private static int score(SelectorSuggestion s) {
        int base = s.count * 10;
        String sel = s.selector.toLowerCase();

        // 导航关键词扣分
        String[] navWords = {"sub-item", "sub-link", "nav", "menu", "header", "footer",
                "sidebar", "breadcrumb", "pagination", "tab", "clearfix", "top-head", "search"};
        for (String w : navWords) {
            if (sel.contains(w)) return Math.max(s.count, 1);
        }

        // 内容关键词加分
        String[] contentWords = {"news", "article", "book", "post", "rank", "hot",
                "recommend", "card", "grid", "story", "type", "content", "main"};
        for (String w : contentWords) {
            if (sel.contains(w)) base += 50;
        }

        // 太通用的选择器大幅扣分
        if (sel.matches("^[a-z]+\\s+a$") || sel.matches("^[a-z]+\\s+[a-z]+\\s+a$")) {
            base /= 4;
        }
        return Math.max(base, 1);
    }

    private static String findListContainer(Element a) {
        List<String> path = new ArrayList<>();
        Element current = a.parent();

        while (current != null && !"body".equals(current.tagName()) && !"html".equals(current.tagName())) {
            String tag = current.tagName();
            String id = current.id();
            String cls = current.className().trim();

            if (id != null && !id.isEmpty()) {
                path.add(0, "#" + id + " > " + buildPathFrom(path, a));
                break;
            }

            if (isListContainer(current)) {
                String selector = buildContainerSelector(current);
                path.add(0, selector + " > " + buildPathFrom(path, a));
                break;
            }

            path.add(0, tag + (cls.isEmpty() ? "" : "." + cls.replaceAll("\\s+", ".")));
            current = current.parent();
        }

        if (path.isEmpty()) return null;

        String fullPath = path.get(0);
        int gtIndex = fullPath.indexOf(" > ");
        return gtIndex > 0 ? fullPath.substring(0, gtIndex) : fullPath;
    }

    private static String buildPathFrom(List<String> path, Element a) {
        if (path.isEmpty()) return "a";
        int start = Math.max(0, path.size() - 2);
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < path.size(); i++) {
            if (sb.length() > 0) sb.append(" > ");
            sb.append(path.get(i));
        }
        if (sb.length() > 0) sb.append(" > ");
        sb.append("a");
        return sb.toString();
    }

    private static boolean isListContainer(Element el) {
        String tag = el.tagName();
        if ("ul".equals(tag) || "ol".equals(tag)) return true;
        String cls = el.className().toLowerCase();
        String[] keywords = {"list", "news", "article", "item", "book", "card", "grid", "row"};
        for (String kw : keywords) {
            if (cls.contains(kw)) return true;
        }
        return false;
    }

    private static String buildContainerSelector(Element el) {
        String id = el.id();
        if (id != null && !id.isEmpty()) return "#" + id;
        String tag = el.tagName();
        String cls = el.className().trim();
        if (!cls.isEmpty()) return tag + "." + cls.split("\\s+")[0];
        return tag;
    }

    private static List<SelectorSuggestion> deduplicateSuggestions(List<SelectorSuggestion> list) {
        List<SelectorSuggestion> result = new ArrayList<>();
        for (SelectorSuggestion s : list) {
            boolean isDuplicate = false;
            for (SelectorSuggestion existing : result) {
                if (samplesOverlap(s, existing, 0.7)) {
                    isDuplicate = true;
                    break;
                }
            }
            if (!isDuplicate) result.add(s);
        }
        return result;
    }

    private static boolean samplesOverlap(SelectorSuggestion a, SelectorSuggestion b, double threshold) {
        Set<String> setA = new HashSet<>(a.samples);
        Set<String> setB = new HashSet<>(b.samples);
        if (setA.isEmpty() || setB.isEmpty()) return false;
        Set<String> intersection = new HashSet<>(setA);
        intersection.retainAll(setB);
        double ratio = (double) intersection.size() / Math.min(setA.size(), setB.size());
        return ratio >= threshold;
    }

    /** 分析页面并以易读格式输出 */
    public static String analyzeAndFormat(String html, String pageUrl) {
        List<SelectorSuggestion> suggestions = analyze(html);
        if (suggestions.isEmpty()) {
            return "未在页面中找到有效的链接列表。\n可能原因：页面内容由 JavaScript 动态加载，或链接数量过少。\n";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("\n========== 页面分析结果：").append(pageUrl).append(" ==========\n\n");
        sb.append("推荐 CSS 选择器（按内容相关性排列）：\n\n");

        int rank = 1, shown = 0;
        for (SelectorSuggestion s : suggestions) {
            if (shown >= 8) break;
            if (s.count < 3) continue;
            sb.append(rank).append(". ").append(s.toString());
            rank++;
            shown++;
        }

        sb.append("\n使用方法：\n");
        if (!suggestions.isEmpty() && suggestions.get(0).count >= 3) {
            SelectorSuggestion best = suggestions.get(0);
            sb.append("  java -jar crawler.jar --url ").append(pageUrl)
              .append(" --selector \"").append(best.selector).append("\"\n");
        }
        sb.append("\n或在 config.properties 中修改 selector= 的值。\n");
        sb.append("==========================================\n");
        return sb.toString();
    }
}
