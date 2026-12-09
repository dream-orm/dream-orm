package com.dream.antlr.exception;

/**
 * SQL 解析异常。支持携带原始 SQL 与出错位置，便于生成带定位标记的可读报错。
 */
public class AntlrException extends Exception {
    /**
     * 单行最大展示宽度（终端常见宽度 80，留少量余量避免自动换行）
     */
    private static final int MAX_LINE_WIDTH = 76;
    /**
     * 出错位置左侧保留的展示宽度
     */
    private static final int LEFT_CONTEXT = 24;
    /**
     * 省略号标记
     */
    private static final String ELLIPSIS = "...";
    private final String sql;
    private final int position;

    public AntlrException(String message) {
        this(message, null, -1, null);
    }

    public AntlrException(String message, Exception e) {
        this(message, null, -1, e);
    }

    public AntlrException(String message, String sql, int position) {
        this(message, sql, position, null);
    }

    public AntlrException(String message, String sql, int position, Exception e) {
        super(message, e);
        this.sql = sql;
        this.position = position;
    }

    /**
     * 组装带 SQL 原文与 ^ 定位标记的报错文本。公开供解析层在抛出时直接生成完整消息，
     * 保证异常链任意一层被取 message 时都带有定位信息。
     * 对过长的 SQL 行只展示出错位置附近的窗口，避免终端自动换行导致 ^ 与字符错位。
     */
    public static String format(String message, String sql, int position) {
        if (message == null) {
            message = "";
        }
        if (sql == null || sql.isEmpty() || position < 0 || position > sql.length()) {
            return message;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(message).append("\n");

        // 定位出错位置所在的行（支持 SQL 换行）
        int lineStart = Math.max(sql.lastIndexOf('\n', position - 1) + 1, 0);
        int lineEnd = sql.indexOf('\n', position);
        if (lineEnd < 0) {
            lineEnd = sql.length();
        }
        int column = position - lineStart;
        int lineNo = 1;
        for (int i = 0; i < lineStart; i++) {
            if (sql.charAt(i) == '\n') {
                lineNo++;
            }
        }
        sb.append("第").append(lineNo).append("行，第").append(column + 1).append("列：\n");

        String lineText = sql.substring(lineStart, lineEnd);
        int errorColumn = displayWidth(lineText, column); // 出错位置相对行首的显示宽度

        int windowStart = 0;
        int windowEnd = lineText.length();
        String prefix = "";
        String suffix = "";

        if (displayWidth(lineText, lineText.length()) > MAX_LINE_WIDTH) {
            // 让出错点落在窗口左侧约 LEFT_CONTEXT 处，保证其右侧有足够上下文
            windowStart = charIndexAtWidth(lineText, Math.max(0, errorColumn - LEFT_CONTEXT));
            if (windowStart > 0) {
                prefix = ELLIPSIS;
            }
            int budget = MAX_LINE_WIDTH - prefix.length() - ELLIPSIS.length();
            int startWidth = displayWidth(lineText, windowStart);
            windowEnd = charIndexAtWidth(lineText, startWidth + budget, windowStart);
            if (windowEnd < lineText.length()) {
                suffix = ELLIPSIS;
            }
        }

        // SQL 片段独占一行、不加前缀，确保 ^ 与字符显示位置一一对应
        sb.append(prefix).append(lineText, windowStart, windowEnd).append(suffix).append("\n");
        int indent = prefix.length() + errorColumn - displayWidth(lineText, windowStart);
        for (int i = 0; i < indent; i++) {
            sb.append(' ');
        }
        sb.append('^');
        return sb.toString();
    }

    /**
     * 返回 s[0,end) 的终端显示宽度，中文等全角字符按 2 列计算
     */
    private static int displayWidth(String s, int end) {
        int width = 0;
        for (int i = 0; i < end; i++) {
            width += charWidth(s.charAt(i));
        }
        return width;
    }

    /**
     * 找到使 [fromIndex,index) 显示宽度达到 targetWidth 的字符下标
     */
    private static int charIndexAtWidth(String s, int targetWidth) {
        return charIndexAtWidth(s, targetWidth, 0);
    }

    private static int charIndexAtWidth(String s, int targetWidth, int fromIndex) {
        int width = 0;
        int i = fromIndex;
        while (i < s.length()) {
            width += charWidth(s.charAt(i));
            if (width > targetWidth) {
                break;
            }
            i++;
        }
        return i;
    }

    private static int charWidth(char c) {
        // 常见全角字符：CJK 部首/符号、统一表意文字、兼容表意文字、韩文、全角 ASCII
        if ((c >= 0x2E80 && c <= 0x303F)
                || (c >= 0x4E00 && c <= 0x9FFF)
                || (c >= 0xAC00 && c <= 0xD7A3)
                || (c >= 0xF900 && c <= 0xFAFF)
                || (c >= 0xFF01 && c <= 0xFF60)
                || (c >= 0xFFE0 && c <= 0xFFE6)) {
            return 2;
        }
        return 1;
    }

    public String getSql() {
        return sql;
    }

    public int getPosition() {
        return position;
    }

    /**
     * 生成带出错位置标记的报错信息，例如：
     * SQL语法错误：位置12处出现无法识别的单词'form'
     * select * form user
     * ^
     */
    public String getDetailMessage() {
        return format(getMessage(), sql, position);
    }
}
