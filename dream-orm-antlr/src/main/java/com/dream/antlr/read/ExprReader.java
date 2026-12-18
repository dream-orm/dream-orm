package com.dream.antlr.read;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.util.ExprUtil;

/**
 * SQL 字符读取与词法分析器。
 * 把原始 SQL 切分为带位置信息的 {@link ExprInfo}，并处理注释、字面量、多字符运算符和前瞻读取。
 */
public class ExprReader extends StringReader {
    private ExprInfo lastInfo;

    public ExprReader(String sql) {
        super(sql);
    }

    public ExprInfo push() {
        mark();
        int c = read();
        switch (c) {
            case 48:
            case 49:
            case 50:
            case 51:
            case 52:
            case 53:
            case 54:
            case 55:
            case 56:
            case 57:
                reset();
                lastInfo = pushNumber();
                break;
            case 38:
                mark();
                c = read();
                if (c == 38) {
                    lastInfo = new ExprInfo(ExprType.AND, "&&", getStart(), getEnd());
                } else {
                    reset();
                    lastInfo = new ExprInfo(ExprType.BITAND, "&", getStart(), getEnd());
                }
                break;
            case 39:
                reset();
                lastInfo = pushStr();
                break;
            case 34:
                reset();
                lastInfo = pushJavaStr();
                break;
            case 65:
            case 66:
            case 67:
            case 68:
            case 69:
            case 70:
            case 71:
            case 72:
            case 73:
            case 74:
            case 75:
            case 76:
            case 77:
            case 78:
            case 79:
            case 80:
            case 81:
            case 82:
            case 83:
            case 84:
            case 85:
            case 86:
            case 87:
            case 88:
            case 89:
            case 90:
            case 97:
            case 98:
            case 99:
            case 100:
            case 101:
            case 102:
            case 103:
            case 104:
            case 105:
            case 106:
            case 107:
            case 108:
            case 109:
            case 110:
            case 111:
            case 112:
            case 113:
            case 114:
            case 115:
            case 116:
            case 117:
            case 118:
            case 119:
            case 120:
            case 121:
            case 122:
            case 95:
                reset();
                lastInfo = pushLetter();
                break;
            case 9:
            case 10:
            case 13:
            case 32:
                lastInfo = push();
                break;
            case 33:
                mark();
                c = read();
                if (c == 61) {
                    lastInfo = new ExprInfo(ExprType.NEQ, "<>", getStart(), getEnd());
                } else {
                    reset();
                    lastInfo = new ExprInfo(ExprType.NOT, "!", getStart(), getEnd());
                }
                break;
            case 37:
                lastInfo = new ExprInfo(ExprType.MOD, "%", getStart(), getEnd());
                break;
            case 40:
                lastInfo = new ExprInfo(ExprType.LBRACE, "(", getStart(), getEnd());
                break;
            case 41:
                lastInfo = new ExprInfo(ExprType.RBRACE, ")", getStart(), getEnd());
                break;
            case 42:
                lastInfo = new ExprInfo(ExprType.STAR, "*", getStart(), getEnd());
                break;
            case 43:
                lastInfo = new ExprInfo(ExprType.ADD, "+", getStart(), getEnd());
                break;
            case 45:
                reset();
                lastInfo = pushComment();
                if (lastInfo.getExprType() == ExprType.COMMENT) {
                    lastInfo = push();
                }
                break;
            case 46:
                lastInfo = new ExprInfo(ExprType.DOT, ".", getStart(), getEnd());
                break;
            case 47:
                int slashStart = getStart();
                mark();
                c = read();
                if (c == 42) {
                    StringBuilder raw = new StringBuilder("/*");
                    boolean closed = false;
                    while ((c = read()) != -1) {
                        raw.append((char) c);
                        if (c == 42 && value() == 47) {
                            read();
                            raw.append('/');
                            closed = true;
                            break;
                        }
                    }
                    if (!closed) {
                        lastInfo = new ExprInfo(
                                ExprType.ERR,
                                raw.toString(),
                                slashStart,
                                getEnd()
                        );
                    } else if (raw.length() > 2
                            && (raw.charAt(2) == '+'
                            || raw.charAt(2) == '!')) {
                        // 优化器提示和 MySQL 版本注释必须保留，不能当作普通块注释丢弃。
                        lastInfo = new ExprInfo(
                                ExprType.HINT,
                                raw.toString(),
                                slashStart,
                                getEnd()
                        );
                    } else {
                        // 普通块注释直接跳过并继续读取下一个 token。
                        lastInfo = push();
                    }
                } else {
                    reset();
                    lastInfo = new ExprInfo(
                            ExprType.DIVIDE,
                            "/",
                            slashStart,
                            slashStart + 1
                    );
                }
                break;
            case 44:
                lastInfo = new ExprInfo(ExprType.COMMA, ",", getStart(), getEnd());
                break;
            case 59:
                lastInfo = new ExprInfo(ExprType.SEMICOLON, ";", getStart(), getEnd());
                break;
            case 60:
                mark();
                c = read();
                switch (c) {
                    case 60:
                        lastInfo = new ExprInfo(ExprType.LLM, "<<", getStart(), getEnd());
                        break;
                    case 61:
                        if (value() == 62) {
                            read();
                            lastInfo = new ExprInfo(
                                    ExprType.NULL_SAFE_EQ,
                                    "<=>",
                                    getStart(),
                                    getEnd()
                            );
                        } else {
                            lastInfo = new ExprInfo(ExprType.LEQ, "<=", getStart(), getEnd());
                        }
                        break;
                    case 62:
                        lastInfo = new ExprInfo(ExprType.NEQ, "<>", getStart(), getEnd());
                        break;
                    default:
                        reset();
                        lastInfo = new ExprInfo(ExprType.LT, "<", getStart(), getEnd());
                        break;
                }
                break;
            case 61:
                lastInfo = new ExprInfo(ExprType.EQ, "=", getStart(), getEnd());
                break;
            case 62:
                mark();
                c = read();
                switch (c) {
                    case 61:
                        lastInfo = new ExprInfo(ExprType.GEQ, ">=", getStart(), getEnd());
                        break;
                    case 62:
                        lastInfo = new ExprInfo(ExprType.RRM, ">>", getStart(), getEnd());
                        break;
                    default:
                        reset();
                        lastInfo = new ExprInfo(ExprType.GT, ">", getStart(), getEnd());
                        break;
                }
                break;
            case 63:
                lastInfo = new ExprInfo(ExprType.MARK, "?", getStart(), getEnd());
                break;
            case 64:
                lastInfo = new ExprInfo(ExprType.INVOKER, "@", getStart(), getEnd());
                break;
            case 94:
                lastInfo = new ExprInfo(ExprType.BITXOR, "^", getStart(), getEnd());
                break;
            case 96:
                reset();
                lastInfo = pushSingleMark();
                break;
            case 124:
                mark();
                c = read();
                if (c == 124) {
                    lastInfo = new ExprInfo(ExprType.OR, "||", getStart(), getEnd());
                } else {
                    reset();
                    lastInfo = new ExprInfo(ExprType.BITOR, "|", getStart(), getEnd());
                }
                break;
            case -1: {
                // 文件结束符：StringReader.read() 到达末尾时不更新 start，
                // 这里显式指向 SQL 真正末尾，保证报错定位准确
                int eof = value == null ? 0 : value.length();
                lastInfo = new ExprInfo(ExprType.ACC, "ACC", eof, eof);
                break;
            }
            default:
                if (c >= 19968) {
                    reset();
                    lastInfo = pushLetter();
                    break;
                } else {
                    lastInfo = new ExprInfo(ExprType.ERR, String.valueOf((char) c), getStart(), getEnd());
                }
                break;
        }
        return lastInfo;
    }

