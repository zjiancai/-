package com.crawler.storage;

import com.crawler.entity.Article;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;

/**
 * 文件存储
 * <p>
 * 支持 TXT / CSV / JSON 三种输出格式，
 * 每次运行自动创建带时间戳的子目录，避免覆盖历史数据。
 */
public class FileStorage {

    private static final SimpleDateFormat TS_FMT = new SimpleDateFormat("yyyyMMdd_HHmmss");

    /**
     * 根据格式保存数据（自动创建时间戳子目录）
     *
     * @param articles 文章集合
     * @param basePath 基础输出路径（如 output/gdei.edu.cn/gdei.edu.cn）
     * @param format   输出格式：txt / csv / json
     */
    public static void save(Collection<Article> articles, String basePath, String format) {
        // 过滤无效数据
        List<Article> validList = new ArrayList<>();
        for (Article a : articles) {
            if (a.getTitle() != null && !a.getTitle().isEmpty()
                    && a.getUrl() != null && !a.getUrl().isEmpty()) {
                validList.add(a);
            }
        }

        if (validList.isEmpty()) {
            System.out.println("没有有效数据可写入");
            return;
        }

        // 创建带时间戳的子目录：output/domain/20260616_195530/
        String timestamp = TS_FMT.format(new Date());
        File baseDir = new File(basePath).getParentFile();
        String folderName = new File(basePath).getName();
        String tsBasePath;
        if (baseDir != null) {
            tsBasePath = baseDir.getAbsolutePath() + File.separator + timestamp + File.separator + folderName;
        } else {
            tsBasePath = timestamp + File.separator + basePath;
        }

        // 确保父目录存在
        File file = new File(tsBasePath + "." + format.toLowerCase());
        File parentDir = file.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs();
        }

        // 按格式写入
        switch (format.toLowerCase()) {
            case "csv":
                saveAsCsv(validList, tsBasePath + ".csv");
                break;
            case "json":
                saveAsJson(validList, tsBasePath + ".json");
                break;
            case "txt":
            default:
                saveAsTxt(validList, tsBasePath + ".txt");
                break;
        }
    }

    // ==================== TXT ====================
    private static void saveAsTxt(Collection<Article> articles, String filePath) {
        try (FileWriter writer = new FileWriter(filePath, false)) {
            for (Article a : articles) {
                writer.write("标题：" + a.getTitle() + "\r\n");
                writer.write("链接：" + a.getUrl() + "\r\n");
                writer.write("简介：" + nvl(a.getSummary()) + "\r\n");
                if (a.getAuthor() != null) writer.write("作者：" + a.getAuthor() + "\r\n");
                if (a.getPublishDate() != null) writer.write("日期：" + a.getPublishDate() + "\r\n");
                if (a.getImageUrl() != null) writer.write("图片：" + a.getImageUrl() + "\r\n");
                if (a.getSource() != null) writer.write("来源：" + a.getSource() + "\r\n");
                if (a.getContent() != null) {
                    String preview = a.getContent().length() > 200
                            ? a.getContent().substring(0, 200) + "..."
                            : a.getContent();
                    writer.write("正文：" + preview + "\r\n");
                }
                writer.write("-------------------------\r\n");
            }
            System.out.println("已保存为 TXT：" + filePath + "（" + articles.size() + " 条）");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // ==================== CSV ====================
    private static void saveAsCsv(Collection<Article> articles, String filePath) {
        try (FileWriter writer = new FileWriter(filePath, false)) {
            writer.write("﻿"); // BOM，兼容 Excel 打开
            writer.write("标题,链接,简介,作者,发布日期,图片,正文,来源\r\n");
            for (Article a : articles) {
                writer.write(escapeCsv(a.getTitle()) + ",");
                writer.write(escapeCsv(a.getUrl()) + ",");
                writer.write(escapeCsv(a.getSummary()) + ",");
                writer.write(escapeCsv(a.getAuthor()) + ",");
                writer.write(escapeCsv(a.getPublishDate()) + ",");
                writer.write(escapeCsv(a.getImageUrl()) + ",");
                writer.write(escapeCsv(a.getContent()) + ",");
                writer.write(escapeCsv(a.getSource()) + "\r\n");
            }
            System.out.println("已保存为 CSV：" + filePath + "（" + articles.size() + " 条）");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static String escapeCsv(String field) {
        if (field == null) return "";
        if (field.contains(",") || field.contains("\"") || field.contains("\n")) {
            return "\"" + field.replace("\"", "\"\"") + "\"";
        }
        return field;
    }

    // ==================== JSON ====================
    private static void saveAsJson(Collection<Article> articles, String filePath) {
        try (FileWriter writer = new FileWriter(filePath, false)) {
            writer.write("[\n");
            int count = 0;
            int size = articles.size();
            for (Article a : articles) {
                count++;
                writer.write("  {\n");
                writer.write("    \"title\": \"" + escapeJson(a.getTitle()) + "\",\n");
                writer.write("    \"url\": \"" + escapeJson(a.getUrl()) + "\",\n");
                writer.write("    \"summary\": \"" + escapeJson(nvl(a.getSummary())) + "\"");
                if (a.getAuthor() != null)
                    writer.write(",\n    \"author\": \"" + escapeJson(a.getAuthor()) + "\"");
                if (a.getPublishDate() != null)
                    writer.write(",\n    \"publishDate\": \"" + escapeJson(a.getPublishDate()) + "\"");
                if (a.getImageUrl() != null)
                    writer.write(",\n    \"imageUrl\": \"" + escapeJson(a.getImageUrl()) + "\"");
                if (a.getContent() != null)
                    writer.write(",\n    \"content\": \"" + escapeJson(a.getContent()) + "\"");
                if (a.getSource() != null)
                    writer.write(",\n    \"source\": \"" + escapeJson(a.getSource()) + "\"");
                writer.write("\n  }" + (count < size ? "," : "") + "\n");
            }
            writer.write("]");
            System.out.println("已保存为 JSON：" + filePath + "（" + articles.size() + " 条）");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static String escapeJson(String field) {
        if (field == null) return "";
        return field.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r")
                    .replace("\t", "\\t");
    }

    private static String nvl(String s) {
        return s == null ? "" : s;
    }
}
