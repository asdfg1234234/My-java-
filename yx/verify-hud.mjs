/**
 * 渲染校验：用 Vite 的 SSR 把 HomeView 真正渲染成 HTML，
 * 检查 HUD 上显示的是不是用户指定的那套数值。
 * 用法（项目根目录）：node verify-hud.mjs
 */
const mem = new Map()
mem.set('game_user', JSON.stringify({ id: 1, username: 'tester', nickname: '测试旅者' }))
globalThis.localStorage = {
  getItem: (k) => (mem.has(k) ? mem.get(k) : null),
  setItem: (k, v) => mem.set(k, String(v)),
  removeItem: (k) => mem.delete(k)
}

const { createServer } = await import('vite')
const vite = await createServer({
  server: { middlewareMode: true },
  appType: 'custom',
  logLevel: 'error'
})

const vue = await import('vue')
const { renderToString } = await import('vue/server-renderer')
const { createRouter, createMemoryHistory } = await import('vue-router')

const { default: HomeView } = await vite.ssrLoadModule('/src/views/HomeView.vue')

const router = createRouter({
  history: createMemoryHistory(),
  routes: [
    { path: '/', component: HomeView },
    { path: '/:p(.*)', component: { template: '<div/>' } }
  ]
})
await router.push('/')
await router.isReady()

const app = vue.createSSRApp(HomeView)
app.use(router)
const html = await renderToString(app)

// 去掉标签/注释/多余空白，只看可见文本
const text = html
  .replace(/<!--[\s\S]*?-->/g, ' ')
  .replace(/<[^>]+>/g, ' ')
  .replace(/\s+/g, ' ')
  .trim()

let pass = 0, fail = 0
function ok(name, cond) {
  console.log(`  ${cond ? '✅' : '❌'} ${name}`)
  cond ? pass++ : fail++
}

console.log('\n渲染出的可见文本（HUD 部分）：')
console.log('  ' + text.slice(0, 260) + '\n')

console.log('【等级】')
ok('显示 Lv.60', text.includes('Lv.60'))
ok('不显示旧的 Lv.3', !/Lv\.3(?!\d)/.test(text))

console.log('【经验条】')
ok('经验数值为 400/400（满格）', text.includes('400/400'))
ok('带括号标注 (已满级)', text.includes('(已满级)'))
ok('经验条宽度为 100%', html.includes('width: 100%') || html.includes('width:100%'))

console.log('【货币 / 战力】')
ok('金币 99999', text.includes('99999'))
ok('钻石 1314', text.includes('1314'))
ok('战力 11340', text.includes('11340'))

console.log(`\n===== 渲染校验：通过 ${pass} 项，失败 ${fail} 项 =====\n`)
await vite.close()
process.exit(fail === 0 ? 0 : 1)
