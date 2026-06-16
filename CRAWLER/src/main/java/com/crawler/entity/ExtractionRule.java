package com.crawler.entity;

/**
 * 灵活的字段提取规则
 * <p>
 * 定义从 HTML 行容器中提取单个字段的方式：
 * 用什么 CSS 选择器、取什么属性、是否必填。
 */
public class ExtractionRule {

    /** 映射到 Article 字段名，如 "title"、"url"、"author"、"imageUrl" */
    private String fieldName;

    /** 相对于行容器的 CSS 子选择器（空字符串表示从行元素自身提取） */
    private String cssSelector;

    /** 要提取的属性："text"、"href"、"src" 或任意 HTML 属性名 */
    private String attribute;

    /** 该字段为空时是否跳过整行 */
    private boolean required;

    public ExtractionRule() {}

    public ExtractionRule(String fieldName, String cssSelector, String attribute, boolean required) {
        this.fieldName = fieldName;
        this.cssSelector = cssSelector;
        this.attribute = attribute;
        this.required = required;
    }

    public String getFieldName() { return fieldName; }
    public void setFieldName(String fieldName) { this.fieldName = fieldName; }

    public String getCssSelector() { return cssSelector; }
    public void setCssSelector(String cssSelector) { this.cssSelector = cssSelector; }

    public String getAttribute() { return attribute; }
    public void setAttribute(String attribute) { this.attribute = attribute; }

    public boolean isRequired() { return required; }
    public void setRequired(boolean required) { this.required = required; }
}
