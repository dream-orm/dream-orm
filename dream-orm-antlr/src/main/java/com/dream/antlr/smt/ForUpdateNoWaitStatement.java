package com.dream.antlr.smt;

/**
 * {@code FOR UPDATE NOWAIT} 锁定子句标记节点。
 * 通过独立类型让方言渲染器区分普通 FOR UPDATE 与不等待锁失败的目标行为。
 */
public class ForUpdateNoWaitStatement extends ForUpdateStatement {
}
