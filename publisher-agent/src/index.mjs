import readline from 'node:readline/promises'
import puppeteer from 'puppeteer'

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

const pairing = await fetch(`${server}/publishing/omnichannel/assistant/pairings/${encodeURIComponent(pairingId)}/public`, {
  headers: { 'X-Assistant-Token': pairingToken, Accept: 'application/json' }
}).then(r => r.ok ? r.json() : Promise.reject(new Error(`无法读取配对信息（${r.status}）`)))
const info = pairing.data || pairing
const platform = String(info.platform || '').toUpperCase()
const official = info.officialUrl || ({ DOUYIN: 'https://creator.douyin.com/', XIAOHONGSHU: 'https://creator.xiaohongshu.com/', KUAISHOU: 'https://cp.kuaishou.com/' }[platform])
if (!official) throw new Error('配对信息缺少官方创作者中心地址')

async function update(status, extra = {}) {
  const response = await fetch(`${server}/publishing/omnichannel/assistant/pairings/${encodeURIComponent(pairingId)}/status`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ pairingToken, status, ...extra })
  })
  const body = await response.json().catch(() => ({}))
  if (!response.ok || body.code > 0) throw new Error(body.message || `状态更新失败（${response.status}）`)
  return body.data || body
}

const userDataDir = `${process.env.USERPROFILE || process.env.HOME}/.lingque-publisher/${platform.toLowerCase()}`
const browser = await puppeteer.launch({ headless: false, userDataDir, defaultViewport: null })
const page = await browser.newPage()
await page.goto(official, { waitUntil: 'domcontentloaded' }).catch(() => {})
await update('WAITING')
console.log(`已打开${info.platformName || platform}官方创作者中心。请在浏览器中完成登录，不要把密码或 Cookie 提供给任何人。`)
console.log('命令：ready [外部账号ID] / tasks / confirm <投递ID> <https作品链接> / error <原因> / exit')

async function showTasks() {
  const response = await fetch(`${server}/publishing/omnichannel/assistant/pairings/${encodeURIComponent(pairingId)}/deliveries`, {
    headers: { 'X-Assistant-Token': pairingToken, Accept: 'application/json' }
  })
  const body = await response.json()
  const tasks = body.data || []
  if (!tasks.length) return console.log('当前没有待发布任务。')
  for (const task of tasks) console.log(`\n投递 ${task.id} · ${task.accountName}\n`, JSON.stringify(task.assistPayload || {}, null, 2))
}

const rl = readline.createInterface({ input: process.stdin, output: process.stdout })
for (;;) {
  const line = (await rl.question('publisher> ')).trim()
  const [command, ...rest] = line.split(/\s+/)
  try {
    if (command === 'ready') { await update('READY', { externalAccountId: rest[0] || undefined }); console.log('账号已标记为已连接。') }
    else if (command === 'tasks') await showTasks()
    else if (command === 'confirm' && rest.length >= 2) {
      const response = await fetch(`${server}/publishing/omnichannel/assistant/pairings/${encodeURIComponent(pairingId)}/deliveries/${encodeURIComponent(rest[0])}/confirm?publishUrl=${encodeURIComponent(rest.slice(1).join(' '))}`, { method: 'POST', headers: { 'X-Assistant-Token': pairingToken } })
      if (!response.ok) throw new Error(`确认失败（${response.status}）`)
      console.log('已回填发布链接。')
    } else if (command === 'error') { await update('ERROR', { errorMessage: rest.join(' ') || '本机助手报告错误' }); console.log('已记录错误。') }
    else if (command === 'exit' || command === 'quit') break
    else console.log('命令：ready [外部账号ID] / tasks / confirm <投递ID> <https作品链接> / error <原因> / exit')
  } catch (error) { console.error(error.message) }
}
rl.close()
await browser.close()
