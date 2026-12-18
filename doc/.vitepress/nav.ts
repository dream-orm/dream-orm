import type {DefaultTheme} from 'vitepress'

const nav: DefaultTheme.NavItem[] = [
    {text: '指南', link: '/guide/', activeMatch: '^/guide/'},
    {text: '核心概念', link: '/core/table-view', activeMatch: '^/core/'},
    {text: '操作方式', link: '/usage/mapper', activeMatch: '^/usage/'},
    {text: '插件与治理', link: '/plugin/', activeMatch: '^/(plugin|observe)/'},
    {text: '参考手册', link: '/reference/sql-compatibility', activeMatch: '^/reference/'},
    {
        text: '更多',
        items: [
            {text: '扩展能力', link: '/expand/generator'},
            {text: '最佳实践与排错', link: '/question/'},
            {text: '升级日志', link: '/change-log/'},
            {text: '功能对比', link: '/guide/comparison'},
            {text: '性能与压测', link: '/guide/benchmark'},
            {text: '组合场景', link: '/guide/scenarios'},
            {text: '测试指南', link: '/guide/testing'},
            {text: '用户', link: '/users/'},
            {text: '交流群', link: '/guide/exchange'},
            {text: '生态', link: '/ecology/'}
        ]
    }
]

export default nav
