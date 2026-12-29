package com.dream.antlr.read;

/**
 * 递归下降解析器使用的轻量字符串游标。
 * 在输入文本上维护读取、回退和当前区间位置，不复制子串；访问器面向同包子类，便于各 Expr 分层推进字符。
 */
public class StringReader {
    private final int length;
    protected String value;
    protected int next = 0;
    protected int mark = 0;
    protected int start = 0;
    protected int end = 0;

    public StringReader(String value) {
        this.value = value == null ? "" : value;
        this.length = this.value.length();
    }

    protected int read() {
        if (next >= length) {
            return -1;
        }
        start = next;
        int c = value.charAt(next++);
        end = next;
        return c;
    }

    protected int read(char[] cbuf, int off, int len) {
        value.getChars(next, next + len, cbuf, off);
        start = next;
        next += len;
        end = next;
        return len;
    }

    protected int skip(int ns) {
        start = next;
        next += ns;
        end = next;
        return ns;
    }

    protected void mark() {
        mark = next;

    }

    protected int value() {
        if (next >= length) {
            return -1;
        }
        return value.charAt(next);
    }

    protected void reset() {
        next = mark;
    }

    public int getStart() {
        return start;
    }

    public int getEnd() {
        return end;
    }

}
