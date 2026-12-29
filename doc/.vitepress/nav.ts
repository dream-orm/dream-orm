import type {DefaultTheme} from 'vitepress'

const nav: DefaultTheme.NavItem[] = [
    {
        text: '指南',
        link: '/guide/',
        activeMatch: '^(?:/tutorial/|/guide/(?!scenarios|testing|comparison|exchange))'
    },
    {text: '核心与用法', link: '/usage/', activeMatch: '^/(core|usage)/'},
    {text: '插件治理', link: '/plugin/', activeMatch: '^/(plugin|observe)/'},
    {text: '参考', link: '/reference/', activeMatch: '^/reference/'},
    {
        text: '资源',
        link: '/resources/',
        activeMatch: '^/(resources|expand|question|change-log|users|ecology)/|^/guide/(scenarios|testing|comparison|exchange)'
    }
]

export default nav
