package com.crawler.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;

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

/**
 * 爬虫图形界面（Swing）
 * <p>
 * 功能：快速切换数据源、可视化配置、进度条、实时日志、结果表格。
 */
public class CrawlerGUI extends JFrame {

    // ==================== 配置输入组件 ====================
    private JComboBox<String> sourceCombo;
    private JTextField urlField;
    private JTextField selectorField;
    private JTextField pagesField;
    private JComboBox<String> outputFormatCombo;
    private JTextField outputPathField;
    private JTextField intervalField;
    private JTextField titleMinLengthField;

    // ==================== 深层爬取组件 ====================
    private JCheckBox enableDeepCheck;
    private JPanel deepPanel;
    private JTextField contentSelectorField;
    private JTextField authorSelectorField;
    private JTextField dateSelectorField;
    private JTextField imageSelectorField;
    private JTextField maxDetailPagesField;
    private JTextField detailIntervalField;

    // ==================== 结果与日志组件 ====================
    private JTable resultTable;
    private DefaultTableModel tableModel;
    private JTextArea logArea;

    // ==================== 进度与状态 ====================
    private JProgressBar progressBar;
    private JLabel statusLabel;

    // ==================== 按钮 ====================
    private JButton startButton;
    private JButton stopButton;
    private JButton clearLogButton;
    private JButton clearResultButton;
    private JButton analyzeButton;

    // ==================== 后台任务引用 ====================
    private CrawlTask currentTask;

