---
description: "VersionInject 与 VersionHandler 的 ObjectWrapper 参数签名、版本条件追加与更新失败判定。"
---

# 乐观锁

`VersionInject` 在更新时自动追加 `version = 当前值` 条件，并写入新版本值；版本不匹配则更新 0 行。

多表 UPDATE 中版本条件和新版本赋值都会使用主表别名限定；JOIN 表存在同名列时不会被误认为主版本列。

## Handler 接口

`com.dream.mate.version.inject.VersionHandler`：

```java
public interface VersionHandler {
    default boolean isVersion(MethodInfo methodInfo, String table) {
        // 表中存在 getVersionColumn() 指定列时为 true
        ...
    }

    String getCurVersion(ObjectWrapper objectWrapper);
    String getNextVersion(ObjectWrapper objectWrapper);
    String getVersionColumn();
}
```

| 方法 | 说明 |
| --- | --- |
| `isVersion(MethodInfo, String table)` | default，按表是否存在版本列判断 |
| `getCurVersion(ObjectWrapper)` | 当前版本值，返回 `String` |
| `getNextVersion(ObjectWrapper)` | 新版本值，返回 `String` |
| `getVersionColumn()` | 版本列名，**无参数** |

`ObjectWrapper` 的全名是 `com.dream.util.common.ObjectWrapper`，用于读取入参对象的字段值。

`getCurVersion` 或 `getNextVersion` 返回 `null` 时会输出 SQL `NULL`，不会生成字符串 `null`。

## 启用

```java
@Bean
public Inject[] injects() {
    return new Inject[]{new VersionInject(new VersionHandler() {
        @Override
        public String getVersionColumn() {
            return "version";
        }

        @Override
        public String getCurVersion(ObjectWrapper wrapper) {
            return String.valueOf(wrapper.get("version"));
        }

        @Override
        public String getNextVersion(ObjectWrapper wrapper) {
            return String.valueOf(((Integer) wrapper.get("version")) + 1);
        }
    })};
}
```

## 使用与判定

```java
AccountView view = templateMapper.selectById(AccountView.class, 1);
view.setName("new name");

int rows = templateMapper.updateById(view);
if (rows == 0) {
    // 版本已被其它事务更新过，按业务重试或提示冲突
}
```

::: tip
版本字段必须通过 `@Column` 注册到表类里，否则 `isVersion` 默认判断为 `false`，插件不会生效。
:::

## 相关

- [插件启用方式](/plugin/)
- [事务](/plugin/transaction)
- [逻辑删除](/plugin/logic-delete)
