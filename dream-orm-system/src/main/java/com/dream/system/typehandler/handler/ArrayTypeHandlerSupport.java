package com.dream.system.typehandler.handler;

import com.dream.util.common.ObjectUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * String[] 和 Long[] 的 JDBC 字符串编码辅助。
 * 兼容不能表达 null、逗号或空数组的普通逗号格式，必要时切换为带标记的 JSON 格式。
 */
final class ArrayTypeHandlerSupport {
    private static final String JSON_PREFIX = "@dream-json:";

    private ArrayTypeHandlerSupport() {
    }

    static String encodeStrings(String[] values) {
        if (values.length == 0) {
            return JSON_PREFIX + "[]";
        }
        StringBuilder plain = new StringBuilder();
        boolean jsonRequired = false;
        for (int i = 0; i < values.length; i++) {
            String value = values[i];
            if (value == null || value.indexOf(',') >= 0) {
                jsonRequired = true;
                break;
            }
            if (i > 0) {
                plain.append(',');
            }
            plain.append(value);
        }
        if (!jsonRequired) {
            String joined = plain.toString();
            // 空字符串或与内部前缀相同的值无法通过普通格式往返，必须改用 JSON。
            if (!joined.startsWith(JSON_PREFIX)
                    && !ObjectUtil.isNull(joined)) {
                return joined;
            }
        }
        return JSON_PREFIX + encodeStringArray(values);
    }

    static String[] decodeStrings(String value) {
        if (value == null) {
            return null;
        }
        if (value.startsWith(JSON_PREFIX)) {
            return parseStringArray(value.substring(JSON_PREFIX.length()));
        }
        if (ObjectUtil.isNull(value)) {
            return null;
        }
        // 未带标记的旧数据继续按原分隔规则读取，保证升级兼容。
        return value.split(",", -1);
    }

