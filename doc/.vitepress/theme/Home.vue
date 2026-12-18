<script setup lang="ts">
import {computed, ref} from 'vue'
import {useData, withBase} from 'vitepress'

const {isDark} = useData()
const link = (path: string) => withBase(path)
const toggleDark = () => {
    isDark.value = !isDark.value
}

const REPO = 'https://github.com/dream-orm/dream-orm'

/* ---------- 轻量语法高亮 ---------- */
const TOKEN = /(--[^\n]*|\/\*[\s\S]*?\*\/|"(?:[^"\\]|\\.)*"|'(?:[^'\\]|\\.)*'|@[A-Za-z_][A-Za-z0-9_]*|\b(?:select|from|where|limit|offset|as|like|concat|group_concat|ifnull|string_agg|coalesce|insert|into|values|update|set|delete|order|by|group|having|join|on|and|or|not|null|public|private|protected|class|interface|return|new|import|static|void|int|long|extends|implements|list|map|integer|string|object|boolean|double)\b|\b\d+\b)/gi

const escapeHtml = (s: string) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;')

function hl(code: string): string {
    const re = new RegExp(TOKEN.source, 'gi')
    let out = ''
    let last = 0
    for (const m of code.matchAll(re)) {
        const i = m.index ?? 0
        const t = m[0]
        out += escapeHtml(code.slice(last, i))
        let cls = 'c-kw'
        if (t.startsWith('--') || t.startsWith('/*')) cls = 'c-com'
        else if (t.startsWith('"') || t.startsWith("'")) cls = 'c-str'
        else if (t.startsWith('@')) cls = 'c-ann'
        else if (/^\d+$/.test(t)) cls = 'c-num'
        out += `<span class="${cls}">${escapeHtml(t)}</span>`
        last = i + t.length
    }
    return out + escapeHtml(code.slice(last))
}

/* ---------- SQL 翻译演示 ---------- */
const sqlSource = `-- 你写的：一律 MySQL 语法
select group_concat(name) as names, ifnull(age, 0)
from \`account\`
where \`name\` like concat('%', ?, '%')
limit 0, 10`

const sqlTarget = `-- 实际执行：PostgreSQL 方言
SELECT STRING_AGG(name, ','), COALESCE(age, 0)
FROM "account"
WHERE "name" LIKE CONCAT('%', ?, '%')
LIMIT 10 OFFSET 0`

/* ---------- 四种操作方式 ---------- */
type Way = { key: string; label: string; desc: string; file: string; code: string }
const ways: Way[] = [
    {
        key: 'mapper', label: 'Mapper 接口', desc: '最贴近 MyBatis，SQL 写在注解里',
        file: 'AccountMapper.java',
        code: `// ① Mapper 接口 · SQL 写在 @Sql 注解里
@Mapper
public interface AccountMapper {
    @Sql("select @*() from account where id=@?(id)")
    AccountView selectById(@Param("id") Integer id);

    @Sql("delete from account where id in (@foreach(ids))")
    int deleteByIds(@Param("ids") List<Integer> ids);
}`
    },
    {
        key: 'template', label: '模板操作', desc: '不写 SQL，由注解推导全部语句',
        file: 'AccountService.java',
        code: `// ② 模板操作 · 条件对象 + 主键自动推导
@Autowired private TemplateMapper templateMapper;

AccountView one = templateMapper.selectById(AccountView.class, 1);

Page<AccountView> page = templateMapper.selectPage(
        AccountView.class, new AccountCondition(), new Page<>(1, 10));

List<AccountView> list = templateMapper.selectList(AccountView.class, condition);`
    },
    {
        key: 'flex', label: '链式操作', desc: '编译期生成字段定义，类型安全',
        file: 'AccountQuery.java',
        code: `// ③ 链式操作 · 定义类由 @EnableFlexAPT 编译期生成
import static com.dream.flex.def.FunctionDef.*;
import static com.dream.helloworld.h2.def.AccountDef.account;

@Autowired private FlexMapper flexMapper;

QueryDef query = select(account.id, account.name)
        .from(account)
        .where(account.id.eq(1));

List<AccountView> list = flexMapper.selectList(query, AccountView.class);`
    },
    {
        key: 'jdbc', label: '原始 SQL', desc: '绕过翻译链路，SQL 原样下发',
        file: 'AccountJdbc.java',
        code: `// ④ 不翻译的原生 SQL · JdbcMapper
@Autowired private JdbcMapper jdbcMapper;

List<AccountView> list = jdbcMapper.queryForList(
        "select * from account where age > ?", AccountView.class, 18);

int rows = jdbcMapper.execute(
        "update account set name = ? where id = ?", "moxa", 1);`
    }
]
const activeWay = ref(0)
const currentWay = computed(() => ways[activeWay.value])
const codeHtml = computed(() => hl(currentWay.value.code))

/* ---------- 复制 ---------- */
const copied = ref('')
const copy = async (text: string, key: string) => {
    try {
        await navigator.clipboard.writeText(text)
        copied.value = key
        setTimeout(() => (copied.value = ''), 1800)
    } catch {
        copied.value = ''
    }
}

const dependency = `<dependency>
    <groupId>io.github.dream-orm</groupId>
    <artifactId>dream-orm-spring-boot-starter</artifactId>
    <version>1.5.0</version>
</dependency>`

/* ---------- 展示数据 ---------- */
const stats = [
    {num: '0', unit: '', label: '第三方依赖', sub: '核心模块零依赖'},
    {num: '4', unit: '', label: '种操作方式', sub: 'Mapper / 模板 / 链式 / 原生'},
    {num: '11', unit: '', label: '种数据库方言', sub: '含 Oracle / 达梦 / ClickHouse / 时序库'},
    {num: '6', unit: '', label: '个治理插件', sub: '作用于 SQL 抽象树'},
    {num: '15', unit: '', label: '个内置条件', sub: '注解即生成 where 条件'}
]

