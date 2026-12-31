package com.courseplatform.module.course.service;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.safety.Safelist;

/** 只保留文字排版标签，不允许属性、链接、图片或嵌入内容。 */
final class CourseIntroHtml {

    private static final Safelist FORMATTING = Safelist.none().addTags(
            "p", "br", "h2", "h3", "h4", "strong", "b", "em", "i", "u", "s",
            "ul", "ol", "li", "blockquote", "pre", "code");

    private CourseIntroHtml() {
    }

    static String clean(String html) {
        if (html == null || html.isBlank()) {
            return null;
        }
        String safe = Jsoup.clean(html, "", FORMATTING, new Document.OutputSettings().prettyPrint(false)).strip();
        return safe.isBlank() ? null : safe;
    }
}