    static String encodeLongs(Long[] values) {
        if (values.length == 0) {
            return JSON_PREFIX + "[]";
        }
        boolean hasNull = false;
        StringBuilder plain = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            Long value = values[i];
            if (value == null) {
                hasNull = true;
                break;
            }
            if (i > 0) {
                plain.append(',');
            }
            plain.append(value);
        }
        if (!hasNull) {
            String joined = plain.toString();
            if (!joined.startsWith(JSON_PREFIX)
                    && !ObjectUtil.isNull(joined)) {
                return joined;
            }
        }
        // 只要存在 null，就无法在逗号格式中与字符串 "null" 区分。
        StringBuilder builder = new StringBuilder(JSON_PREFIX)
                .append('[');
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(values[i] == null ? "null" : values[i]);
        }
        return builder.append(']').toString();
    }

    static Long[] decodeLongs(String value) {
        if (value == null) {
            return null;
        }
        if (value.startsWith(JSON_PREFIX)) {
            return parseLongArray(value.substring(JSON_PREFIX.length()));
        }
        if (ObjectUtil.isNull(value)) {
            return null;
        }
        String[] values = value.split(",", -1);
        Long[] result = new Long[values.length];
        for (int i = 0; i < values.length; i++) {
            String item = values[i];
            if (item.isEmpty()) {
                throw new IllegalArgumentException(
                        "Long[] 中存在空元素，请使用 null 或有效整数"
                );
            }
            try {
                result[i] = Long.valueOf(item);
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException(
                        "无法将“" + item + "”转换为 Long",
                        exception
                );
            }
        }
        return result;
    }

    private static String encodeStringArray(String[] values) {
        StringBuilder builder = new StringBuilder("[");
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                builder.append(',');
            }
            String value = values[i];
            if (value == null) {
                builder.append("null");
            } else {
                appendJsonString(builder, value);
            }
        }
        return builder.append(']').toString();
    }

    private static void appendJsonString(StringBuilder builder, String value) {
        builder.append('"');
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            switch (character) {
                case '"':
                    builder.append("\\\"");
                    break;
                case '\\':
                    builder.append("\\\\");
                    break;
                case '\b':
                    builder.append("\\b");
                    break;
                case '\f':
                    builder.append("\\f");
                    break;
                case '\n':
                    builder.append("\\n");
                    break;
                case '\r':
                    builder.append("\\r");
                    break;
                case '\t':
                    builder.append("\\t");
                    break;
                default:
                    if (character < 0x20) {
                        builder.append("\\u");
                        String hex = Integer.toHexString(character);
                        for (int j = hex.length(); j < 4; j++) {
                            builder.append('0');
                        }
                        builder.append(hex);
                    } else {
                        builder.append(character);
                    }
                    break;
            }
        }
        builder.append('"');
    }

    private static String[] parseStringArray(String value) {
        JsonReader reader = new JsonReader(value);
        reader.skipWhitespace();
        reader.expect('[');
        List<String> values = new ArrayList<>();
        reader.skipWhitespace();
        if (reader.consume(']')) {
            reader.expectEnd();
            return new String[0];
        }
        while (true) {
            reader.skipWhitespace();
            if (reader.consumeNull()) {
                values.add(null);
            } else {
                values.add(reader.readString());
            }
            reader.skipWhitespace();
            if (reader.consume(']')) {
                reader.expectEnd();
                break;
            }
            reader.expect(',');
        }
        return values.toArray(new String[0]);
    }

    private static Long[] parseLongArray(String value) {
        JsonReader reader = new JsonReader(value);
        reader.skipWhitespace();
        reader.expect('[');
        List<Long> values = new ArrayList<>();
        reader.skipWhitespace();
        if (reader.consume(']')) {
            reader.expectEnd();
            return new Long[0];
        }
        while (true) {
            reader.skipWhitespace();
            if (reader.consumeNull()) {
                values.add(null);
            } else {
                String number = reader.readNumber();
                try {
                    values.add(Long.valueOf(number));
                } catch (NumberFormatException exception) {
                    throw new IllegalArgumentException(
                            "无法将“" + number + "”转换为 Long",
                            exception
                    );
                }
            }
            reader.skipWhitespace();
            if (reader.consume(']')) {
                reader.expectEnd();
                break;
            }
            reader.expect(',');
        }
        return values.toArray(new Long[0]);
    }

    /**
     * 仅供数组元素往返使用的轻量 JSON 读取器，避免引入新的运行时依赖。
     */
    private static final class JsonReader {
        private final String value;
        private int index;

        private JsonReader(String value) {
            this.value = value;
        }

        private void skipWhitespace() {
            while (index < value.length()
                    && Character.isWhitespace(value.charAt(index))) {
                index++;
            }
        }

        private boolean consume(char expected) {
            if (index < value.length() && value.charAt(index) == expected) {
                index++;
                return true;
            }
            return false;
        }

        private boolean consumeNull() {
            if (value.startsWith("null", index)) {
                index += 4;
                return true;
            }
            return false;
        }

        private void expect(char expected) {
            if (!consume(expected)) {
                throw invalid();
            }
        }

        private String readString() {
            expect('"');
            StringBuilder builder = new StringBuilder();
            while (index < value.length()) {
                char character = value.charAt(index++);
                if (character == '"') {
                    return builder.toString();
                }
                if (character < 0x20) {
                    throw invalid();
                }
                if (character != '\\') {
                    builder.append(character);
                    continue;
                }
                if (index >= value.length()) {
                    throw invalid();
                }
                char escaped = value.charAt(index++);
                switch (escaped) {
                    case '"':
                    case '\\':
                    case '/':
                        builder.append(escaped);
                        break;
                    case 'b':
                        builder.append('\b');
                        break;
                    case 'f':
                        builder.append('\f');
                        break;
                    case 'n':
                        builder.append('\n');
                        break;
                    case 'r':
                        builder.append('\r');
                        break;
                    case 't':
                        builder.append('\t');
                        break;
                    case 'u':
                        builder.append(readUnicode());
                        break;
                    default:
                        throw invalid();
                }
            }
            throw invalid();
        }

        private char readUnicode() {
            if (index + 4 > value.length()) {
                throw invalid();
            }
            String hex = value.substring(index, index + 4);
            for (int i = 0; i < hex.length(); i++) {
                if (Character.digit(hex.charAt(i), 16) < 0) {
                    throw invalid();
                }
            }
            index += 4;
            try {
                return (char) Integer.parseInt(hex, 16);
            } catch (NumberFormatException exception) {
                throw invalid();
            }
        }

        private String readNumber() {
            int start = index;
            if (index < value.length() && value.charAt(index) == '-') {
                index++;
            }
            int digitsStart = index;
            while (index < value.length()
                    && Character.isDigit(value.charAt(index))) {
                index++;
            }
            if (digitsStart == index) {
                throw invalid();
            }
            return value.substring(start, index);
        }

        private void expectEnd() {
            skipWhitespace();
            if (index != value.length()) {
                throw invalid();
            }
        }

        private IllegalArgumentException invalid() {
            return new IllegalArgumentException(
                    "数组数据格式错误：" + value
            );
        }
    }
}