const features = [
    {
        title: 'SQL 方言翻译',
        desc: 'SQL 一律按 MySQL 语法书写，运行期由抽象树翻译成目标库语句。不是字符串替换，group_concat、ifnull、limit 都能正确改写。',
        icon: 'M4 7h16M4 12h10M4 17h13M17 12l3 3-3 3'
    },
    {
        title: '零第三方依赖',
        desc: '核心模块不引入任何第三方 jar，SQL 解析、会话、结果映射、缓存全部自研，装配与调优空间完全可控。',
        icon: 'M12 3l8 4.5v9L12 21l-8-4.5v-9L12 3zM12 12l8-4.5M12 12v9M12 12L4 7.5'
    },
    {
        title: '四种写法自由选',
        desc: 'Mapper 接口、模板操作、链式操作、不翻译的原始 SQL 共用同一套内核，可以混着用，也可以按团队习惯固定一种。',
        icon: 'M4 6h7v5H4zM13 6h7v5h-7zM4 13h7v5H4zM13 13h7v5h-7z'
    },
    {
        title: '插件化治理',
        desc: '多租户、数据权限、逻辑删除、乐观锁、动态表名以 Inject 方式改写抽象树，手写 @Sql 同样生效。',
        icon: 'M12 3v4M12 17v4M3 12h4M17 12h4M12 8a4 4 0 100 8 4 4 0 000-8z'
    },
    {
        title: '按表隔离的缓存',
        desc: 'MemoryCache 以表名建立索引，写操作只清理与本次操作相关的表缓存，而不是全量失效。',
        icon: 'M4 7c0-1.7 3.6-3 8-3s8 1.3 8 3-3.6 3-8 3-8-1.3-8-3zM4 7v5c0 1.7 3.6 3 8 3s8-1.3 8-3V7M4 12v5c0 1.7 3.6 3 8 3s8-1.3 8-3v-5'
    },
    {
        title: '编译期 APT',
        desc: '@EnableFlexAPT 在编译期为 @Table 生成字段定义类，链式调用拿到的是真实字段，不靠字符串猜列名。',
        icon: 'M8 4L3 12l5 8M16 4l5 8-5 8M14 4l-4 16'
    }
]

const pipeline = [
    {n: '01', title: '编译 SQL', code: 'CompileFactory', desc: '解析 @Sql / @Provider / 模板注解与 @? @foreach 等 @函数，得到 MethodInfo'},
    {n: '02', title: '注入插件', code: 'InjectFactory', desc: '多租户、数据权限、逻辑删除、分页依次改写抽象树'},
    {n: '03', title: '方言翻译', code: 'DialectFactory → ToSQL', desc: '把 MySQL 语法的抽象树渲染成目标数据库 SQL + 参数'},
    {n: '04', title: '前置监听', code: 'Listener.before', desc: 'DebugListener 打印最终 SQL；ActionExecutor 执行 InitAction 与 COUNT'},
    {n: '05', title: '执行与映射', code: 'StatementHandler', desc: '预编译执行，ResultSetHandler 把结果集映射为 Bean / Map / 基础类型'},
    {n: '06', title: '后置监听', code: 'Listener.afterReturn', desc: '审计、缓存回填；非事务场景自动提交，异常走 exception'}
]

const steps = [
    {
        n: '01', title: '引入依赖', desc: '一个 starter 即包含全部核心模块，无需逐个添加。',
        code: 'io.github.dream-orm\ndream-orm-spring-boot-starter · 1.5.0'
    },
    {
        n: '02', title: '配置扫描包', desc: '告诉框架实体类与 Mapper 接口在哪，顺手打开 SQL 日志。',
        code: 'dream:\n  tablePackages: [com.example.demo]\n  mapperPackages: [com.example.demo]\n  listeners: [com.dream.drive.listener.DebugListener]'
    },
    {
        n: '03', title: '定义实体，直接开写', desc: '@Table 描述表，@View 描述本次需要的字段，剩下的交给框架。',
        code: '@Table("account") class Account { @Id @Column("id") Integer id; }\n@View(Account.class) class AccountView { Integer id; String name; }'
    }
]
</script>

