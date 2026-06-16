# Java 网页爬虫工具 v2.0

一个功能完整的 **Java 桌面级网页爬虫**，支持列表页抓取、深层详情页提取、多数据源管理、反反爬策略，提供 CLI 命令行与 Swing 图形界面双模式。

---

## 目录

- [快速开始](#快速开始)
- [功能特性](#功能特性)
- [项目结构](#项目结构)
- [架构设计](#架构设计)
- [运行模式](#运行模式)
  - [CLI 命令行模式](#cli-命令行模式)
  - [GUI 图形界面模式](#gui-图形界面模式)
- [配置说明](#配置说明)
  - [基础配置](#基础配置)
  - [多数据源配置](#多数据源配置)
  - [灵活提取规则](#灵活提取规则)
- [核心流程](#核心流程)
- [输出格式](#输出格式)
- [数据库存储](#数据库存储)
- [反反爬策略](#反反爬策略)
- [页面分析器](#页面分析器)
- [构建与打包](#构建与打包)
- [技术栈](#技术栈)
- [许可证](#许可证)

---

## 快速开始

```bash
# 1. 克隆项目
git clone <repo-url>
cd CRAWLER

# 2. 编译打包
mvn clean package

# 3. 运行（三种方式）
java -jar target/java-crawler-2.0.jar --gui                          # 启动图形界面
java -jar target/java-crawler-2.0.jar --url https://example.com/     # 命令行模式
java -jar target/java-crawler-2.0.jar --help                         # 查看帮助
```

---

## 功能特性

| 特性 | 说明 |
|------|------|
| **列表页爬取** | CSS 选择器定位链接，自动提取标题与 URL，支持 `{page}` 分页占位符 |
| **深层爬取** | 跟进详情页提取正文、作者、日期、图片，可限制抓取数量 |
| **灵活规则** | 通过配置文件定义任意字段的提取规则（CSS + 属性名） |
| **多数据源** | 一次配置多个网站/栏目，按名称快速切换 |
| **页面分析** | 自动扫描页面 HTML 结构，推荐最优 CSS 选择器 |
| **三种输出** | TXT（可读）、CSV（Excel 兼容，带 BOM）、JSON（结构化） |
| **时间戳归档** | 每次运行自动创建时间戳子目录，历史数据不丢失 |
| **反反爬** | User-Agent 轮换、随机延迟、Referer 伪装、超时控制 |
| **双界面** | CLI 适合脚本自动化，Swing GUI 适合交互式使用 |
| **MySQL 存储** | 可选将结果存入 MySQL 数据库 |
| **可取消** | GUI 模式下可随时停止爬取，CLI 模式响应中断信号 |

---

## 项目结构

```
CRAWLER/
├── pom.xml                                 # Maven 项目描述
├── config.properties                       # 爬虫配置文件
├── README.md                               # 项目文档
├── src/main/java/com/crawler/
│   ├── CrawlerMain.java                    # ★ 主入口（CLI 模式）
│   ├── entity/                             # 数据实体层
│   │   ├── Article.java                    #   文章模型（title/url/content/author/date/image/source）
│   │   ├── CrawlSource.java                #   数据源定义（URL/选择器/输出/规则/深层配置）
│   │   ├── DeepCrawlConfig.java            #   深层爬取配置（正文/作者/日期/图片选择器/速率限制）
│   │   └── ExtractionRule.java             #   字段提取规则（字段名/CSS选择器/属性/是否必填）
│   ├── gui/
│   │   └── CrawlerGUI.java                 # ★ Swing 图形界面（Nimbus 风格）
│   ├── storage/                            # 存储层
│   │   ├── FileStorage.java                #   文件存储（TXT/CSV/JSON）
│   │   └── DBUtil.java                     #   MySQL 数据库存储
│   └── util/                               # 工具层
│       ├── CrawlEngine.java                # ★ 爬取编排核心（列表+深层，进度/日志/取消回调）
│       ├── HtmlParser.java                 #   HTML 解析器（Jsoup，传统/规则双模式）
│       ├── HttpCrawler.java                #   HTTP 请求器（HttpURLConnection，重定向跟随）
│       ├── PageAnalyzer.java               #   页面结构分析器（CSS 选择器推荐）
│       ├── MultiSourceConfig.java          #   多来源配置解析器
│       ├── ConfigUtil.java                 #   配置文件读取工具
│       ├── AntiCrawlUtil.java              #   反反爬虫工具（UA 轮换/随机延迟）
│       └── UrlUtil.java                    #   URL 工具（域名提取）
└── target/                                 # Maven 构建产物
    ├── java-crawler-2.0.jar                #   可执行 uber-JAR（含依赖）
    └── output/                             #   爬取结果输出目录
```

---

## 架构设计

项目采用**分层架构**，各层职责清晰，依赖方向自上而下：

```
┌─────────────────────────────────────────────┐
│              表示层 (Presentation)           │
│   CrawlerMain (CLI)  │  CrawlerGUI (Swing)  │
├─────────────────────────────────────────────┤
│              编排层 (Orchestration)          │
│              CrawlEngine                     │
│     （协调列表抓取、深层抓取、去重、频率控制）   │
├──────────────┬──────────────────────────────┤
│   解析层      │     网络层                    │
│ HtmlParser   │   HttpCrawler                │
│ PageAnalyzer │   AntiCrawlUtil              │
├──────────────┴──────────────────────────────┤
│              配置层 (Configuration)          │
│  ConfigUtil  │  MultiSourceConfig           │
├─────────────────────────────────────────────┤
│              实体层 (Entity)                 │
│  Article  │  CrawlSource  │  DeepCrawlConfig │
│  ExtractionRule                             │
├─────────────────────────────────────────────┤
│              存储层 (Storage)                │
│  FileStorage (TXT/CSV/JSON)  │  DBUtil      │
└─────────────────────────────────────────────┘
```

**关键设计决策：**

- **`CrawlEngine`** 通过函数式接口（`Callable<Boolean>` 取消检查、`Consumer<String>` 日志、`Consumer<Integer>` 进度）解耦 CLI 与 GUI，同一套爬取逻辑被两种界面复用。
- **进度分段**：深层爬取启用时，列表阶段占 40%，深层阶段占 60%，整体呈现平滑的 0-100% 进度。
- **规则驱动**：`ExtractionRule` 支持任意 CSS 选择器 + 属性名组合，无需修改代码即可适配不同网站结构。

---

## 运行模式

### CLI 命令行模式

```bash
# 基本爬取（使用 config.properties 中的默认值）
java -jar target/java-crawler-2.0.jar

# 指定目标网址和输出格式
java -jar target/java-crawler-2.0.jar --url https://example.com/news --output json

# 多页爬取（URL 需包含 {page} 占位符）
java -jar target/java-crawler-2.0.jar --url "https://example.com/news?page={page}" --pages 5

# 启用深层爬取（进入详情页抓正文）
java -jar target/java-crawler-2.0.jar --url "https://example.com/" \
    --deep --deep-content "div.article-body p" --max-detail 30

# 完整深层爬取示例
java -jar target/java-crawler-2.0.jar \
    --url "https://example.com/news" \
    --pages 3 \
    --output json \
    --deep \
    --deep-content "div.content p" \
    --deep-author "span.author" \
    --deep-date "time.publish-date" \
    --deep-image "img.featured" \
    --max-detail 50 \
    --detail-interval 1500

# 按数据源名称爬取
java -jar target/java-crawler-2.0.jar --source sports

# 列出所有已配置的数据源
java -jar target/java-crawler-2.0.jar --list-sources

# 分析页面结构（推荐 CSS 选择器）
java -jar target/java-crawler-2.0.jar --analyze --url https://example.com/

# 启动图形界面
java -jar target/java-crawler-2.0.jar --gui

# 查看帮助
java -jar target/java-crawler-2.0.jar --help
```

#### 完整 CLI 参数列表

| 参数 | 说明 | 默认值 |
|------|------|--------|
| `--gui` | 启动图形界面 | — |
| `--url <url>` | 目标网址（支持 `{page}` 分页占位符） | `config.properties` 中的值 |
| `--pages <N>` | 爬取页数 | 1 |
| `--selector <sel>` | CSS 选择器 | `ul li a` |
| `--output <fmt>` | 输出格式：`txt` / `csv` / `json` | `txt` |
| `--outputPath <path>` | 输出文件路径 | 自动按域名生成 |
| `--source <name>` | 运行指定数据源（多来源模式） | — |
| `--list-sources` | 列出所有已配置的数据源 | — |
| `--deep` | 启用深层爬取 | 关闭 |
| `--deep-content <sel>` | 正文 CSS 选择器 | `div.article-content p` |
| `--deep-author <sel>` | 作者 CSS 选择器 | — |
| `--deep-date <sel>` | 日期 CSS 选择器 | — |
| `--deep-image <sel>` | 图片 CSS 选择器 | — |
| `--max-detail <N>` | 最大详情页数 | 50 |
| `--detail-interval <ms>` | 详情页请求间隔（毫秒） | 1000 |
| `--analyze` | 分析页面结构 | — |
| `--help, -h` | 显示帮助信息 | — |

### GUI 图形界面模式

通过 `--gui` 或直接运行 `CrawlerGUI.main()` 启动。界面布局：

```
┌──────────────────────────────────────────────────┐
│  爬虫配置                                        │
│  数据源：[下拉框 ▼] [刷新]                       │
│  目标网址：[____________________________]        │
│  CSS选择器：[____________] 爬取页数：[___]        │
│  输出格式：[下拉框 ▼] 输出路径：[________]        │
│  请求间隔(ms)：[____] 标题最小长度：[__]          │
│  ☑ 启用深层爬取                                  │
│  ┌─ 深层爬取设置 ──────────────────────────┐     │
│  │ 正文选择器：[___________________]        │     │
│  │ 作者选择器：[_________] 日期选择器：[______] │  │
│  │ 图片选择器：[_________] 最大详情页数：[__]  │  │
│  │ 详情请求间隔(ms)：[____]                  │     │
│  └──────────────────────────────────────────┘     │
├──────────────────────────────────────────────────┤
│  爬取结果（表格）              │  运行日志        │
│  # │ 标题 │ 链接 │ 来源 │ 预览 │  ...             │
├──────────────────────────────────────────────────┤
│  爬取进度                                        │
│  [████████░░░░░░░░░░] 45%      正在爬取... 45%   │
│  [开始抓取] [停止] [分析页面] [清空日志] [清空结果]│
└──────────────────────────────────────────────────┘
```

**GUI 功能要点：**

- **数据源下拉框**：从 `config.properties` 动态加载，选择后自动填充所有配置项
- **实时进度条**：`SwingWorker` 后台执行，不阻塞 UI
- **结果表格**：支持按列排序，实时追加爬取结果
- **页面分析按钮**：输入网址后点击即可获得 CSS 选择器推荐
- **随时停止**：点击"停止"按钮取消正在进行的爬取任务

---

## 配置说明

### 基础配置

`config.properties` 中的基础配置项：

```properties
# 目标网址
url=https://www.gdei.edu.cn/

# CSS 选择器（定位列表中的链接）
selector=ul li a

# 输出格式：txt / csv / json
output=txt

# 输出文件路径（不含后缀，程序自动加时间戳子目录）
outputPath=crawler_data

# 标题最小长度（过滤过短的无效标题）
titleMinLength=2

# 请求间隔（毫秒），程序会在此基础上加 0~2000ms 随机延迟
interval=2000

# 请求超时（毫秒）
timeout=5000
```

### 多数据源配置

可以在同一个配置文件中定义多个数据源，通过名称切换：

```properties
# 声明所有数据源名称（逗号分隔）
crawler.sources=sports,finance

# --- sports 数据源 ---
crawler.source.sports.url=https://sports.example.com/news
crawler.source.sports.selector=ul.news-list li a
crawler.source.sports.outputPath=sports_data
crawler.source.sports.outputFormat=txt
crawler.source.sports.pages=1
crawler.source.sports.interval=2000
crawler.source.sports.titleMinLength=2

# 深层爬取
crawler.source.sports.deep.enabled=true
crawler.source.sports.deep.contentSelector=div.article-body p
crawler.source.sports.deep.authorSelector=span.author
crawler.source.sports.deep.dateSelector=time.date
crawler.source.sports.deep.maxDetailPages=30
crawler.source.sports.deep.detailInterval=1500

# --- finance 数据源 ---
crawler.source.finance.url=https://finance.example.com/headlines
crawler.source.finance.selector=div.headline a
crawler.source.finance.outputPath=finance_data
crawler.source.finance.outputFormat=csv
```

### 灵活提取规则

当默认的 `<a>` 标签提取不满足需求时，可定义灵活规则：

```properties
# 规则数量
crawler.source.sports.rules.count=3

# 规则 1：提取标题
crawler.source.sports.rules.1.field=title
crawler.source.sports.rules.1.selector=h3 a
crawler.source.sports.rules.1.attribute=text
crawler.source.sports.rules.1.required=true

# 规则 2：提取链接
crawler.source.sports.rules.2.field=url
crawler.source.sports.rules.2.selector=h3 a
crawler.source.sports.rules.2.attribute=href
crawler.source.sports.rules.2.required=true

# 规则 3：提取缩略图（可选）
crawler.source.sports.rules.3.field=imageUrl
crawler.source.sports.rules.3.selector=img.thumb
crawler.source.sports.rules.3.attribute=src
crawler.source.sports.rules.3.required=false
```

**提取属性说明：**
- `text` — 元素的文本内容
- `href` — 链接地址（自动解析为绝对路径）
- `src` — 图片/资源地址（自动解析为绝对路径）
- 其他任意 HTML 属性名（如 `alt`、`title`、`data-id`）

---

## 核心流程

```
                    ┌──────────────┐
                    │  加载配置     │
                    │ config.properties│
                    └──────┬───────┘
                           │
                    ┌──────▼───────┐
                    │  构建 URL 列表 │
                    │ ({page} 替换) │
                    └──────┬───────┘
                           │
              ┌────────────▼────────────┐
              │     列表页抓取循环       │
              │  ┌───────────────────┐  │
              │  │ 1. 检查取消标志    │  │
              │  │ 2. 随机延迟        │  │
              │  │ 3. HTTP 请求       │  │
              │  │ 4. HTML 解析       │  │
              │  │ 5. URL 去重        │  │
              │  │ 6. 进度回调        │  │
              │  └───────────────────┘  │
              └────────────┬────────────┘
                           │
                    ┌──────▼───────┐
                    │ 深层爬取？     │
                    └──┬────────┬──┘
                       │ 否     │ 是
                       │        │
               ┌───────▼──┐ ┌──▼──────────────┐
               │ 保存结果  │ │ 详情页抓取循环    │
               │ TXT/CSV/ │ │ ┌──────────────┐ │
               │ JSON     │ │ │ 正文提取      │ │
               └──────────┘ │ │ 作者提取      │ │
                            │ │ 日期提取      │ │
                            │ │ 图片提取      │ │
                            │ │ 进度回调      │ │
                            │ └──────────────┘ │
                            └────────┬─────────┘
                                     │
                              ┌──────▼──────┐
                              │  保存结果    │
                              │ TXT/CSV/JSON│
                              └─────────────┘
```

---

## 输出格式

每次运行自动创建时间戳子目录：`{outputPath父目录}/{yyyyMMdd_HHmmss}/{文件名}.{格式}`

### TXT 格式
```
标题：关于XXX的通知
链接：https://www.example.com/article/123
简介：关于XXX的通知...
作者：张三
日期：2024-01-15
图片：https://www.example.com/img/123.jpg
来源：sports
正文：文章内容的前200字预览...
-------------------------
```

### CSV 格式
```csv
标题,链接,简介,作者,发布日期,图片,正文,来源
"关于XXX的通知",https://...,关于XXX的通知...,张三,2024-01-15,https://...,文章正文...,sports
```
> 文件头部写入了 UTF-8 BOM（`﻿`），确保 Excel 直接打开时中文不乱码。

### JSON 格式
```json
[
  {
    "title": "关于XXX的通知",
    "url": "https://www.example.com/article/123",
    "summary": "关于XXX的通知...",
    "author": "张三",
    "publishDate": "2024-01-15",
    "imageUrl": "https://www.example.com/img/123.jpg",
    "content": "文章完整正文...",
    "source": "sports"
  }
]
```

---

## 数据库存储

`DBUtil.java` 提供了 MySQL 存储能力，使用前需：

1. **修改数据库连接信息**（[DBUtil.java](src/main/java/com/crawler/storage/DBUtil.java) 第 16-18 行）：

```java
private static final String URL = "jdbc:mysql://localhost:3306/crawler_db?...";
private static final String USER = "root";
private static final String PWD = "123456";
```

2. **执行建表 SQL**（注释在 `DBUtil.java` 中）：

```sql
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
```

> **注意**：当前版本的 GUI 和 CLI 默认使用文件存储。如需启用数据库存储，需在代码中调用 `DBUtil.saveArticle()`。

---

## 反反爬策略

| 策略 | 实现 |
|------|------|
| **User-Agent 轮换** | 随机从 Chrome 120 / Safari 17 / Firefox 119 中选择 |
| **随机延迟** | 请求间隔在 `interval` ~ `interval + 2000ms` 之间随机 |
| **Referer 伪装** | 所有请求统一设置 `Referer: https://www.baidu.com` |
| **请求头伪装** | 设置 `Accept-Language: zh-CN,zh;q=0.9` 等浏览器标准头 |
| **超时保护** | 连接超时可配置（默认 5s），读取超时 = 连接超时 + 3s |
| **重定向跟随** | 自动跟随 301/302 重定向 |

相关代码位于 [AntiCrawlUtil.java](src/main/java/com/crawler/util/AntiCrawlUtil.java) 和 [HttpCrawler.java](src/main/java/com/crawler/util/HttpCrawler.java)。

---

## 页面分析器

`PageAnalyzer` 是一个智能辅助工具，自动分析目标页面的 HTML 结构并推荐 CSS 选择器。

**评分算法：**

- **基础分** = 匹配到的链接数 × 10
- **扣分关键词**：`nav`、`menu`、`header`、`footer`、`sidebar`、`breadcrumb`、`pagination`、`tab`、`search` 等导航元素 → 分数降为 `max(count, 1)`
- **加分关键词**：`news`、`article`、`post`、`rank`、`hot`、`recommend`、`card`、`grid`、`story`、`content`、`main` → 每个 +50 分
- **通用选择器惩罚**：过于简单的选择器（如 `div a`、`div li a`）分数 ÷ 4
- **去重合并**：样本重叠度 ≥ 70% 的选择器视为重复，只保留分数更高的

**使用方式：**
```bash
java -jar target/java-crawler-2.0.jar --analyze --url https://example.com/
```

输出示例：
```
========== 页面分析结果：https://example.com/ ==========

推荐 CSS 选择器（按内容相关性排列）：

1.   div.news-list > ul > li > a            → 25 条链接
       1. 关于举办2024年学术年会的通知
       2. 关于开展教学检查工作的通知
       ...

使用方法：
  java -jar crawler.jar --url https://example.com/ --selector "div.news-list > ul > li > a"
```

---

## 构建与打包

```bash
# 清理并编译
mvn clean compile

# 打包为可执行 JAR（含所有依赖）
mvn clean package

# 生成的 JAR 位于 target/java-crawler-2.0.jar
# 可直接运行：java -jar target/java-crawler-2.0.jar
```

**Maven 插件**：使用 `maven-shade-plugin:3.5.1` 将 Jsoup、MySQL Connector 等依赖一并打入 JAR，生成独立可执行的 uber-JAR。

---

## 技术栈

| 技术 | 版本 | 用途 |
|------|------|------|
| Java | 8 | 运行环境 |
| Maven | 3.x | 项目构建 |
| Jsoup | 1.17.2 | HTML 解析与 CSS 选择器 |
| MySQL Connector/J | 8.0.33 | 数据库驱动（可选） |
| JUnit | 4.13.2 | 单元测试 |
| Swing (Nimbus) | JDK 内置 | 图形界面 |
| HttpURLConnection | JDK 内置 | HTTP 网络请求 |
| maven-shade-plugin | 3.5.1 | 打包 uber-JAR |

**无需额外安装任何运行环境之外的依赖**——所有非 JDK 依赖已打包进 uber-JAR。

---

## 许可证

本项目仅供学习和研究使用。使用爬虫工具时，请遵守目标网站的 `robots.txt` 协议和相关法律法规。
