import type {DefaultTheme} from 'vitepress'

const group = (text: string, items: [string, string][]): DefaultTheme.SidebarItem => ({
    text,
    collapsed: false,
    items: items.map(([label, link]) => ({text: label, link}))
})

const resourceSidebar = () => [
    group('项目资源', [
        ['资源总览', '/resources/'],
        ['最佳实践与常见问题', '/question/'],
        ['组合场景', '/guide/scenarios'],
        ['测试指南', '/guide/testing'],
        ['功能对比', '/guide/comparison']
    ]),
    group('项目与社区', [
        ['升级日志', '/change-log/'],
        ['用户案例', '/users/'],
        ['生态项目', '/ecology/'],
        ['交流群', '/guide/exchange']
    ])
]

const guideSidebar = () => [
    group('开始使用', [
        ['框架概览', '/guide/'],
        ['快速开始', '/guide/quick-start'],
        ['集成方式', '/guide/integration']
    ]),
    group('实战教程', [
        ['实战教程总览', '/tutorial/'],
        ['账号管理 CRUD', '/tutorial/account-crud'],
        ['条件查询与分页', '/tutorial/query-and-page'],
        ['多租户与逻辑删除', '/tutorial/tenant-and-logic-delete']
    ]),
    group('原理与能力', [
        ['架构与执行链路', '/guide/architecture'],
        ['支持的数据库', '/guide/database']
    ])
]

const sidebar: DefaultTheme.Sidebar = {
    '/guide/scenarios': resourceSidebar(),
    '/guide/testing': resourceSidebar(),
    '/guide/comparison': resourceSidebar(),
    '/guide/exchange': resourceSidebar(),
    '/tutorial/': guideSidebar(),
    '/guide/': guideSidebar(),
    '/core/': [
        group('操作方式', [
            ['操作方式总览', '/usage/'],
            ['Mapper 接口操作', '/usage/mapper'],
            ['模板操作', '/usage/template'],
            ['IService 业务层', '/usage/service'],
            ['链式操作 Flex', '/usage/flex'],
            ['不翻译的原始 SQL', '/usage/jdbc']
        ]),
        group('核心模型', [
            ['核心概念总览', '/core/'],
            ['表类与视图类', '/core/table-view'],
            ['字段映射规则', '/core/mapping'],
            ['主键与主键策略', '/core/sequence'],
            ['分页', '/core/page'],
            ['方言与 SQL 翻译', '/core/dialect']
        ])
    ],
    '/usage/': [
        group('操作方式', [
            ['操作方式总览', '/usage/'],
            ['Mapper 接口操作', '/usage/mapper'],
            ['模板操作', '/usage/template'],
            ['IService 业务层', '/usage/service'],
            ['链式操作 Flex', '/usage/flex'],
            ['不翻译的原始 SQL', '/usage/jdbc']
        ]),
        group('核心模型', [
            ['核心概念总览', '/core/'],
            ['表类与视图类', '/core/table-view'],
            ['字段映射规则', '/core/mapping'],
            ['主键与主键策略', '/core/sequence'],
            ['分页', '/core/page'],
            ['方言与 SQL 翻译', '/core/dialect']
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
            ['多数据源与分片', '/plugin/datasource'],
            ['事务', '/plugin/transaction'],
            ['缓存', '/plugin/cache'],
            ['关键字转义', '/plugin/transform'],
            ['字段拦截', '/plugin/processor']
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
        ])
    ],
    '/reference/': [
        {text: '参考手册总览', link: '/reference/'},
        group('SQL 参考', [
            ['MySQL 语法与支持范围', '/reference/sql-compatibility'],
            ['MySQL 跨库翻译', '/reference/mysql-to-dialects'],
            ['方言兼容矩阵', '/reference/dialect-matrix'],
            ['DDL 语法与类型映射', '/reference/ddl'],
            ['SQL 函数映射', '/reference/sql-functions'],
            ['类型处理器', '/reference/type-handler']
        ]),
        group('注解手册', [
            ['全量注解索引', '/reference/annotations-index'],
            ['表与视图注解', '/reference/annotations-model'],
            ['Mapper 接口注解', '/reference/annotations-mapper'],
            ['条件与排序', '/reference/conditions'],
            ['数据填充与校验', '/reference/validation']
        ]),
        group('配置与速查', [
            ['内置 @函数', '/reference/functions'],
            ['配置项总表', '/reference/config'],
            ['方言类清单', '/guide/database']
        ])
    ],
    '/expand/': [
        group('扩展能力', [
            ['扩展能力总览', '/expand/'],
            ['代码生成器', '/expand/generator'],
            ['TDengine 时序库', '/expand/tdengine'],
            ['IoTDB 表模型', '/expand/iotdb']
        ])
    ],
    '/question/': resourceSidebar(),
    '/change-log/': resourceSidebar(),
    '/users/': resourceSidebar(),
    '/ecology/': resourceSidebar(),
    '/resources/': resourceSidebar(),
    '/': [
        group('开始使用', [
            ['教程总览', '/tutorial/'],
            ['框架概览', '/guide/'],
            ['快速开始', '/guide/quick-start'],
            ['集成方式', '/guide/integration']
        ])
    ]
}

export default sidebar