<template>
    <div class="home-root">
        <!-- ============ Header ============ -->
        <header class="site-header">
            <div class="header-inner home-container">
                <a class="brand" :href="link('/')">
                    <img :src="link('/logo.png')" alt="dream-orm logo"/>
                    <span class="brand-name">dream-orm</span>
                    <span class="brand-ver">v1.5.0</span>
                </a>
                <nav class="header-nav">
                    <a :href="link('/guide/')">指南</a>
                    <a :href="link('/core/table-view')">核心概念</a>
                    <a :href="link('/usage/mapper')">操作方式</a>
                    <a :href="link('/plugin/')">插件治理</a>
                    <a :href="link('/reference/annotations-model')">参考手册</a>
                    <a :href="link('/question/')">常见问题</a>
                </nav>
                <div class="header-actions">
                    <a class="icon-btn" :href="REPO" target="_blank" rel="noopener" aria-label="GitHub">
                        <svg viewBox="0 0 24 24" width="19" height="19" fill="currentColor">
                            <path d="M12 .5a11.5 11.5 0 00-3.64 22.41c.58.1.79-.25.79-.56v-2c-3.2.7-3.88-1.37-3.88-1.37-.53-1.34-1.29-1.7-1.29-1.7-1.05-.72.08-.7.08-.7 1.16.08 1.78 1.2 1.78 1.2 1.03 1.77 2.7 1.26 3.36.96.1-.75.4-1.26.73-1.55-2.55-.29-5.24-1.28-5.24-5.7 0-1.26.45-2.29 1.19-3.1-.12-.29-.52-1.46.11-3.05 0 0 .97-.31 3.18 1.18a11 11 0 015.8 0c2.2-1.49 3.17-1.18 3.17-1.18.63 1.59.23 2.76.12 3.05.74.81 1.18 1.84 1.18 3.1 0 4.43-2.69 5.4-5.25 5.69.41.36.78 1.06.78 2.14v3.17c0 .31.21.67.8.56A11.5 11.5 0 0012 .5z"/>
                        </svg>
                    </a>
                    <button class="icon-btn" @click="toggleDark" :aria-label="isDark ? '切换到浅色' : '切换到深色'">
                        <svg v-if="!isDark" viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round">
                            <path d="M21 12.8A8.5 8.5 0 1111.2 3a6.6 6.6 0 009.8 9.8z"/>
                        </svg>
                        <svg v-else viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round">
                            <circle cx="12" cy="12" r="4"/>
                            <path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/>
                        </svg>
                    </button>
                    <a class="header-cta" :href="link('/guide/quick-start')">快速开始</a>
                </div>
            </div>
        </header>

        <main>
            <!-- ============ Hero ============ -->
            <section class="hero">
                <div class="hero-grid"></div>
                <div class="glow glow-a"></div>
                <div class="glow glow-b"></div>
                <div class="hero-inner home-container">
                    <div class="hero-badge">
                        <span class="pulse-dot"></span>
                        v1.5.0 已发布
                        <span class="badge-sep"></span>
                        Apache-2.0 · 零第三方依赖
                    </div>
                    <h1 class="hero-title">
                        写一次 <span class="grad-text">MySQL 语法</span><br/>
                        跑遍所有数据库
                    </h1>
                    <p class="hero-lede">
                        dream-orm 是一个零第三方依赖的 Java 持久层框架。它把 SQL 解析、方言翻译与插件化治理全部做进内核：
                        你只写一种 SQL，运行期由抽象树改写成目标数据库语句，手写 SQL 也能享受多租户、逻辑删除与分页。
                    </p>
                    <div class="hero-actions">
                        <a class="btn btn-primary" :href="link('/guide/quick-start')">
                            快速开始
                            <svg viewBox="0 0 20 20" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                                <path d="M4 10h12M11 5l5 5-5 5"/>
                            </svg>
                        </a>
                        <a class="btn btn-ghost" :href="REPO" target="_blank" rel="noopener">查看源码</a>
                    </div>
                    <div class="install-card">
                        <div class="install-head">
                            <span class="install-tag">MAVEN</span>
                            <button class="copy-btn" @click="copy(dependency, 'dep')">{{ copied === 'dep' ? '✓ 已复制' : '复制' }}</button>
                        </div>
                        <pre v-html="hl(dependency)"></pre>
                    </div>
                    <div class="hero-meta">
                        <span>JDK 8+</span><i></i>
                        <span>Spring Boot 2.x / 3.x</span><i></i>
                        <span>Solon 3.x</span><i></i>
                        <span>MySQL / PG / Oracle / 达梦 / ClickHouse / TDengine</span>
                    </div>
                </div>
            </section>

            <!-- ============ SQL 翻译演示 ============ -->
            <section class="translate-section">
                <div class="home-container">
                    <div class="section-head">
                        <div class="home-eyebrow">DIALECT TRANSLATION</div>
                        <h2 class="home-section-title">同一条 SQL，两种数据库</h2>
                        <p class="home-section-desc">
                            翻译发生在语句级抽象树上，不是字符串替换。函数名、类型、分页写法、标识符引号都会被重新渲染，
                            所以 <code>@Sql</code> 里手写的 SQL 与链式生成的 SQL 走的是同一条链路。
                        </p>
                    </div>
                    <div class="translate-card">
                        <div class="code-pane">
                            <div class="pane-head">
                                <span class="pane-dot pd-1"></span><span class="pane-dot pd-2"></span><span class="pane-dot pd-3"></span>
                                <span class="pane-title">你写的 SQL</span>
                                <span class="pane-tag">MySQL 语法</span>
                            </div>
                            <pre v-html="hl(sqlSource)"></pre>
                        </div>
                        <div class="translate-arrow">
                            <div class="arrow-circle">
                                <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                                    <path d="M4 12h15M13 6l6 6-6 6"/>
                                </svg>
                            </div>
                            <span>ToPostgreSQL</span>
                        </div>
                        <div class="code-pane pane-target">
                            <div class="pane-head">
                                <span class="pane-dot pd-1"></span><span class="pane-dot pd-2"></span><span class="pane-dot pd-3"></span>
                                <span class="pane-title">最终执行的 SQL</span>
                                <span class="pane-tag tag-cyan">PostgreSQL</span>
                            </div>
                            <pre v-html="hl(sqlTarget)"></pre>
                        </div>
                    </div>
                    <div class="translate-legend">
                        <span><code>group_concat</code> → <code>STRING_AGG</code></span>
                        <span><code>ifnull</code> → <code>COALESCE</code></span>
                        <span><code>limit 0,10</code> → <code>LIMIT 10 OFFSET 0</code></span>
                        <span><code>`col`</code> → <code>"col"</code></span>
                    </div>
                </div>
            </section>

            <!-- ============ 数字 ============ -->
            <section class="stats-section">
                <div class="stats-row home-container">
                    <div class="stat" v-for="s in stats" :key="s.label">
                        <div class="stat-num">{{ s.num }}<span>{{ s.unit }}</span></div>
                        <div class="stat-label">{{ s.label }}</div>
                        <div class="stat-sub">{{ s.sub }}</div>
                    </div>
                </div>
            </section>

            <!-- ============ 特性 ============ -->
            <section class="features-section">
                <div class="home-container">
                    <div class="section-head center">
                        <div class="home-eyebrow">WHY DREAM-ORM</div>
                        <h2 class="home-section-title">把复杂留在框架里</h2>
                        <p class="home-section-desc">从 SQL 解析到治理能力，全部围绕一棵抽象树展开，所以功能之间不会互相打架。</p>
                    </div>
                    <div class="feature-grid">
                        <article class="feature-card" v-for="f in features" :key="f.title">
                            <div class="feature-icon">
                                <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
                                    <path :d="f.icon"/>
                                </svg>
                            </div>
                            <h3>{{ f.title }}</h3>
                            <p>{{ f.desc }}</p>
                        </article>
                    </div>
                </div>
            </section>

            <!-- ============ 四种写法 ============ -->
            <section class="ways-section">
                <div class="home-container">
                    <div class="section-head">
                        <div class="home-eyebrow">FOUR WAYS TO QUERY</div>
                        <h2 class="home-section-title">习惯哪种写法，就用哪种</h2>
                        <p class="home-section-desc">四种入口共用同一套会话、插件与翻译链路，可以按需混用。</p>
                    </div>
                    <div class="ways-shell">
                        <div class="ways-tabs">
                            <button
                                    v-for="(w, i) in ways" :key="w.key"
                                    :class="['way-tab', {active: activeWay === i}]"
                                    @click="activeWay = i">
                                <span class="way-tab-index">0{{ i + 1 }}</span>
                                <span class="way-tab-label">{{ w.label }}</span>
                            </button>
                        </div>
                        <div class="ways-body">
                            <div class="ways-info">
                                <h3>{{ currentWay.label }}</h3>
                                <p>{{ currentWay.desc }}</p>
                                <a :href="link('/usage/' + (currentWay.key === 'jdbc' ? 'jdbc' : currentWay.key === 'flex' ? 'flex' : currentWay.key === 'template' ? 'template' : 'mapper'))">
                                    阅读完整文档 →
                                </a>
                            </div>
                            <div class="ways-code">
                                <div class="ways-code-head">
                                    <span>{{ currentWay.file }}</span>
                                    <button class="copy-btn" @click="copy(currentWay.code, 'way')">{{ copied === 'way' ? '✓ 已复制' : '复制' }}</button>
                                </div>
                                <pre v-html="codeHtml"></pre>
                            </div>
                        </div>
                    </div>
                </div>
            </section>

            <!-- ============ 执行链路 ============ -->
            <section class="pipeline-section">
                <div class="home-container">
                    <div class="section-head">
                        <div class="home-eyebrow">HOW A SQL RUNS</div>
                        <h2 class="home-section-title">一条 SQL 的完整旅程</h2>
                        <p class="home-section-desc">
                            插件注入发生在翻译之前，翻译结果即为最终 SQL —— 这正是「手写 SQL 也能被治理」和「DebugListener 能打印最终语句」的原因。
                        </p>
                    </div>
                    <div class="pipeline-grid">
                        <div class="pipe-step" v-for="(p, i) in pipeline" :key="p.n">
                            <div class="pipe-top">
                                <span class="pipe-num">{{ p.n }}</span>
                                <span class="pipe-line" v-if="i < pipeline.length - 1"></span>
                            </div>
                            <h3>{{ p.title }}</h3>
                            <code>{{ p.code }}</code>
                            <p>{{ p.desc }}</p>
                        </div>
                    </div>
                    <div class="pipeline-note">
                        完整执行器链：<code>ActionExecutor → ListenerExecutor → CacheExecutor → SessionCacheExecutor → JdbcExecutor</code>；
                        其中 <code>ResultSetHandler</code> 只对查询生效。
                    </div>
                </div>
            </section>

            <!-- ============ 快速开始 ============ -->
            <section class="start-section">
                <div class="home-container">
                    <div class="section-head center">
                        <div class="home-eyebrow">GET STARTED</div>
                        <h2 class="home-section-title">三步跑通第一个查询</h2>
                        <p class="home-section-desc">基于 Spring Boot；Solon 与无容器场景见集成方式文档。</p>
                    </div>
                    <div class="start-grid">
                        <div class="start-card" v-for="s in steps" :key="s.n">
                            <span class="start-num">{{ s.n }}</span>
                            <h3>{{ s.title }}</h3>
                            <p>{{ s.desc }}</p>
                            <pre>{{ s.code }}</pre>
                        </div>
                    </div>
                    <div class="start-action">
                        <a class="btn btn-primary" :href="link('/guide/quick-start')">
                            查看完整快速开始
                            <svg viewBox="0 0 20 20" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                                <path d="M4 10h12M11 5l5 5-5 5"/>
                            </svg>
                        </a>
                    </div>
                </div>
            </section>

            <!-- ============ CTA ============ -->
            <section class="cta-section">
                <div class="cta-card home-container">
                    <div class="cta-glow"></div>
                    <div class="cta-content">
                        <h2>从一条 SQL 开始</h2>
                        <p>文档按 1.5.0 源码整理，示例可在 <code>dream-orm-tests</code> 中查看对应实现。</p>
                    </div>
                    <div class="cta-buttons">
                        <a class="btn btn-white" :href="link('/guide/')">阅读文档</a>
                        <a class="btn btn-outline-white" :href="link('/reference/config')">配置项速查</a>
                    </div>
                </div>
            </section>
        </main>

        <!-- ============ Footer ============ -->
        <footer class="site-footer">
            <div class="footer-inner home-container">
                <div class="footer-brand">
                    <img :src="link('/logo.png')" alt="logo"/>
                    <div>
                        <strong>dream-orm</strong>
                        <span>一个优雅、零依赖、高性能的 ORM 框架</span>
                    </div>
                </div>
                <div class="footer-links">
                    <a :href="link('/guide/')">文档</a>
                    <a :href="link('/change-log/')">升级日志</a>
                    <a :href="link('/question/')">常见问题</a>
                    <a :href="link('/users/')">用户</a>
                    <a :href="link('/guide/exchange')">交流群</a>
                    <a :href="REPO" target="_blank" rel="noopener">GitHub</a>
                </div>
            </div>
            <div class="footer-bottom home-container">
                <span>基于 dream-orm 1.5.0 源码编写 · Apache-2.0</span>
                <a href="https://beian.miit.gov.cn/" target="_blank" rel="noopener">苏ICP备2023027543号</a>
            </div>
        </footer>
    </div>
