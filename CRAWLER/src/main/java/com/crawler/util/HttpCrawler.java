package com.crawler.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * HTTP 网络爬取器
 * <p>
 * 使用 Java 原生 HttpURLConnection，配合反爬策略抓取网页。
 */
public class HttpCrawler {

    /**
     * 抓取指定 URL 的网页 HTML 内容
     *
     * @param url 目标网址
     * @return 网页 HTML 字符串，失败返回 null
     */
    public static String getHtml(String url) {
        HttpURLConnection connection = null;
        BufferedReader reader = null;
        StringBuilder html = new StringBuilder();

        try {
            URL targetUrl = new URL(url);
            connection = (HttpURLConnection) targetUrl.openConnection();

            // ========== 伪装请求头，模拟浏览器访问 ==========
            connection.setRequestMethod("GET");
            connection.setDoInput(true);
            connection.setRequestProperty("User-Agent", AntiCrawlUtil.getRandomUserAgent());
            connection.setRequestProperty("Referer", "https://www.baidu.com");
            connection.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9");
            connection.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");

            // 设置超时（防止卡死）
            int timeout = ConfigUtil.getInt("timeout", 5000);
            connection.setConnectTimeout(timeout);
            connection.setReadTimeout(timeout + 3000);

            // 检查响应码
            int responseCode = connection.getResponseCode();
            if (responseCode == 301 || responseCode == 302) {
                String location = connection.getHeaderField("Location");
                if (location != null && !location.isEmpty()) {
                    return getHtml(location); // 跟随重定向
                }
            }
            if (responseCode != 200) {
                System.out.println("请求失败，响应码：" + responseCode);
                return null;
            }

            // 读取网页内容
            reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                html.append(line).append("\n");
            }

        } catch (Exception e) {
            System.err.println("抓取异常：" + e.getMessage());
        } finally {
            try {
                if (reader != null) reader.close();
                if (connection != null) connection.disconnect();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        return html.toString();
    }
}
