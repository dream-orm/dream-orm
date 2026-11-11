import {defineComponent, h} from 'vue'
import {useData} from 'vitepress'
import DefaultTheme from 'vitepress/theme'
import Home from './Home.vue'
import './style.css'

const Layout = defineComponent({
    name: 'DreamLayout',
    setup() {
        const {frontmatter} = useData()
        return () => frontmatter.value.layout === 'homepage'
            ? h(Home, {key: 'home'})
            : h(DefaultTheme.Layout, {key: 'docs'})
    }
})

export default {
    extends: DefaultTheme,
    Layout
}