</template>

<style scoped>
.home-root {
    background: var(--home-bg);
    color: var(--home-text);
    min-height: 100vh;
    font-family: 'Inter', -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Microsoft YaHei', sans-serif;
    -webkit-font-smoothing: antialiased;
    overflow-x: hidden;
}

a {
    text-decoration: none;
    color: inherit;
}

code, pre {
    font-family: 'JetBrains Mono', 'SFMono-Regular', Consolas, monospace;
}

.home-container {
    width: min(1180px, calc(100% - 48px));
}

/* ---------- Header ---------- */
.site-header {
    position: sticky;
    top: 0;
    z-index: 50;
    background: color-mix(in srgb, var(--home-bg) 82%, transparent);
    backdrop-filter: saturate(180%) blur(18px);
    -webkit-backdrop-filter: saturate(180%) blur(18px);
    border-bottom: 1px solid var(--home-border);
}

.header-inner {
    height: 68px;
    display: flex;
    align-items: center;
    gap: 32px;
}

.brand {
    display: inline-flex;
    align-items: center;
    gap: 10px;
    flex-shrink: 0;
}

.brand img {
    width: 32px;
    height: 32px;
    border-radius: 9px;
    object-fit: contain;
}

.brand-name {
    font-size: 1.06rem;
    font-weight: 800;
    letter-spacing: -.03em;
}