    public ExprInfo next() {
        int nextMark = next;
        ExprInfo lastInfoMark = lastInfo;
        ExprInfo exprInfo = push();
        next = nextMark;
        lastInfo = lastInfoMark;
        return exprInfo;
    }

    private ExprInfo pushLetter() {
        mark();
        int tokenStart = getStart();
        int count = 0;
        int c;
        while ((c = read()) != -1 && (ExprUtil.isLetter(c) || ExprUtil.isNumber(c))) {
            count++;
        }
        reset();
        char[] chars = new char[count];
        int len = read(chars, 0, count);
        String info = new String(chars, 0, len);
        // X'..'、B'..'、N'..' 以及 _charset'..' 是带前缀的单个 MySQL 字面量。
        if (c == 39 && isStringIntroducer(info)) {
            ExprInfo string = pushStr();
            return new ExprInfo(
                    ExprType.LITERAL,
                    info + "'" + string.getInfo() + "'",
                    tokenStart,
                    string.getEnd()
            );
        }
        ExprType exprType = ExprUtil.getExprTypeInLetter(info);
        // 函数名与左括号可以存在空白，分类前先越过空白做无副作用前瞻。
        boolean lbrace = isFunctionLBrace(c);
        if (!lbrace && !ExprUtil.isKeyWord(exprType) && ExprUtil.isFunction(exprType)) {
            exprType = ExprType.LETTER;
        } else if ((ExprType.LETTER == exprType
                || ExprType.ROW == exprType) && lbrace) {
            exprType = ExprType.MY_FUNCTION;
        }
        return new ExprInfo(exprType, info, getStart(), getEnd());
    }

