import {defineConfig} from 'vitepress'
import nav from './nav'
import sidebar from './sidebar'

const base = '/dream-orm/'

export default defineConfig({
    base,
    title: 'dream-orm',
    titleTemplate: ':title · dream-orm',
    description: '一个优雅、零依赖、高性能的 ORM 框架：写一次 MySQL 语法，运行期翻译成目标数据库 SQL。',
    lang: 'zh-CN',
    head: [
        ['meta', {name: 'author', content: 'moxa'}],
        ['meta', {name: 'keywords', content: 'dream-orm, ORM, SQL 方言翻译, Java, MyBatis, 链式查询, 多租户'}],
        ['meta', {name: 'theme-color', content: '#4f46e5'}],
        ['meta', {property: 'og:title', content: 'dream-orm · 写一次 SQL，跑遍所有数据库'}],
        ['meta', {property: 'og:description', content: '零第三方依赖的 Java 持久层框架，内置 SQL 方言翻译与插件化治理。'}],
        ['link', {rel: 'icon', type: 'image/x-icon', href: base + 'favicon.ico'}],
        ['link', {rel: 'preconnect', href: 'https://fonts.googleapis.com'}],
        ['link', {rel: 'preconnect', href: 'https://fonts.gstatic.com', crossorigin: ''}],
        ['link', {rel: 'stylesheet', href: 'https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700;800&family=JetBrains+Mono:wght@400;500;600&display=swap'}]
    ],
    lastUpdated: true,
    cleanUrls: false,
    themeConfig: {
        logo: '/logo.png',
        siteTitle: 'dream-orm',
        nav,
        sidebar,
        search: {
            provider: 'local',
            options: {
                translations: {
                    button: {buttonText: '搜索文档', buttonAriaLabel: '搜索文档'},
                    modal: {
                        noResultsText: '没有找到结果',
                        resetButtonTitle: '清除搜索',
                        footer: {selectText: '选择', navigateText: '切换', closeText: '关闭'}
                    }
                }
            }
        },
        outline: {level: [2, 3], label: '本页目录'},
        editLink: {
            pattern: 'https://github.com/dream-orm/dream-orm/edit/master/doc/:path',
            text: '在 GitHub 上编辑此页'
        },
        lastUpdated: {text: '最后更新于', formatOptions: {dateStyle: 'medium', timeStyle: 'short'}},
        docFooter: {prev: '上一篇', next: '下一篇'},
        darkModeSwitchLabel: '外观',
        lightModeSwitchTitle: '切换到浅色',
        darkModeSwitchTitle: '切换到深色',
        sidebarMenuLabel: '目录',
        returnToTopLabel: '回到顶部',
        footer: {
            message: '基于 dream-orm 1.4.3 源码编写 · Apache-2.0',
            copyright: '<a href="https://beian.miit.gov.cn/" target="_blank" rel="noopener">苏ICP备2023027543号</a>'
        },
        socialLinks: [
            {icon: 'github', link: 'https://github.com/dream-orm/dream-orm'},
            {icon: 'gitee', link: 'https://gitee.com/moxiaoai/dream-orm'}
        ]
    },
    markdown: {
        lineNumbers: false,
        theme: 'github-dark',
        container: {
            tipLabel: '提示',
            warningLabel: '注意',
            dangerLabel: '警告',
            infoLabel: '说明',
            detailsLabel: '详情'
        }
    }
})
