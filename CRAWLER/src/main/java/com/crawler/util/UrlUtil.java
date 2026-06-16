package com.crawler.util;

import java.net.URL;

/**
 * URL 工具类
 */
public class UrlUtil {

    /**
     * 从 URL 中提取域名（如 https://www.gdei.edu.cn/xxx → gdei.edu.cn）
     */
    public static String extractDomain(String url) {
        if (url == null || url.isEmpty()) return "unknown";
        try {
            URL u = new URL(url);
            String host = u.getHost();
            if (host.startsWith("www.")) host = host.substring(4);
            return host;
        } catch (Exception e) {
            // 降级：手动截取
            String s = url.replace("https://", "").replace("http://", "");
            int slash = s.indexOf('/');
            if (slash > 0) s = s.substring(0, slash);
            if (s.startsWith("www.")) s = s.substring(4);
            return s.isEmpty() ? "unknown" : s;
        }
    }
}