    // ==================== 入口 ====================
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
            } catch (Exception ignored) {}
            CrawlerGUI gui = new CrawlerGUI();
            gui.setVisible(true);
        });
    }

    // ==================== 构造器 ====================
    public CrawlerGUI() {
        setTitle("Java 爬虫工具 v2.0");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 850);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(6, 6));

        add(buildConfigPanel(), BorderLayout.NORTH);
        add(buildCenterPanel(), BorderLayout.CENTER);

        JPanel southPanel = new JPanel(new BorderLayout(4, 4));
        southPanel.add(buildStatusPanel(), BorderLayout.NORTH);
        southPanel.add(buildButtonPanel(), BorderLayout.SOUTH);
        add(southPanel, BorderLayout.SOUTH);

        loadConfigDefaults();
    }

    // ==================== NORTH：配置面板 ====================
    private JPanel buildConfigPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("爬虫配置"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(3, 6, 3, 6);

        int row = 0;

        // --- 数据源选择 ---
        gbc.gridx = 0; gbc.gridy = row;
        gbc.anchor = GridBagConstraints.EAST;
        gbc.weightx = 0; gbc.fill = GridBagConstraints.NONE;
        panel.add(new JLabel("数据源："), gbc);

        sourceCombo = new JComboBox<>();
        gbc.gridx = 1; gbc.gridy = row;
        gbc.anchor = GridBagConstraints.WEST;
        panel.add(sourceCombo, gbc);

        JButton refreshBtn = new JButton("刷新");
        refreshBtn.addActionListener(e -> refreshSources());
        gbc.gridx = 2; gbc.gridy = row;
        panel.add(refreshBtn, gbc);

        sourceCombo.addActionListener(e -> onSourceSelected());
        row++;

        // --- 目标网址 ---
        gbc.gridx = 0; gbc.gridy = row;
        gbc.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel("目标网址："), gbc);

        urlField = new JTextField(45);
        urlField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                autoUpdateOutputPath();
            }
        });
        gbc.gridx = 1; gbc.gridy = row;
        gbc.gridwidth = 2;
        gbc.weightx = 1.0; gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;
        panel.add(urlField, gbc);
        gbc.gridwidth = 1;
        row++;

        // --- CSS选择器 + 爬取页数 ---
        gbc.gridx = 0; gbc.gridy = row;
        gbc.weightx = 0; gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel("CSS选择器："), gbc);

        selectorField = new JTextField(25);
        gbc.gridx = 1; gbc.gridy = row;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;
        panel.add(selectorField, gbc);

        gbc.gridx = 2; gbc.gridy = row;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel("  爬取页数："), gbc);

        pagesField = new JTextField("1", 4);
        gbc.gridx = 3; gbc.gridy = row;
        gbc.anchor = GridBagConstraints.WEST;
        panel.add(pagesField, gbc);
        row++;

        // --- 输出格式 + 输出路径 ---
        gbc.gridx = 0; gbc.gridy = row;
        gbc.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel("输出格式："), gbc);

        outputFormatCombo = new JComboBox<>(new String[]{"txt", "csv", "json"});
        gbc.gridx = 1; gbc.gridy = row;
        gbc.anchor = GridBagConstraints.WEST;
        panel.add(outputFormatCombo, gbc);

        gbc.gridx = 2; gbc.gridy = row;
        gbc.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel("  输出路径："), gbc);

        outputPathField = new JTextField(12);
        gbc.gridx = 3; gbc.gridy = row;
        gbc.anchor = GridBagConstraints.WEST;
        panel.add(outputPathField, gbc);
        row++;

        // --- 请求间隔 + 标题最小长度 ---
        gbc.gridx = 0; gbc.gridy = row;
        gbc.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel("请求间隔(ms)："), gbc);

        intervalField = new JTextField("2000", 6);
        gbc.gridx = 1; gbc.gridy = row;
        gbc.anchor = GridBagConstraints.WEST;
        panel.add(intervalField, gbc);

        gbc.gridx = 2; gbc.gridy = row;
        gbc.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel("  标题最小长度："), gbc);

        titleMinLengthField = new JTextField("2", 4);
        gbc.gridx = 3; gbc.gridy = row;
        gbc.anchor = GridBagConstraints.WEST;
        panel.add(titleMinLengthField, gbc);
        row++;

        // --- 深层爬取开关 ---
        gbc.gridx = 0; gbc.gridy = row;
        gbc.anchor = GridBagConstraints.EAST;
        enableDeepCheck = new JCheckBox("启用深层爬取");
        enableDeepCheck.addActionListener(e -> toggleDeepPanel());
        gbc.gridx = 1; gbc.gridy = row;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.WEST;
        panel.add(enableDeepCheck, gbc);
        gbc.gridwidth = 1;
        row++;

        // --- 深层爬取面板（初始隐藏） ---
        deepPanel = buildDeepPanel();
        gbc.gridx = 0; gbc.gridy = row;
        gbc.gridwidth = 4;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        panel.add(deepPanel, gbc);
        deepPanel.setVisible(false);
        gbc.gridwidth = 1;

        return panel;
    }

    private JPanel buildDeepPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("深层爬取设置"));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(2, 4, 2, 4);

        g.gridx = 0; g.gridy = 0; g.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel("正文选择器："), g);
        contentSelectorField = new JTextField("div.article-content p", 30);
        g.gridx = 1; g.gridy = 0; g.anchor = GridBagConstraints.WEST;
        panel.add(contentSelectorField, g);

        g.gridx = 0; g.gridy = 1; g.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel("作者选择器："), g);
        authorSelectorField = new JTextField(20);
        g.gridx = 1; g.gridy = 1; g.anchor = GridBagConstraints.WEST;
        panel.add(authorSelectorField, g);

        g.gridx = 2; g.gridy = 1; g.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel("  日期选择器："), g);
        dateSelectorField = new JTextField(20);
        g.gridx = 3; g.gridy = 1; g.anchor = GridBagConstraints.WEST;
        panel.add(dateSelectorField, g);

        g.gridx = 0; g.gridy = 2; g.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel("图片选择器："), g);
        imageSelectorField = new JTextField(20);
        g.gridx = 1; g.gridy = 2; g.anchor = GridBagConstraints.WEST;
        panel.add(imageSelectorField, g);

        g.gridx = 2; g.gridy = 2; g.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel("  最大详情页数："), g);
        maxDetailPagesField = new JTextField("50", 5);
        g.gridx = 3; g.gridy = 2; g.anchor = GridBagConstraints.WEST;
        panel.add(maxDetailPagesField, g);

        g.gridx = 0; g.gridy = 3; g.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel("详情请求间隔(ms)："), g);
        detailIntervalField = new JTextField("1000", 6);
        g.gridx = 1; g.gridy = 3; g.anchor = GridBagConstraints.WEST;
        panel.add(detailIntervalField, g);

        return panel;
    }

    // ==================== CENTER：结果表格 + 日志 ====================
    private JSplitPane buildCenterPanel() {
        tableModel = new DefaultTableModel(
                new String[]{"序号", "标题", "链接", "来源", "正文预览"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        resultTable = new JTable(tableModel);
        resultTable.setAutoCreateRowSorter(true);
        resultTable.setFillsViewportHeight(true);
        resultTable.getColumnModel().getColumn(0).setPreferredWidth(50);
        resultTable.getColumnModel().getColumn(1).setPreferredWidth(200);
        resultTable.getColumnModel().getColumn(2).setPreferredWidth(300);
        resultTable.getColumnModel().getColumn(3).setPreferredWidth(80);
        resultTable.getColumnModel().getColumn(4).setPreferredWidth(300);

        JScrollPane tableScroll = new JScrollPane(resultTable);
        tableScroll.setBorder(BorderFactory.createTitledBorder("爬取结果"));

        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setLineWrap(true);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createTitledBorder("运行日志"));
        logScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableScroll, logScroll);
        splitPane.setResizeWeight(0.55);
        splitPane.setDividerSize(6);
        return splitPane;
    }

    // ==================== 进度条面板 ====================
    private JPanel buildStatusPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 4));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("爬取进度"),
                BorderFactory.createEmptyBorder(2, 8, 2, 8)));

        progressBar = new JProgressBar(0, 100);
        progressBar.setValue(0);
        progressBar.setStringPainted(true);
        progressBar.setString("就绪");
        panel.add(progressBar, BorderLayout.CENTER);

        statusLabel = new JLabel("  等待开始...");
        statusLabel.setFont(statusLabel.getFont().deriveFont(12.0f));
        panel.add(statusLabel, BorderLayout.EAST);

        return panel;
    }

    // ==================== 按钮面板 ====================
    private JPanel buildButtonPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 6));
        startButton = new JButton("开始抓取");
        stopButton = new JButton("停止");
        analyzeButton = new JButton("分析页面");
        clearLogButton = new JButton("清空日志");
        clearResultButton = new JButton("清空结果");
        stopButton.setEnabled(false);

        startButton.addActionListener(e -> startCrawl());
        stopButton.addActionListener(e -> stopCrawl());
        analyzeButton.addActionListener(e -> analyzePage());
        clearLogButton.addActionListener(e -> clearLog());
        clearResultButton.addActionListener(e -> clearResults());

        panel.add(startButton);
        panel.add(stopButton);
        panel.add(analyzeButton);
        panel.add(clearLogButton);
        panel.add(clearResultButton);
        return panel;
    }

    // ==================== 配置加载 ====================
    private void loadConfigDefaults() {
        refreshSources();
        urlField.setText(ConfigUtil.get("url", ""));
        selectorField.setText(ConfigUtil.get("selector", "ul li a"));
        pagesField.setText(String.valueOf(ConfigUtil.getInt("pages", 1)));
        outputFormatCombo.setSelectedItem(ConfigUtil.get("output", "txt"));
        outputPathField.setText(ConfigUtil.get("outputPath", "crawler_data"));
        intervalField.setText(String.valueOf(ConfigUtil.getInt("interval", 2000)));
        titleMinLengthField.setText(String.valueOf(ConfigUtil.getInt("titleMinLength", 2)));
        appendLog("GUI 已启动 v2.0，配置已从 config.properties 加载。\n");
        appendLog("提示：可手动输入网址，或从数据源下拉框快速切换。\n\n");
    }

    private void refreshSources() {
        MultiSourceConfig.reload();
        sourceCombo.removeAllItems();
        sourceCombo.addItem("单源模式（手动配置）");
        for (String name : MultiSourceConfig.getSourceNames()) {
            sourceCombo.addItem(name);
        }
    }

    private void onSourceSelected() {
        String selected = (String) sourceCombo.getSelectedItem();
        if (selected == null || selected.startsWith("单源模式")) return;

        CrawlSource src = MultiSourceConfig.loadSource(selected);
        if (src == null) return;

        urlField.setText(src.getUrl());
        selectorField.setText(src.getSelector());
        pagesField.setText(String.valueOf(src.getPages()));
        outputFormatCombo.setSelectedItem(src.getOutputFormat());
        outputPathField.setText(src.getOutputPath());
        intervalField.setText(String.valueOf(src.getInterval()));
        titleMinLengthField.setText(String.valueOf(src.getTitleMinLength()));

        DeepCrawlConfig deep = src.getDeepCrawlConfig();
        if (deep != null && deep.isEnabled()) {
            enableDeepCheck.setSelected(true);
            contentSelectorField.setText(nvl(deep.getContentSelector()));
            authorSelectorField.setText(nvl(deep.getAuthorSelector()));
            dateSelectorField.setText(nvl(deep.getDateSelector()));
            imageSelectorField.setText(nvl(deep.getImageSelector()));
            maxDetailPagesField.setText(String.valueOf(deep.getMaxDetailPages()));
            detailIntervalField.setText(String.valueOf(deep.getDetailInterval()));
            deepPanel.setVisible(true);
        } else {
            enableDeepCheck.setSelected(false);
            deepPanel.setVisible(false);
        }

        appendLog("已切换到数据源：" + selected + " -> " + src.getUrl() + "\n");
    }

    private void toggleDeepPanel() {
        deepPanel.setVisible(enableDeepCheck.isSelected());
        SwingUtilities.getWindowAncestor(deepPanel).validate();
    }

    // ==================== 输入校验 ====================
    private boolean validateInputs() {
        if (urlField.getText().trim().isEmpty()) {
            showError("请输入目标网址"); return false;
        }
        try {
            int p = Integer.parseInt(pagesField.getText().trim());
            if (p <= 0) { showError("爬取页数必须为正整数"); return false; }
        } catch (NumberFormatException e) {
            showError("爬取页数格式不正确"); return false;
        }
        try {
            int iv = Integer.parseInt(intervalField.getText().trim());
            if (iv < 0) { showError("请求间隔不能为负数"); return false; }
        } catch (NumberFormatException e) {
            showError("请求间隔格式不正确"); return false;
        }
        try {
            int ml = Integer.parseInt(titleMinLengthField.getText().trim());
            if (ml < 0) { showError("标题最小长度不能为负数"); return false; }
        } catch (NumberFormatException e) {
            showError("标题最小长度格式不正确"); return false;
        }
        if (enableDeepCheck.isSelected()) {
            try {
                int md = Integer.parseInt(maxDetailPagesField.getText().trim());
                if (md <= 0) { showError("最大详情页数必须为正整数"); return false; }
            } catch (NumberFormatException e) {
                showError("最大详情页数格式不正确"); return false;
            }
            try {
                int di = Integer.parseInt(detailIntervalField.getText().trim());
                if (di < 0) { showError("详情请求间隔不能为负数"); return false; }
            } catch (NumberFormatException e) {
                showError("详情请求间隔格式不正确"); return false;
            }
        }
        return true;
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "输入错误", JOptionPane.WARNING_MESSAGE);
    }

    // ==================== 控制逻辑 ====================
    private void startCrawl() {
        if (!validateInputs()) return;

        CrawlSource src = new CrawlSource();
        src.setName("手动配置");
        src.setUrl(urlField.getText().trim());
        src.setSelector(selectorField.getText().trim());
        src.setPages(Integer.parseInt(pagesField.getText().trim()));
        src.setOutputFormat((String) outputFormatCombo.getSelectedItem());
        autoUpdateOutputPath();
        src.setOutputPath(outputPathField.getText().trim());
        src.setInterval(Integer.parseInt(intervalField.getText().trim()));
        src.setTitleMinLength(Integer.parseInt(titleMinLengthField.getText().trim()));

        if (enableDeepCheck.isSelected()) {
            DeepCrawlConfig deep = new DeepCrawlConfig();
            deep.setEnabled(true);
            deep.setContentSelector(contentSelectorField.getText().trim());
            String author = authorSelectorField.getText().trim();
            if (!author.isEmpty()) deep.setAuthorSelector(author);
            String date = dateSelectorField.getText().trim();
            if (!date.isEmpty()) deep.setDateSelector(date);
            String img = imageSelectorField.getText().trim();
            if (!img.isEmpty()) deep.setImageSelector(img);
            deep.setMaxDetailPages(Integer.parseInt(maxDetailPagesField.getText().trim()));
            deep.setDetailInterval(Integer.parseInt(detailIntervalField.getText().trim()));
            src.setDeepCrawlConfig(deep);
        }

        startButton.setEnabled(false);
        stopButton.setEnabled(true);
        progressBar.setValue(0);
        progressBar.setString("准备中...");
        statusLabel.setText("  正在初始化...");

        appendLog("========== 开始爬取 ==========\n");
        appendLog("目标网址：" + src.getUrl() + "\n");
        appendLog("输出格式：" + src.getOutputFormat() + "\n");
        if (src.getDeepCrawlConfig() != null) {
            appendLog("深层爬取：已启用\n");
        }
        appendLog("==============================\n\n");

        currentTask = new CrawlTask(src);
        currentTask.addPropertyChangeListener(evt -> {
            if ("progress".equals(evt.getPropertyName())) {
                int pct = (Integer) evt.getNewValue();
                SwingUtilities.invokeLater(() -> {
                    progressBar.setValue(pct);
                    progressBar.setString(pct + "%");
                    if (pct < 100) {
                        statusLabel.setText("  正在爬取... " + pct + "%");
                    }
                });
            }
        });
        currentTask.execute();
    }

    private void stopCrawl() {
        if (currentTask != null && !currentTask.isDone()) {
            currentTask.cancel(true);
            progressBar.setString("已停止");
            statusLabel.setText("  用户取消了爬取");
            appendLog("\n⚠ 正在停止爬取...\n");
        }
    }

    private void analyzePage() {
        String url = urlField.getText().trim();
        if (url.isEmpty()) {
            showError("请先输入目标网址");
            return;
        }
        appendLog("========== 页面分析 ==========\n");
        appendLog("正在分析：" + url + "\n\n");

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                String html = HttpCrawler.getHtml(url);
                if (html == null || html.isEmpty()) {
                    return "页面获取失败！请检查网址是否正确。\n";
                }
                return PageAnalyzer.analyzeAndFormat(html, url);
            }

            @Override
            protected void done() {
                try {
                    appendLog(get());
                } catch (Exception e) {
                    appendLog("分析出错：" + e.getMessage() + "\n");
                }
            }
        }.execute();
    }

    private void clearLog() { logArea.setText(""); }

    private void clearResults() { tableModel.setRowCount(0); }

    // ==================== 自动输出路径 ====================
    private void autoUpdateOutputPath() {
        String url = urlField.getText().trim();
        if (url.isEmpty()) return;
        String domain = UrlUtil.extractDomain(url);
        if (!domain.equals("unknown") && !domain.isEmpty()) {
            outputPathField.setText("output" + java.io.File.separator + domain + java.io.File.separator + domain);
        }
    }

    private void appendLog(final String msg) {
        if (SwingUtilities.isEventDispatchThread()) {
            logArea.append(msg);
            logArea.setCaretPosition(logArea.getDocument().getLength());
        } else {
            SwingUtilities.invokeLater(() -> {
                logArea.append(msg);
                logArea.setCaretPosition(logArea.getDocument().getLength());
            });
        }
    }

    // ==================== 完成回调 ====================
    private void onCrawlComplete(List<Article> results) {
        startButton.setEnabled(true);
        stopButton.setEnabled(false);
        progressBar.setValue(100);
        progressBar.setString("完成");
        statusLabel.setText("  爬取完成！");

        if (results == null || results.isEmpty()) {
            appendLog("\n未抓取到任何数据。\n");
            progressBar.setString("无数据");
        } else {
            appendLog("\n共抓取 " + results.size() + " 条数据\n");
            int index = 1;
            for (Article a : results) {
                String preview = "";
                if (a.getContent() != null) {
                    preview = a.getContent().length() > 60
                            ? a.getContent().substring(0, 60) + "..."
                            : a.getContent();
                }
                tableModel.addRow(new Object[]{
                        index++, a.getTitle(), a.getUrl(),
                        nvl(a.getSource()), preview
                });
            }
        }
        appendLog("爬虫运行结束。\n");
    }

    // ==================== 内部类：后台爬取任务 ====================
    private class CrawlTask extends SwingWorker<List<Article>, String> {
        private final CrawlSource source;

        CrawlTask(CrawlSource source) {
            this.source = source;
        }

        @Override
        protected List<Article> doInBackground() {
            try {
                Set<Article> results = CrawlEngine.crawlSource(
                        source,
                        () -> isCancelled(),
                        msg -> publish(msg),
                        progress -> setProgress(progress)
                );
                if (!isCancelled() && !results.isEmpty()) {
                    FileStorage.save(results, source.getOutputPath(), source.getOutputFormat());
                    publish("\n文件已保存至：" + source.getOutputPath()
                            + "." + source.getOutputFormat() + "（时间戳子目录）\n");
                }
                return new ArrayList<>(results);
            } catch (Exception e) {
                publish("\n爬取出错：" + e.getMessage() + "\n");
                return new ArrayList<>();
            }
        }

        @Override
        protected void process(List<String> chunks) {
            for (String msg : chunks) {
                appendLog(msg);
            }
        }

        @Override
        protected void done() {
            try {
                List<Article> results = get();
                onCrawlComplete(results);
            } catch (InterruptedException e) {
                appendLog("\n爬取已取消。\n");
                resetState();
            } catch (java.util.concurrent.ExecutionException e) {
                Throwable cause = e.getCause();
                appendLog("\n爬取出错：" + (cause != null ? cause.getMessage() : e.getMessage()) + "\n");
                progressBar.setString("出错");
                statusLabel.setText("  爬取出错");
                resetState();
            } catch (java.util.concurrent.CancellationException e) {
                appendLog("\n爬取已取消。\n");
                resetState();
            }
        }

        private void resetState() {
            startButton.setEnabled(true);
            stopButton.setEnabled(false);
            progressBar.setString("就绪");
            statusLabel.setText("  等待开始...");
        }
    }

    private static String nvl(String s) { return s == null ? "" : s; }
}
