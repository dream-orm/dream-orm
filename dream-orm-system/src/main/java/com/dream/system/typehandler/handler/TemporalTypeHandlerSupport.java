package com.dream.system.typehandler.handler;

/**
 * 归一化 JDBC 驱动返回的时区偏移文本。
 * 部分驱动会返回 {@code +08}、{@code +0800}，或使用空格分隔日期时间，
 * 需要在交给 java.time 解析前转换为 ISO-8601 形式。
 */
final class TemporalTypeHandlerSupport {
    private TemporalTypeHandlerSupport() {
    }

    static String normalizeOffset(String value) {
        String text = value.trim();
        int dateTimeSeparator = text.indexOf(' ');
        if (dateTimeSeparator > 0 && text.indexOf('T') < 0) {
            text = text.substring(0, dateTimeSeparator)
                    + 'T'
                    + text.substring(dateTimeSeparator + 1);
        }
        int offsetIndex = -1;
        for (int i = text.length() - 1; i >= 0; i--) {
            char character = text.charAt(i);
            if ((character == '+' || character == '-')
                    && isOffset(text.substring(i))) {
                offsetIndex = i;
                break;
            }
        }
        if (offsetIndex < 0) {
            return text;
        }
        String offset = text.substring(offsetIndex);
        // Java 的时区偏移必须是 +HH:MM 形式，不能保留数据库省略的冒号。
        if (offset.length() == 3) {
            offset = offset + ":00";
        } else if (offset.length() == 5) {
            offset = offset.substring(0, 3) + ":" + offset.substring(3);
        }
        return text.substring(0, offsetIndex) + offset;
    }

    private static boolean isOffset(String value) {
        if (value.length() == 3) {
            return Character.isDigit(value.charAt(1))
                    && Character.isDigit(value.charAt(2));
        }
        if (value.length() == 5) {
            return Character.isDigit(value.charAt(1))
                    && Character.isDigit(value.charAt(2))
                    && Character.isDigit(value.charAt(3))
                    && Character.isDigit(value.charAt(4));
        }
        return value.length() == 6
                && value.charAt(3) == ':'
                && Character.isDigit(value.charAt(1))
                && Character.isDigit(value.charAt(2))
                && Character.isDigit(value.charAt(4))
                && Character.isDigit(value.charAt(5));
    }
}
