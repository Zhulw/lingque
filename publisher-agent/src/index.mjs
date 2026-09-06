import fs from 'node:fs/promises'
import os from 'node:os'
import path from 'node:path'
import readline from 'node:readline/promises'
import puppeteer from 'puppeteer'

const AGENT_VERSION = '0.2.0'
const args = new Map()
for (let i = 2; i < process.argv.length; i += 1) {
  if (process.argv[i].startsWith('--')) args.set(process.argv[i].slice(2), process.argv[i + 1] || '')
}
const server = (args.get('server') || 'https://lingquegeo.com/api/v1').replace(/\/$/, '')
const pairingId = args.get('pairing-id')
const pairingToken = args.get('pairing-token')
if (!pairingId || !pairingToken) {
  console.error('用法：node src/index.mjs --pairing-id <配对ID> --pairing-token <配对码> [--server https://lingquegeo.com/api/v1]')
  process.exit(1)
}

async function api(url, options = {}) {
  const response = await fetch(`${server}${url}`, options)
  const body = await response.json().catch(() => ({}))
  if (!response.ok || (typeof body.code === 'number' && body.code !== 0)) {
    throw new Error(body.message || `请求失败（${response.status}）`)
  }
  return body.data ?? body
}

const info = await api(`/publishing/omnichannel/assistant/pairings/${encodeURIComponent(pairingId)}/public`, {
  headers: { 'X-Assistant-Token': pairingToken, Accept: 'application/json' }
})
const platform = String(info.platform || '').toUpperCase()
const official = info.officialUrl || ({
  DOUYIN: 'https://creator.douyin.com/',
  XIAOHONGSHU: 'https://creator.xiaohongshu.com/',
  KUAISHOU: 'https://cp.kuaishou.com/'
}[platform])
if (!official) throw new Error('配对信息缺少官方创作者中心地址')

const deviceName = `${os.hostname()} · ${process.platform}`
async function update(status, extra = {}) {
  return api(`/publishing/omnichannel/assistant/pairings/${encodeURIComponent(pairingId)}/status`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ pairingToken, status, deviceName, agentVersion: AGENT_VERSION, ...extra })
  })
}

async function updateDelivery(deliveryId, status, errorMessage) {
  return api(`/publishing/omnichannel/assistant/pairings/${encodeURIComponent(pairingId)}/deliveries/${encodeURIComponent(deliveryId)}/status`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ pairingToken, status, errorMessage })
  })
}

async function fetchTasks({ quiet = false } = {}) {
  const tasks = await api(`/publishing/omnichannel/assistant/pairings/${encodeURIComponent(pairingId)}/deliveries`, {
    headers: { 'X-Assistant-Token': pairingToken, Accept: 'application/json' }
  })
  if (!quiet) {
    if (!tasks.length) console.log('当前没有待发布任务。')
    for (const task of tasks) console.log(`\n投递 ${task.id} · ${task.accountName} · ${task.status}\n`, JSON.stringify(task.assistPayload || {}, null, 2))
  }
  return tasks
}

const profileRoot = path.join(process.env.USERPROFILE || os.homedir(), '.lingque-publisher')
const userDataDir = path.join(profileRoot, platform.toLowerCase())
const browser = await puppeteer.launch({ headless: false, userDataDir, defaultViewport: null })
const pages = await browser.pages()
const page = pages[0] || await browser.newPage()
await page.goto(official, { waitUntil: 'domcontentloaded' }).catch(() => {})
await update('WAITING')
console.log(`已打开${info.platformName || platform}官方创作者中心，请扫码或使用平台官方方式登录。`)
console.log('助手不会读取或上传 Cookie、密码；草稿准备完成后仍需你亲自检查并点击发布。')
console.log('命令：tasks / prepare <投递ID> / ready [外部账号ID] / confirm <投递ID> <https作品链接> / error <原因> / exit')

let ready = false
let lastTaskIds = new Set()
let loginHits = 0

async function looksLoggedIn() {
  try {
    return await page.evaluate(() => {
      const text = (document.body?.innerText || '').replace(/\s+/g, ' ')
      const loggedOut = /扫码登录|手机号登录|验证码登录|登录后继续/.test(text)
      const creatorArea = /发布作品|发布图文|内容管理|作品管理|数据中心/.test(text)
      return !loggedOut && creatorArea
    })
  } catch {
    return false
  }
}

const loginTimer = setInterval(async () => {
  if (ready) return
  try {
    loginHits = await looksLoggedIn() ? loginHits + 1 : 0
    if (loginHits >= 2) {
      await update('READY', { accountName: info.account?.accountName })
      ready = true
      console.log('\n已识别到创作者中心登录成功，账号连接完成。')
    }
  } catch (error) { console.error(`登录状态同步失败：${error.message}`) }
}, 3000)

const heartbeatTimer = setInterval(async () => {
  if (!ready) return
  try { await update('READY') } catch (error) { console.error(`连接保活失败：${error.message}`) }
}, 30000)

const taskTimer = setInterval(async () => {
  if (!ready) return
  try {
    const tasks = await fetchTasks({ quiet: true })
    const current = new Set(tasks.map(task => String(task.id)))
    const fresh = tasks.filter(task => !lastTaskIds.has(String(task.id)))
    if (fresh.length) console.log(`\n收到 ${fresh.length} 个新发布任务。输入 prepare <投递ID> 可自动准备草稿：${fresh.map(task => task.id).join(', ')}`)
    lastTaskIds = current
  } catch (error) { console.error(`任务同步失败：${error.message}`) }
}, 10000)

