package org.labs.genesis.dashboard.technology.springmvc.metadata;

public final class DashboardHtmlEscaper {

    private DashboardHtmlEscaper() {
    }

    public static String escapeText(String value) {
        return escape(value, false);
    }

    public static String escapeAttribute(String value) {
        return escape(value, true);
    }

    private static String escape(String value, boolean attribute) {

        if (value == null) {
            return "";
        }

        StringBuilder result = new StringBuilder(value.length());

        for (int i = 0; i < value.length(); i++) {

            char c = value.charAt(i);

            switch (c) {

                case '&' -> result.append("&amp;");
                case '<' -> result.append("&lt;");
                case '>' -> result.append("&gt;");

                case '"' ->
                        result.append(attribute ? "&quot;" : "\"");

                case '\'' ->
                        result.append(attribute ? "&#39;" : "'");

                // Protection contre les directives Genesis et les expressions inline Thymeleaf.
                case '$' -> result.append("&#36;");
                case '{' -> result.append("&#123;");
                case '}' -> result.append("&#125;");
                case '[' -> result.append("&#91;");
                case ']' -> result.append("&#93;");

                case '\r' -> result.append("&#13;");

                default -> result.append(c);
            }
        }

        return result.toString();
    }
}