.brand-ver {
    font-size: .68rem;
    font-weight: 700;
    color: var(--brand-1);
    background: color-mix(in srgb, var(--brand-1) 10%, transparent);
    border: 1px solid color-mix(in srgb, var(--brand-1) 20%, transparent);
    padding: 2px 7px;
    border-radius: 20px;
}

.header-nav {
    display: flex;
    align-items: center;
    gap: 26px;
    margin-right: auto;
}

.header-nav a {
    font-size: .88rem;
    font-weight: 550;
    color: var(--home-muted);
    transition: color .18s;
    white-space: nowrap;
}

.header-nav a:hover {
    color: var(--brand-1);
}

.header-actions {
    display: flex;
    align-items: center;
    gap: 8px;
}

.icon-btn {
    width: 34px;
    height: 34px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    border-radius: 9px;
    color: var(--home-muted);
    background: transparent;
    border: 1px solid transparent;
    cursor: pointer;
    transition: all .18s;
}

.icon-btn:hover {
    color: var(--brand-1);
    background: color-mix(in srgb, var(--brand-1) 8%, transparent);
    border-color: var(--home-border);
}

.header-cta {
    margin-left: 6px;
    padding: 8px 16px;
    border-radius: 9px;
    font-size: .85rem;
    font-weight: 650;
    color: #fff;
    background: var(--brand-1);
    box-shadow: 0 6px 18px -8px var(--brand-1);
    transition: transform .18s, box-shadow .18s;
}

.header-cta:hover {
    transform: translateY(-1px);
    box-shadow: 0 10px 22px -8px var(--brand-1);
}

/* ---------- Hero ---------- */
.hero {
    position: relative;
    padding: 92px 0 96px;
    overflow: hidden;
    border-bottom: 1px solid var(--home-border);
    background: linear-gradient(180deg, color-mix(in srgb, var(--brand-1) 3.5%, var(--home-bg)) 0%, var(--home-bg) 100%);
}