const publishUrls = {
  DOUYIN: 'https://creator.douyin.com/creator-micro/content/publish',
  XIAOHONGSHU: 'https://creator.xiaohongshu.com/publish/publish',
  KUAISHOU: 'https://cp.kuaishou.com/article/publish/video'
}

async function fillFirst(selectors, value) {
  if (!value) return false
  return page.evaluate(({ selectors, value }) => {
    for (const selector of selectors) {
      const element = document.querySelector(selector)
      if (!element) continue
      element.focus()
      if (element instanceof HTMLInputElement || element instanceof HTMLTextAreaElement) {
        const setter = Object.getOwnPropertyDescriptor(Object.getPrototypeOf(element), 'value')?.set
        if (setter) setter.call(element, value); else element.value = value
      } else element.textContent = value
      element.dispatchEvent(new Event('input', { bubbles: true }))
      element.dispatchEvent(new Event('change', { bubbles: true }))
      return true
    }
    return false
  }, { selectors, value })
}

async function downloadImages(deliveryId, images) {
  const folder = path.join(profileRoot, 'drafts', String(deliveryId))
  await fs.mkdir(folder, { recursive: true })
  const files = []
  for (let index = 0; index < Math.min(images.length, 30); index += 1) {
    const raw = images[index]?.image_url || images[index]?.imageUrl
    if (!raw) continue
    const source = new URL(raw, new URL(server).origin)
    const sourceExt = path.extname(source.pathname).toLowerCase()
    const ext = ['.jpg', '.jpeg', '.png', '.webp'].includes(sourceExt) ? sourceExt : '.jpg'
    const target = path.join(folder, `${String(index + 1).padStart(2, '0')}${ext}`)
    const response = await fetch(source)
    if (!response.ok) throw new Error(`第 ${index + 1} 张图片下载失败（${response.status}）`)
    await fs.writeFile(target, Buffer.from(await response.arrayBuffer()))
    files.push(target)
  }
  return files
}

async function prepare(deliveryId) {
  const tasks = await fetchTasks({ quiet: true })
  const task = tasks.find(item => String(item.id) === String(deliveryId))
  if (!task) throw new Error('没有找到该待发布任务，可能已完成或状态已变化')
  await updateDelivery(task.id, 'ASSISTANT_PREPARING')
  try {
    await page.goto(publishUrls[platform] || official, { waitUntil: 'domcontentloaded' })
    await new Promise(resolve => setTimeout(resolve, 2500))
    const payload = task.assistPayload || {}
    const titleFilled = await fillFirst(['input[placeholder*="标题"]', 'textarea[placeholder*="标题"]', 'input[aria-label*="标题"]'], String(payload.title || '').slice(0, 100))
    const contentFilled = await fillFirst(['textarea[placeholder*="描述"]', 'textarea[placeholder*="正文"]', 'textarea[placeholder*="简介"]', '[contenteditable="true"][data-placeholder*="描述"]', '[contenteditable="true"]'], String(payload.content || '').slice(0, 4000))
    const images = Array.isArray(payload.images) ? payload.images : []
    const imageFiles = await downloadImages(task.id, images)
    const upload = await page.$('input[type="file"]')
    if (upload && imageFiles.length) await upload.uploadFile(...imageFiles)
    const missing = [titleFilled ? '' : '标题框', contentFilled ? '' : '正文框', imageFiles.length && upload ? '' : (images.length ? '图片上传框' : '')].filter(Boolean)
    const note = missing.length ? `部分控件未自动识别（${missing.join('、')}），请在页面补充检查。` : null
    await updateDelivery(task.id, 'AWAITING_CONFIRMATION', note)
    console.log(`草稿 ${task.id} 已准备。请在官方页面核对内容${missing.length ? '并补充未识别字段' : ''}，然后亲自点击发布。`)
  } catch (error) {
    await updateDelivery(task.id, 'FAILED', error.message).catch(() => {})
    throw error
  }
}

const rl = readline.createInterface({ input: process.stdin, output: process.stdout })
for (;;) {
  const line = (await rl.question('publisher> ')).trim()
  const [command, ...rest] = line.split(/\s+/)
  try {
    if (command === 'ready') {
      await update('READY', { externalAccountId: rest[0] || undefined })
      ready = true
      console.log('账号已标记为已连接。')
    } else if (command === 'tasks') await fetchTasks()
    else if (command === 'prepare' && rest[0]) await prepare(rest[0])
    else if (command === 'confirm' && rest.length >= 2) {
      await api(`/publishing/omnichannel/assistant/pairings/${encodeURIComponent(pairingId)}/deliveries/${encodeURIComponent(rest[0])}/confirm?publishUrl=${encodeURIComponent(rest.slice(1).join(' '))}`, { method: 'POST', headers: { 'X-Assistant-Token': pairingToken } })
      console.log('已回填发布链接。')
    } else if (command === 'error') {
      await update('ERROR', { errorMessage: rest.join(' ') || '本机助手报告错误' })
      console.log('已记录错误。')
    } else if (command === 'exit' || command === 'quit') break
    else console.log('命令：tasks / prepare <投递ID> / ready [外部账号ID] / confirm <投递ID> <https作品链接> / error <原因> / exit')
  } catch (error) { console.error(error.message) }
}

clearInterval(loginTimer)
clearInterval(heartbeatTimer)
clearInterval(taskTimer)
rl.close()
await browser.close()
