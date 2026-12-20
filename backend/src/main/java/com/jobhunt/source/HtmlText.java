package com.jobhunt.source;

import org.springframework.web.util.HtmlUtils;

// Job descriptions arrive as HTML. The agent and the page only need plain text.
public final class HtmlText {
    private HtmlText() {}

    public static String clean(String html) {
        if (html == null) return "";
        String s = HtmlUtils.htmlUnescape(html); // &lt;p&gt; -> <p>  (Greenhouse escapes its HTML)
        s = s.replaceAll("(?i)<(br|/p|/li|/h[1-6]|/div)[^>]*>", "\n").replaceAll("<[^>]+>", "");
        s = HtmlUtils.htmlUnescape(s).replace('\u00a0', ' '); // &amp;nbsp; needs a second pass
        return s.replaceAll("[ \\t]+", " ").replaceAll("\\s*\\n\\s*", "\n").trim();
    }
}
