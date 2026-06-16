package com.crawler.storage;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;

/**
 * 数据库存储工具
 * <p>
 * 使用 MySQL 保存爬取结果。
 * 使用前请确保 MySQL 已启动，并修改下方的数据库连接信息。
 */
public class DBUtil {

    // ========== 修改为你自己的数据库连接信息 ==========
    private static final String URL = "jdbc:mysql://localhost:3306/crawler_db?serverTimezone=Asia/Shanghai&useSSL=false";
    private static final String USER = "root";
    private static final String PWD = "123456";

    public static Connection getConnection() throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        return DriverManager.getConnection(URL, USER, PWD);
    }

    /**
     * 保存单篇文章到数据库
     */
    public static void saveArticle(String title, String url, String content) {
        String sql = "INSERT INTO article(title, url, content) VALUES(?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, title);
            ps.setString(2, url);
            ps.setString(3, content);
            ps.executeUpdate();
            System.out.println("入库成功：" + title);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** 建表 SQL（首次使用时执行）： */
    /*
    CREATE DATABASE IF NOT EXISTS crawler_db DEFAULT CHARSET utf8mb4;
    USE crawler_db;
    CREATE TABLE IF NOT EXISTS article (
        id INT AUTO_INCREMENT PRIMARY KEY,
        title VARCHAR(500),
        url VARCHAR(1000),
        content TEXT,
        author VARCHAR(100),
        publish_date VARCHAR(50),
        image_url VARCHAR(1000),
        source VARCHAR(100),
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    );
    */
}
