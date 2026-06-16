package com.crawler.util;

import java.util.Random;

/**
 * 反反爬虫工具
 * <p>
 * 轮换 User-Agent、随机休眠，模拟人类浏览行为。
 */
public class AntiCrawlUtil {

    private static final String[] USER_AGENTS = {
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Safari/605.1.15",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:109.0) Gecko/20100101 Firefox/119.0"
    };

    private static final Random RANDOM = new Random();

    /**
     * 随机获取一个 User-Agent
     */
    public static String getRandomUserAgent() {
        return USER_AGENTS[RANDOM.nextInt(USER_AGENTS.length)];
    }

    /**
     * 随机休眠，模拟人类浏览行为
     *
     * @param min 最小休眠时间（毫秒）
     * @param max 最大休眠时间（毫秒）
     */
    public static void randomSleep(int min, int max) {
        try {
            int sleepTime = min + RANDOM.nextInt(max - min + 1);
            Thread.sleep(sleepTime);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