.hero-grid {
    position: absolute;
    inset: 0;
    background-image: linear-gradient(to right, color-mix(in srgb, var(--home-faint) 13%, transparent) 1px, transparent 1px),
    linear-gradient(to bottom, color-mix(in srgb, var(--home-faint) 13%, transparent) 1px, transparent 1px);
    background-size: 56px 56px;
    mask-image: radial-gradient(ellipse 80% 65% at 50% 20%, #000 0%, transparent 78%);
    -webkit-mask-image: radial-gradient(ellipse 80% 65% at 50% 20%, #000 0%, transparent 78%);
    pointer-events: none;
}

.glow {
    position: absolute;
    border-radius: 50%;
    filter: blur(100px);
    pointer-events: none;
    opacity: .5;
}

.glow-a {
    width: 520px;
    height: 420px;
    top: -190px;
    left: 8%;
    background: radial-gradient(circle, rgba(99, 102, 241, .38), transparent 70%);
}

.glow-b {
    width: 460px;
    height: 380px;
    top: -130px;
    right: 4%;
    background: radial-gradient(circle, rgba(6, 182, 212, .30), transparent 70%);
}

.hero-inner {
    position: relative;
    text-align: center;
    z-index: 1;
}

.hero-badge {
    display: inline-flex;
    align-items: center;
    gap: 9px;
    font-size: .79rem;
    font-weight: 600;
    color: var(--home-muted);
    border: 1px solid var(--home-border-strong);
    background: var(--home-panel);
    border-radius: 100px;
    padding: 7px 16px 7px 12px;
    box-shadow: var(--home-shadow-sm);
    margin-bottom: 30px;
}

.pulse-dot {
    width: 7px;
    height: 7px;
    border-radius: 50%;
    background: #10b981;
    box-shadow: 0 0 0 4px rgba(16, 185, 129, .16);
}

.badge-sep {
    width: 1px;
    height: 13px;
    background: var(--home-border-strong);
}

.hero-title {
    font-size: clamp(2.6rem, 6vw, 4.5rem);
    font-weight: 800;
    letter-spacing: -.055em;
    line-height: 1.12;
    margin: 0 0 24px;
}

.hero-lede {
    max-width: 760px;
    margin: 0 auto;
    font-size: 1.06rem;
    line-height: 1.85;
    color: var(--home-muted);
}

.hero-actions {
    display: flex;
    justify-content: center;
    gap: 12px;
    margin: 36px 0 40px;
    flex-wrap: wrap;
}

.btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 9px;
    padding: 12px 24px;
    border-radius: 11px;
    font-size: .93rem;
    font-weight: 650;
    transition: transform .18s, box-shadow .18s, background .18s, border-color .18s;
    border: 1px solid transparent;
    cursor: pointer;
}

.btn:hover {
    transform: translateY(-2px);
}

.btn-primary {
    color: #fff;
    background: linear-gradient(100deg, #4f46e5, #6d5ce7);
    box-shadow: 0 12px 28px -12px rgba(79, 70, 229, .85);
}

.btn-primary:hover {
    box-shadow: 0 18px 34px -12px rgba(79, 70, 229, .9);
}

.btn-ghost {
    color: var(--home-text);
    background: var(--home-panel);
    border-color: var(--home-border-strong);
    box-shadow: var(--home-shadow-sm);
}

.btn-ghost:hover {
    border-color: var(--brand-1);
    color: var(--brand-1);
}

.install-card {
    max-width: 560px;
    margin: 0 auto;
    text-align: left;
    background: var(--home-code-bg);
    border: 1px solid rgba(255, 255, 255, .09);
    border-radius: 14px;
    overflow: hidden;
    box-shadow: 0 24px 55px -28px rgba(10, 14, 40, .9);
}

.install-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 10px 14px;
    border-bottom: 1px solid rgba(255, 255, 255, .08);
}

.install-tag {
    font-size: .68rem;
    font-weight: 700;
    letter-spacing: .14em;
    color: #a5b4fc;
}

.copy-btn {
    font-size: .74rem;
    font-weight: 600;
    color: #b9c2dc;
    background: rgba(255, 255, 255, .07);
    border: 1px solid rgba(255, 255, 255, .10);
    border-radius: 7px;
    padding: 4px 10px;
    cursor: pointer;
    transition: all .18s;
    font-family: inherit;
}

.copy-btn:hover {
    color: #fff;
    background: rgba(255, 255, 255, .14);
}

.install-card pre {
    margin: 0;
    padding: 16px 18px 18px;
    font-size: .8rem;
    line-height: 1.75;
    color: var(--home-code-text);
    overflow-x: auto;
}

.hero-meta {
    display: flex;
    align-items: center;
    justify-content: center;
    flex-wrap: wrap;
    gap: 12px;
    margin-top: 26px;
    font-size: .78rem;
    color: var(--home-faint);
}

.hero-meta i {
    width: 3px;
    height: 3px;
    border-radius: 50%;
    background: var(--home-border-strong);
}

/* ---------- 通用 section ---------- */
.section-head {
    margin-bottom: 40px;
}

.section-head.center {
    text-align: center;
}

.section-head.center .home-eyebrow {
    justify-content: center;
}

.section-head.center .home-section-desc {
    margin: 0 auto;
}

.section-head code,
.pipeline-note code,
.start-card code {
    font-size: .82em;
    padding: .12em .4em;
    border-radius: 5px;
    background: color-mix(in srgb, var(--brand-1) 9%, transparent);
    color: var(--brand-1);
}

/* ---------- SQL 翻译 ---------- */
.translate-section {
    padding: 88px 0 76px;
}

.translate-card {
    display: grid;
    grid-template-columns: 1fr 116px 1fr;
    align-items: stretch;
    gap: 0;
    background: var(--home-panel);
    border: 1px solid var(--home-border);
    border-radius: 18px;
    padding: 14px;
    box-shadow: var(--home-shadow);
}

.code-pane {
    background: var(--home-code-bg);
    border-radius: 12px;
    overflow: hidden;
    border: 1px solid rgba(255, 255, 255, .07);
    display: flex;
    flex-direction: column;
}

.pane-target {
    background: linear-gradient(155deg, #141a35, #0d1226);
    border-color: rgba(103, 232, 249, .20);
}

.pane-head {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 12px 14px;
    border-bottom: 1px solid rgba(255, 255, 255, .07);
}

.pane-dot {
    width: 8px;
    height: 8px;
    border-radius: 50%;
    flex-shrink: 0;
}

.pd-1 { background: #fb7185; }
.pd-2 { background: #fbbf24; }
.pd-3 { background: #34d399; }

.pane-title {
    margin-left: 8px;
    font-size: .75rem;
    font-weight: 600;
    color: #98a3c2;
}

.pane-tag {
    margin-left: auto;
    font-size: .68rem;
    font-weight: 700;
    color: #c7d2fe;
    background: rgba(129, 140, 248, .15);
    border-radius: 20px;
    padding: 3px 9px;
}

.tag-cyan {
    color: #a5f3fc;
    background: rgba(34, 211, 238, .14);
}

.code-pane pre {
    margin: 0;
    padding: 20px 20px 26px;
    flex: 1;
    font-size: .79rem;
    line-height: 1.9;
    color: var(--home-code-text);
    overflow-x: auto;
    white-space: pre;
}

.translate-arrow {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 10px;
    color: var(--home-faint);
    font-size: .7rem;
    font-weight: 600;
}

.arrow-circle {
    width: 46px;
    height: 46px;
    display: grid;
    place-items: center;
    border-radius: 50%;
    color: #fff;
    background: var(--brand-grad);
    box-shadow: 0 10px 26px -10px rgba(99, 102, 241, .8);
}

.translate-legend {
    display: flex;
    flex-wrap: wrap;
    justify-content: center;
    gap: 10px 26px;
    margin-top: 22px;
    font-size: .8rem;
    color: var(--home-muted);
}

.translate-legend code {
    font-size: .78rem;
    color: var(--brand-1);
}

/* 代码高亮 token */
:deep(.c-kw) { color: #c4b5fd; font-weight: 600; }
:deep(.c-str) { color: #86efac; }
:deep(.c-com) { color: #6b779c; font-style: italic; }
:deep(.c-ann) { color: #f0abfc; }
:deep(.c-num) { color: #fdba74; }

/* ---------- 数字 ---------- */
.stats-section {
    padding: 0 0 88px;
}

.stats-row {
    display: grid;
    grid-template-columns: repeat(5, 1fr);
    border: 1px solid var(--home-border);
    border-radius: 16px;
    background: var(--home-soft);
    overflow: hidden;
}

.stat {
    padding: 26px 20px;
    text-align: center;
    border-right: 1px solid var(--home-border);
}

.stat:last-child {
    border-right: none;
}

.stat-num {
    font-size: 2.3rem;
    font-weight: 800;
    letter-spacing: -.05em;
    line-height: 1;
    background: var(--brand-grad);
    -webkit-background-clip: text;
    background-clip: text;
    -webkit-text-fill-color: transparent;
}

.stat-num span {
    font-size: 1.1rem;
}

.stat-label {
    margin-top: 10px;
    font-size: .88rem;
    font-weight: 650;
    color: var(--home-text);
}

.stat-sub {
    margin-top: 4px;
    font-size: .74rem;
    color: var(--home-faint);
}

/* ---------- 特性 ---------- */
.features-section {
    padding: 84px 0;
    background: var(--home-soft);
    border-top: 1px solid var(--home-border);
    border-bottom: 1px solid var(--home-border);
}

.feature-grid {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 18px;
}

.feature-card {
    background: var(--home-panel);
    border: 1px solid var(--home-border);
    border-radius: 16px;
    padding: 28px 26px 30px;
    transition: transform .22s, box-shadow .22s, border-color .22s;
}

.feature-card:hover {
    transform: translateY(-4px);
    box-shadow: var(--home-shadow);
    border-color: color-mix(in srgb, var(--brand-1) 35%, var(--home-border));
}

.feature-icon {
    width: 46px;
    height: 46px;
    display: grid;
    place-items: center;
    border-radius: 12px;
    color: var(--brand-1);
    background: color-mix(in srgb, var(--brand-1) 10%, transparent);
    border: 1px solid color-mix(in srgb, var(--brand-1) 16%, transparent);
    margin-bottom: 20px;
}

.feature-card h3 {
    font-size: 1.08rem;
    font-weight: 700;
    margin: 0 0 10px;
    letter-spacing: -.02em;
}

.feature-card p {
    font-size: .88rem;
    line-height: 1.8;
    color: var(--home-muted);
    margin: 0;
}

/* ---------- 四种写法 ---------- */
.ways-section {
    padding: 88px 0;
}

.ways-shell {
    border: 1px solid var(--home-border);
    border-radius: 18px;
    overflow: hidden;
    background: var(--home-panel);
    box-shadow: var(--home-shadow);
}

.ways-tabs {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    border-bottom: 1px solid var(--home-border);
    background: var(--home-soft);
}

.way-tab {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 18px 20px;
    border: none;
    border-right: 1px solid var(--home-border);
    border-bottom: 2px solid transparent;
    background: transparent;
    color: var(--home-muted);
    font-family: inherit;
    font-size: .9rem;
    font-weight: 600;
    cursor: pointer;
    text-align: left;
    transition: all .18s;
}

.way-tab:last-child {
    border-right: none;
}

.way-tab:hover {
    color: var(--brand-1);
    background: color-mix(in srgb, var(--brand-1) 5%, transparent);
}

.way-tab.active {
    color: var(--brand-1);
    background: var(--home-panel);
    border-bottom-color: var(--brand-1);
}

.way-tab-index {
    font-size: .72rem;
    font-family: 'JetBrains Mono', monospace;
    opacity: .6;
}

.ways-body {
    display: grid;
    grid-template-columns: 260px 1fr;
    min-height: 340px;
}

.ways-info {
    padding: 32px 26px;
    border-right: 1px solid var(--home-border);
}

.ways-info h3 {
    font-size: 1.2rem;
    font-weight: 750;
    margin: 0 0 12px;
}

.ways-info p {
    font-size: .87rem;
    line-height: 1.8;
    color: var(--home-muted);
    margin: 0 0 22px;
}

.ways-info a {
    font-size: .84rem;
    font-weight: 650;
    color: var(--brand-1);
    border-bottom: 1px solid transparent;
}

.ways-info a:hover {
    border-bottom-color: currentColor;
}

.ways-code {
    background: var(--home-code-bg);
    display: flex;
    flex-direction: column;
    min-width: 0;
}

.ways-code-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 12px 18px;
    border-bottom: 1px solid rgba(255, 255, 255, .08);
    color: #98a3c2;
    font-size: .74rem;
    font-family: 'JetBrains Mono', monospace;
}

.ways-code pre {
    margin: 0;
    padding: 22px 24px;
    flex: 1;
    font-size: .79rem;
    line-height: 1.85;
    color: var(--home-code-text);
    overflow-x: auto;
    white-space: pre;
}

/* ---------- 执行链路 ---------- */
.pipeline-section {
    padding: 84px 0;
    background: var(--home-soft);
    border-top: 1px solid var(--home-border);
    border-bottom: 1px solid var(--home-border);
}

.pipeline-grid {
    display: grid;
    grid-template-columns: repeat(6, 1fr);
    gap: 12px;
}

.pipe-step {
    background: var(--home-panel);
    border: 1px solid var(--home-border);
    border-radius: 14px;
    padding: 20px 18px 22px;
    transition: border-color .2s;
}

.pipe-step:hover {
    border-color: color-mix(in srgb, var(--brand-1) 40%, var(--home-border));
}

.pipe-top {
    display: flex;
    align-items: center;
    margin-bottom: 16px;
}

.pipe-num {
    font-size: .72rem;
    font-weight: 800;
    font-family: 'JetBrains Mono', monospace;
    color: #fff;
    background: var(--brand-grad);
    border-radius: 7px;
    padding: 4px 8px;
}

.pipe-line {
    flex: 1;
    height: 1px;
    margin-left: 10px;
    background: linear-gradient(90deg, var(--home-border-strong), transparent);
}

.pipe-step h3 {
    font-size: .98rem;
    font-weight: 700;
    margin: 0 0 8px;
}

.pipe-step > code {
    display: block;
    font-size: .7rem;
    color: var(--brand-1);
    word-break: break-word;
    margin-bottom: 10px;
}

.pipe-step p {
    font-size: .79rem;
    line-height: 1.75;
    color: var(--home-muted);
    margin: 0;
}

.pipeline-note {
    margin-top: 22px;
    padding: 14px 18px;
    border-radius: 12px;
    border: 1px dashed var(--home-border-strong);
    background: var(--home-panel);
    font-size: .82rem;
    line-height: 1.9;
    color: var(--home-muted);
}

/* ---------- 快速开始 ---------- */
.start-section {
    padding: 88px 0;
}

.start-grid {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 18px;
}

.start-card {
    position: relative;
    border: 1px solid var(--home-border);
    border-radius: 16px;
    padding: 28px 24px 24px;
    background: var(--home-panel);
    overflow: hidden;
}

.start-num {
    position: absolute;
    top: 14px;
    right: 20px;
    font-size: 2.6rem;
    font-weight: 800;
    line-height: 1;
    color: color-mix(in srgb, var(--brand-1) 12%, transparent);
    letter-spacing: -.06em;
}

.start-card h3 {
    font-size: 1.05rem;
    font-weight: 700;
    margin: 0 0 8px;
}

.start-card p {
    font-size: .85rem;
    line-height: 1.75;
    color: var(--home-muted);
    margin: 0 0 20px;
    min-height: 48px;
}

.start-card pre {
    margin: 0;
    padding: 16px;
    border-radius: 10px;
    background: var(--home-code-bg);
    color: #c7d2fe;
    font-size: .73rem;
    line-height: 1.8;
    white-space: pre-wrap;
    word-break: break-word;
    overflow-x: auto;
}

.start-action {
    display: flex;
    justify-content: center;
    margin-top: 36px;
}

/* ---------- CTA ---------- */
.cta-section {
    padding: 0 0 88px;
}

.cta-card {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 30px;
    padding: 48px 52px;
    border-radius: 22px;
    overflow: hidden;
    background: linear-gradient(110deg, #4338ca 0%, #6d28d9 52%, #0e7490 100%);
    color: #fff;
}

.cta-glow {
    position: absolute;
    width: 420px;
    height: 420px;
    top: -220px;
    right: -60px;
    border-radius: 50%;
    background: radial-gradient(circle, rgba(255, 255, 255, .18), transparent 68%);
    pointer-events: none;
}

.cta-content {
    position: relative;
    z-index: 1;
}

.cta-content h2 {
    font-size: 1.9rem;
    font-weight: 800;
    letter-spacing: -.035em;
    margin: 0 0 10px;
}

.cta-content p {
    margin: 0;
    font-size: .9rem;
    color: rgba(255, 255, 255, .82);
    line-height: 1.7;
}

.cta-content code {
    font-size: .8rem;
    background: rgba(255, 255, 255, .15);
    padding: 2px 6px;
    border-radius: 5px;
}

.cta-buttons {
    position: relative;
    z-index: 1;
    display: flex;
    gap: 12px;
    flex-shrink: 0;
}

.btn-white {
    background: #fff;
    color: #3730a3;
}

.btn-white:hover {
    box-shadow: 0 14px 28px -12px rgba(0, 0, 0, .6);
}

.btn-outline-white {
    border-color: rgba(255, 255, 255, .5);
    color: #fff;
}

.btn-outline-white:hover {
    background: rgba(255, 255, 255, .12);
    border-color: #fff;
}

/* ---------- Footer ---------- */
.site-footer {
    border-top: 1px solid var(--home-border);
    background: var(--home-soft);
    padding: 44px 0 26px;
}

.footer-inner {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 28px;
    flex-wrap: wrap;
}

.footer-brand {
    display: flex;
    align-items: center;
    gap: 12px;
}

.footer-brand img {
    width: 38px;
    height: 38px;
    border-radius: 10px;
}

.footer-brand strong {
    display: block;
    font-size: .98rem;
    font-weight: 750;
}

.footer-brand span {
    display: block;
    margin-top: 3px;
    font-size: .78rem;
    color: var(--home-faint);
}

.footer-links {
    display: flex;
    flex-wrap: wrap;
    gap: 22px;
}

.footer-links a {
    font-size: .83rem;
    color: var(--home-muted);
    transition: color .18s;
}

.footer-links a:hover {
    color: var(--brand-1);
}

.footer-bottom {
    display: flex;
    justify-content: space-between;
    gap: 12px;
    margin-top: 34px;
    padding-top: 20px;
    border-top: 1px solid var(--home-border);
    font-size: .76rem;
    color: var(--home-faint);
    flex-wrap: wrap;
}

/* ---------- 响应式 ---------- */
@media (max-width: 1080px) {
    .header-nav { gap: 16px; }
    .header-nav a { font-size: .82rem; }
    .pipeline-grid { grid-template-columns: repeat(3, 1fr); }
    .stats-row { grid-template-columns: repeat(3, 1fr); }
    .stat:nth-child(3) { border-right: none; }
    .stat:nth-child(n+4) { border-top: 1px solid var(--home-border); }
}

@media (max-width: 860px) {
    .header-nav { display: none; }
    .header-actions { margin-left: auto; }
    .feature-grid, .start-grid { grid-template-columns: repeat(2, 1fr); }
    .translate-card { grid-template-columns: 1fr; gap: 12px; }
    .translate-arrow { flex-direction: row; padding: 4px 0; }
    .arrow-circle { width: 36px; height: 36px; }
    .ways-body { grid-template-columns: 1fr; }
    .ways-info { border-right: none; border-bottom: 1px solid var(--home-border); }
    .cta-card { flex-direction: column; align-items: flex-start; padding: 36px 30px; }
}

@media (max-width: 640px) {
    .home-container { width: calc(100% - 32px); }
    .hero { padding: 62px 0 68px; }
    .hero-title { font-size: clamp(2.1rem, 10vw, 3rem); }
    .hero-lede { font-size: .95rem; }
    .stats-row { grid-template-columns: repeat(2, 1fr); }
    .stat { border-right: 1px solid var(--home-border); border-top: 1px solid var(--home-border); }
    .stat:nth-child(odd) { border-right: 1px solid var(--home-border); }
    .stat:nth-child(even) { border-right: none; }
    .stat:nth-child(-n+2) { border-top: none; }
    .stat:last-child { border-right: none; }
    .feature-grid, .start-grid, .pipeline-grid { grid-template-columns: 1fr; }
    .ways-tabs { grid-template-columns: repeat(2, 1fr); }
    .way-tab { padding: 14px 12px; font-size: .82rem; border-bottom: 1px solid var(--home-border); }
    .way-tab:nth-child(2) { border-right: none; }
    .way-tab:nth-child(n+3) { border-bottom: none; }
    .way-tab.active { border-bottom-color: var(--brand-1); }
    .pipe-step { padding: 18px; }
    .footer-inner { flex-direction: column; align-items: flex-start; }
    .cta-buttons { flex-wrap: wrap; }
    .brand-ver { display: none; }
}
</style>
