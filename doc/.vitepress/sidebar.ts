import type {DefaultTheme} from 'vitepress'

const group = (text: string, items: [string, string][]): DefaultTheme.SidebarItem => ({
    text,
    collapsed: false,
    items: items.map(([label, link]) => ({text: label, link}))
})

const sidebar: DefaultTheme.Sidebar = {
    '/guide/': [
        group('开始', [
            ['框架概览', '/guide/'],
            ['快速开始', '/guide/quick-start'],
            ['架构与执行链路', '/guide/architecture'],
            ['集成方式', '/guide/integration'],
            ['测试指南', '/guide/testing']
        ]),
        group('了解能力', [
            ['支持的数据库', '/guide/database'],
            ['方言兼容矩阵', '/reference/dialect-matrix'],
            ['MySQL 风格 SQL', '/reference/sql-compatibility'],
            ['组合场景', '/guide/scenarios'],
            ['功能对比', '/guide/comparison'],
            ['性能与压测', '/guide/benchmark'],
            ['交流群', '/guide/exchange']
        ])
    ],
    '/core/': [
        group('核心概念', [
            ['核心概念总览', '/core/'],
            ['表类与视图类', '/core/table-view'],
            ['字段映射规则', '/core/mapping'],
            ['主键与主键策略', '/core/sequence'],
            ['分页', '/core/page'],
            ['方言与 SQL 翻译', '/core/dialect']
        ])
    ],
    '/usage/': [
        group('四种操作方式', [
            ['操作方式总览', '/usage/'],
            ['Mapper 接口操作', '/usage/mapper'],
            ['模板操作', '/usage/template'],
            ['IService 业务层', '/usage/service'],
            ['链式操作 Flex', '/usage/flex'],
            ['不翻译的原始 SQL', '/usage/jdbc']
        ])
    ],
    '/plugin/': [
        group('插件与治理', [
            ['启用方式', '/plugin/'],
            ['多租户', '/plugin/tenant'],
            ['数据权限', '/plugin/permission'],
            ['逻辑删除', '/plugin/logic-delete'],
            ['乐观锁', '/plugin/version'],
            ['动态表名', '/plugin/dynamic'],
            ['关键字转义', '/plugin/transform'],
            ['字段拦截', '/plugin/processor'],
            ['多数据源与分片', '/plugin/datasource'],
            ['缓存', '/plugin/cache'],
            ['事务', '/plugin/transaction']
        ]),
        group('监听器与审计', [
            ['监听器与审计总览', '/observe/'],
            ['Listener 与 SQL 日志', '/observe/listener'],
            ['数据变更审计', '/observe/audit']
        ])
    ],
    '/observe/': [
        group('监听器与审计', [
            ['监听器与审计总览', '/observe/'],
            ['Listener 与 SQL 日志', '/observe/listener'],
            ['数据变更审计', '/observe/audit']
        ]),
        group('插件与治理', [['全部插件', '/plugin/']])
    ],
    '/reference/': [
        group('SQL 参考', [
            ['MySQL 风格 SQL', '/reference/sql-compatibility'],
            ['方言兼容矩阵', '/reference/dialect-matrix'],
            ['SQL 函数参考', '/reference/sql-functions'],
            ['类型处理器', '/reference/type-handler']
        ]),
        group('注解手册', [
            ['参考手册总览', '/reference/'],
            ['全量注解索引', '/reference/annotations-index'],
            ['表与视图注解', '/reference/annotations-model'],
            ['Mapper 接口注解', '/reference/annotations-mapper'],
            ['条件与排序', '/reference/conditions'],
            ['数据填充与校验', '/reference/validation']
        ]),
        group('速查表', [
            ['内置 @函数', '/reference/functions'],
            ['配置项总表', '/reference/config'],
            ['方言类清单', '/guide/database'],
            ['常见问题', '/question/']
        ])
    ],
    '/expand/': [
        group('扩展能力', [
            ['扩展能力总览', '/expand/'],
            ['代码生成器', '/expand/generator'],
            ['TDengine 时序库', '/expand/tdengine'],
            ['IoTDB 表模型', '/expand/iotdb'],
            ['生态', '/ecology/']
        ])
    ],
    '/question/': [group('排错', [['最佳实践与常见问题', '/question/']])],
    '/change-log/': [group('版本', [['升级日志', '/change-log/']])],
    '/users/': [group('关于', [['用户', '/users/'], ['交流群', '/guide/exchange']])],
    '/ecology/': [group('生态', [['生态项目', '/ecology/'], ['代码生成器', '/expand/generator']])],
    '/': [
        group('开始', [
            ['框架概览', '/guide/'],
            ['快速开始', '/guide/quick-start'],
            ['架构与执行链路', '/guide/architecture'],
            ['集成方式', '/guide/integration'],
            ['测试指南', '/guide/testing']
        ])
    ]
}

export default sidebar