    /**
     * 判断当前单词后是否紧跟包含可选空白的左括号。
     */
    private boolean isFunctionLBrace(int nextChar) {
        if (ExprUtil.isLBrace(nextChar)) {
            return true;
        }
        if (!ExprUtil.isBlank(nextChar)) {
            return false;
        }
        int index = next;
        while (index < value.length() && ExprUtil.isBlank(value.charAt(index))) {
            index++;
        }
        return index < value.length() && ExprUtil.isLBrace(value.charAt(index));
    }

    private ExprInfo pushStr() {
        mark();
        skip(1);
        int count = 1;
        int c;
        while ((c = read()) != -1 && !ExprUtil.isStr(c)) {
            count++;
        }
        count++;
        reset();
        char[] chars = new char[count];
        int len = read(chars, 0, count);
        String info = new String(chars, 1, len - 2);
        return new ExprInfo(ExprType.STR, info, getStart(), getEnd());
    }

    private ExprInfo pushJavaStr() {
        mark();
        skip(1);
        int count = 1;
        int c;
        while ((c = read()) != -1 && !ExprUtil.isJavaStr(c)) {
            count++;
        }
        count++;
        reset();
        char[] chars = new char[count];
        int len = read(chars, 0, count);
        String info = new String(chars, 1, len - 2);
        return new ExprInfo(ExprType.JAVA_STR, info, getStart(), getEnd());
    }

    private ExprInfo pushSingleMark() {
        mark();
        skip(1);
        int count = 1;
        int c;
        while ((c = read()) != -1 && !ExprUtil.isSingleMark(c)) {
            count++;
        }
        count++;
        reset();
        char[] chars = new char[count];
        int len = read(chars, 0, count);
        String info = new String(chars, 1, len - 2);
        return new ExprInfo(ExprType.SINGLE_MARK, info, getStart(), getEnd());
    }

    private ExprInfo pushNumber() {
        mark();
        int tokenStart = getStart();
        int c;
        int count = 0;
        while ((c = read()) != -1 && (ExprUtil.isNumber(c) || ExprUtil.isDot(c))) {
            count++;
        }
        // 只有前缀为单个 0 时才按 0x.../0b... 解析十六进制或二进制字面量。
        if (count == 1 && (c == 120 || c == 88 || c == 98 || c == 66)) {
            boolean hex = c == 120 || c == 88;
            int total = count + 1;
            while ((c = read()) != -1
                    && (hex ? isHexDigit(c) : c == 48 || c == 49)) {
                total++;
            }
            reset();
            char[] literalChars = new char[total];
            int literalLen = read(literalChars, 0, total);
            return new ExprInfo(
                    ExprType.LITERAL,
                    new String(literalChars, 0, literalLen),
                    tokenStart,
                    getEnd()
            );
        }
        if (ExprUtil.isLetter(c)) {
            reset();
            return pushLetter();
        }
        reset();
        char[] chars = new char[count];
        int len = read(chars, 0, count);
        String info = new String(chars, 0, len);
        return new ExprInfo(ExprType.NUMBER, info, getStart(), getEnd());

    }

    private boolean isStringIntroducer(String info) {
        return "X".equalsIgnoreCase(info)
                || "B".equalsIgnoreCase(info)
                || "N".equalsIgnoreCase(info)
                || (info.startsWith("_") && info.length() > 1);
    }

    private boolean isHexDigit(int c) {
        return c >= 48 && c <= 57
                || c >= 65 && c <= 70
                || c >= 97 && c <= 102;
    }

    private ExprInfo pushComment() {
        mark();
        read();
        int second = read();
        // 当前只把带空格的 "-- " 识别为注释，避免把连续减号误判为注释。
        if (second == 45 && value() == 32) {
            read();
            int count = 3;
            int c = read();
            while (c != -1 && c != 10) {
                c = read();
                count++;
            }
            reset();
            char[] chars = new char[count];
            int len = read(chars, 0, count);
            String comment = new String(chars, 0, len);
            return new ExprInfo(ExprType.COMMENT, comment, getStart(), getEnd());
        }
        if (second == 62) {
            // '->>' 必须先于 '->' 识别，避免 JSON 运算符被拆成两个 token。
            if (value() == 62) {
                read();
                return new ExprInfo(
                        ExprType.JSON_UNQUOTE_ARROW,
                        "->>",
                        getStart(),
                        getEnd()
                );
            }
            return new ExprInfo(
                    ExprType.JSON_ARROW,
                    "->",
                    getStart(),
                    getEnd()
            );
        }
        reset();
        read();
        return new ExprInfo(ExprType.SUB, "-", getStart(), getEnd());
    }

    public ExprInfo getLastInfo() {
        return lastInfo;
    }

    /**
     * 返回正在解析的原始 SQL，用于生成带定位信息的报错。
     */
    public String getSource() {
        return value;
    }
}
