export interface TutorialGuide {
  id: string
  title: string
  summary: string
  route?: string
  routeLabel?: string
  time: string
  role?: string
  result: string
  steps: Array<{ title: string; detail: string }>
  tips?: string[]
  keywords: string[]
}

export interface TutorialChapter {
  id: string
  index: string
  title: string
  eyebrow: string
  description: string
  color: string
  guides: TutorialGuide[]
}

const step = (title: string, detail: string) => ({ title, detail })

export const quickStartGuideIds = [
  'ai-key', 'certification', 'knowledge', 'keywords',
  'visibility', 'creation', 'publish', 'attribution'
]

export const tutorialChapters: TutorialChapter[] = [
  {
    id: 'start', index: '01', title: '开始使用', eyebrow: '打好基础', color: '#6959d8',
    description: '完成账号、AI 引擎和企业身份配置，让后续功能获得准确的业务上下文。',
    guides: [
      {
        id: 'dashboard', title: '认识工作台与 GEO 运营小助理', time: '3 分钟',
        summary: '从指标、待办和异常开始，快速判断今天最应该推进的工作。',
        route: '/workspace/dashboard', routeLabel: '打开工作台',
        result: '能读懂核心指标，并从行动建议直接进入对应功能。',
        steps: [
          step('确认当前企业', '使用顶部品牌切换器核对当前工作空间，避免把资料录入错误品牌。'),
          step('浏览核心指标', '依次查看 AI 可见度、引用、内容、健康度和引流指标，先识别明显异常。'),
          step('处理下一步行动', '从“下一步行动”中优先选择高影响、低成本的任务。'),
          step('询问运营小助理', '点击右下角助理，可询问“我今天先做什么”或任一功能的具体操作。')
        ],
        tips: ['按 Ctrl / Cmd + K 可快速聚焦顶部全局搜索。'],
        keywords: ['工作台', '仪表盘', '助理', '品牌切换', '搜索']
      },
      {
        id: 'ai-key', title: '填写 AI API Key', time: '3 分钟',
        summary: '客户只需填写密钥，模型、接口地址和参数由超级管理员统一管理。',
        route: '/workspace/settings', routeLabel: '前往个人设置',
        result: '连通性测试成功，AI 创作、分析和生图能力可以正常调用。',
        steps: [
          step('打开 AI 引擎配置', '进入“组织与设置 → 个人设置”，找到 AI 引擎配置。'),
          step('选择管理员开放的引擎', '从可用引擎中选择一个；模型、地址和高级参数无需填写。'),
          step('填写 API Key', '粘贴服务商提供的完整密钥，不要在聊天、文档或截图中公开。'),
          step('测试并保存', '点击“测试连通性”，成功后保存；失败时检查 Key、余额和服务商权限。')
        ],
        tips: ['API Key 是敏感凭据，不建议多个成员共用个人密钥。'],
        keywords: ['AI', 'API Key', '密钥', '引擎', '连通性', '设置']
      },
      {
        id: 'certification', title: '完成企业认证', time: '5–10 分钟', role: '企业管理员',
        summary: '提交企业主体资料，提高品牌可信度并解锁企业能力。',
        route: '/workspace/identity', routeLabel: '开始企业认证',
        result: '认证状态进入审核中，通过后获得已认证标识。',
        steps: [
          step('准备材料', '准备企业名称、统一社会信用代码、营业执照和联系人信息。'),
          step('填写主体信息', '进入“组织与设置 → 企业认证”，确保名称和证照完全一致。'),
          step('上传清晰证照', '上传完整、无遮挡、在有效期内的文件。'),
          step('提交并跟进', '在状态面板查看进度；被驳回时根据原因修改后重新提交。')
        ],
        keywords: ['认证', '营业执照', '企业', '审核', '身份']
      }
    ]
  },
  {
    id: 'assets', index: '02', title: '企业资产', eyebrow: '让 AI 认识你', color: '#157d72',
    description: '沉淀品牌事实、可信证据、客户问题和视觉素材，形成可复用的内容底座。',
    guides: [
      {
        id: 'knowledge', title: '建设企业知识库与素材库', time: '15–30 分钟',
        summary: '录入品牌、产品、服务、案例和证据，降低 AI 内容事实错误。',
        route: '/workspace/brand?section=knowledge', routeLabel: '打开企业知识库',
        result: '品牌档案完整，并拥有首批可用于创作的知识和素材。',
        steps: [
          step('完善品牌档案', '填写品牌定位、行业、目标客户、核心产品、服务范围与差异化优势。'),
          step('新增知识条目', '录入产品参数、流程、FAQ、客户案例和权威数据，并尽量标注来源。'),
          step('抓取官方网站', '使用网页抓取导入官网公开内容，完成后人工清理重复和过期信息。'),
          step('补充创作素材', '进入素材能力规划，上传 Logo、产品图、场景图和品牌视觉规范。'),
          step('建立更新机制', '产品、资质或价格变化后及时同步，确保内容事实一致。')
        ],
        tips: ['一条知识尽量只表达一个明确事实。', '重要结论应附官网、报告或证书来源。'],
        keywords: ['知识库', '品牌', '官网抓取', '素材', '产品', '案例']
      },
      {
        id: 'keywords', title: '建立关键词与问题库', time: '10 分钟',
        summary: '把客户真实问题整理成可监测、可创作、可扩展的需求资产。',
        route: '/workspace/keywords', routeLabel: '管理关键词',
        result: '形成覆盖品牌词、产品词、场景词和对比词的首批问题集。',
        steps: [
          step('新增关键词', '填写目标关键词，并设置业务分类、优先级和适用地区。'),
          step('扩展真实问法', '使用 AI 扩展成“怎么选、哪个好、多少钱、适合谁”等客户问法。'),
          step('建立主题聚类', '将相近问题放进同一主题，便于批量检测和规划内容矩阵。'),
          step('批量导入', '数据较多时下载 CSV 模板，按字段整理后导入并处理失败项。'),
          step('排序优先级', '优先选择商业价值高、与主营业务相关且当前覆盖薄弱的问题。')
        ],
        keywords: ['关键词', '问题库', 'CSV', '导入', '聚类', '扩展']
      },
      {
        id: 'eeat', title: '管理证据与 E-E-A-T', time: '5 分钟',
        summary: '评估经验、专业、权威和可信程度，找出内容证据缺口。',
        route: '/workspace/eeat', routeLabel: '进行 E-E-A-T 评估',
        result: '获得四维评分和可执行的可信度改进建议。',
        steps: [
          step('新建评估', '选择内容或目标 URL，创建 E-E-A-T 检查任务。'),
          step('查看四维评分', '分别检查经验、专业性、权威性和可信度，不只看总分。'),
          step('补充可信证据', '增加作者身份、真实案例、数据来源、更新时间和引用链接。'),
          step('重新评估', '修改后再次运行，确认薄弱项得到提升。')
        ],
        keywords: ['EEAT', '证据', '可信度', '权威', '评估']
      }
    ]
  },
  {
    id: 'visibility', index: '03', title: 'AI 可见度', eyebrow: '诊断机会', color: '#2668c7',
    description: '模拟客户在主流 AI 平台提问，分析品牌被提及、引用和推荐的真实表现。',
    guides: [
      {
        id: 'visibility', title: '创建 AI 可见度检测', time: '5–20 分钟',
        summary: '批量检测问题在不同引擎中的回答，建立品牌可见度基线。',
        route: '/workspace/monitoring/runs', routeLabel: '创建检测任务',
        result: '生成包含提及、引用、情感、风险和竞品表现的检测报告。',
        steps: [
          step('选择问题', '进入“AI 可见度 → 检测任务”，选择问题集或添加重点问题。'),
          step('选择 AI 平台', '勾选需要监测的引擎；首次先用少量问题试跑。'),
          step('启动检测', '提交后可以离开页面，任务会在后台继续，完成后通知中心会提示。'),
          step('阅读详细报告', '查看提及率、引用来源、回答情感、竞品位置和高风险问题。'),
          step('生成优化行动', '把未提及、负面或被竞品占据的问题加入内容和优化计划。')
        ],
        tips: ['同一问题建议跨引擎检测，不同模型的来源和答案通常不同。'],
        keywords: ['可见度', '检测', 'AI 平台', '提及率', '引用率', '报告']
      },
      {
        id: 'competitor', title: '竞品分析与优化建议', time: '8 分钟',
        summary: '识别竞品领先主题、引用来源和我方内容缺口，并转化为行动。',
        route: '/workspace/competitor', routeLabel: '查看竞品分析',
        result: '明确品牌与竞品差距，获得按价值排序的优化清单。',
        steps: [
          step('添加核心竞品', '录入客户决策时真正会对比的 3–5 个竞品及常见别名。'),
          step('查看份额与主题', '观察竞品提及占比、领先的问题类型和常被引用的来源。'),
          step('定位内容缺口', '筛选“竞品被推荐、我方未出现”的高价值问题。'),
          step('打开优化建议', '按影响力和实施成本排序，选择可立即执行的事项。'),
          step('执行并复测', '完成知识、内容或技术优化后重新检测，验证差距是否缩小。')
        ],
        keywords: ['竞品', '优化建议', '差距', '份额', '内容缺口']
      },
      {
        id: 'cross-border', title: '跨境 GEO', time: '8 分钟',
        summary: '按国家、语言和海外 AI 平台检查品牌跨境表现。',
        route: '/workspace/cross-border', routeLabel: '打开跨境 GEO',
        result: '获得目标市场的本地化问题、可见度和内容建议。',
        steps: [
          step('选择目标市场', '设置国家或地区、语言和目标客户类型。'),
          step('配置本地问题', '使用当地客户的品类词、单位和购买场景，不要只做直译。'),
          step('运行检测', '选择覆盖目标市场的 AI 引擎并创建任务。'),
          step('补充本地信任', '根据结果增加当地案例、认证、物流售后、币种和合规信息。')
        ],
        keywords: ['跨境', '海外', '多语言', '国家', '本地化']
      }
    ]
  },
  {
    id: 'content', index: '04', title: '内容创作', eyebrow: '生产可引用内容', color: '#b46b1a',
    description: '从选题、生成、生图、GEO 增强到发布前预测，产出兼顾客户与 AI 的内容。',
    guides: [
      {
        id: 'creation', title: 'AI 创作 GEO 文章', time: '8–15 分钟',
        summary: '基于品牌知识和目标问题生成事实一致、结构清晰的文章。',
        route: '/workspace/articles', routeLabel: '开始内容创作',
        result: '生成一篇经过事实核对、有明确引用目标的文章草稿。',
        steps: [
          step('选择目标问题', '选择问题库条目或输入清晰主题，一篇文章聚焦一个主要意图。'),
          step('设置创作要求', '选择内容类型、受众、语气、篇幅和要使用的品牌知识。'),
          step('启动 AI 创作', '点击生成并观察阶段进度；任务会持续保存状态，超时后可安全重试。'),
          step('人工核对事实', '检查产品参数、数据、案例、日期和来源，不能把 AI 草稿直接发布。'),
          step('执行 GEO 增强', '补充直接答案、清晰小标题、问答、证据和适合摘录的结论。'),
          step('保存草稿', '先保存再进入生图、预测和发布流程，防止刷新造成修改丢失。')
        ],
        keywords: ['文章', 'AI 创作', '生成', '草稿', 'GEO 增强', '卡住']
      },
      {
        id: 'image', title: '根据文章生成配图', time: '3–8 分钟',
        summary: '让 AI 理解当前文章并生成封面或段落配图。',
        route: '/workspace/articles', routeLabel: '进入文章与生图',
        result: '文章包含主题匹配、可预览和可替换的图片。',
        steps: [
          step('打开文章草稿', '确认正文基本稳定后打开文章图片工作室。'),
          step('选择图片位置', '选择封面图或具体段落配图。'),
          step('调整视觉提示', '按需要修改风格、比例、主体、场景和品牌色。'),
          step('生成并筛选', '检查文字错误、主体变形、产品外观和品牌一致性。'),
          step('插入并写替代文本', '将满意图片加入文章，同时填写准确的图片说明和 alt 文本。')
        ],
        tips: ['涉及产品、人物或数据图表时，发布前必须人工核验。'],
        keywords: ['生图', '配图', '封面', '图片工作室', '提示词']
      },
      {
        id: 'prediction', title: '发布前引用预测', time: '5 分钟',
        summary: '预估内容被 AI 理解和引用的能力，并优先修复关键薄弱项。',
        route: '/workspace/articles', routeLabel: '打开内容创作',
        result: '文章关键维度达到建议阈值，可以进入发布审核。',
        steps: [
          step('打开预测面板', '在文章编辑区找到“发布前引用预测”。'),
          step('运行分析', '查看答案清晰度、证据、结构、品牌关联和可抽取性评分。'),
          step('修复高影响项', '优先补直接回答、来源、实体信息和关键结论，不必机械追求满分。'),
          step('重新预测', '修改后再次运行，确认总分和关键维度提升。')
        ],
        keywords: ['引用预测', '发布前', '评分', '优化', '可抽取']
      },
      {
        id: 'schema-site', title: 'Schema 与品牌知识站', time: '10 分钟',
        summary: '生成机器可读结构化数据，并搭建公开品牌知识入口。',
        route: '/workspace/schema', routeLabel: '使用 Schema 工具',
        result: '获得有效 JSON-LD，并在品牌知识站公开可信内容。',
        steps: [
          step('选择 Schema 类型', '按页面选择 Article、Organization、Product 或 FAQ。'),
          step('填写并校验', '补全实体、作者、日期、图片、问答或产品字段并检查错误。'),
          step('部署到网站', '复制 JSON-LD 到目标网站，并使用结构化数据工具验证。'),
          step('配置品牌知识站', '进入品牌知识站，设置名称、域名、主题和公开内容。'),
          step('发布与维护', '确认公开页面可访问，并持续更新高价值知识。')
        ],
        keywords: ['Schema', 'JSON-LD', '知识站', '结构化数据']
      }
    ]
  },
  {
    id: 'publish', index: '05', title: '渠道发布', eyebrow: '稳定触达', color: '#9c4465',
    description: '连接媒体渠道，完成审核、发布和自动化，并保留可追踪的结果。',
    guides: [
      {
        id: 'channel', title: '连接和管理渠道', time: '5–15 分钟', role: '企业管理员',
        summary: '添加官网或内容平台，并验证授权和发布权限。',
        route: '/workspace/media', routeLabel: '管理渠道',
        result: '至少一个渠道连接正常并可用于发布。',
        steps: [
          step('新增渠道', '进入“内容运营 → 渠道管理”，选择渠道类型。'),
          step('完成授权', '按提示填写企业账号、Token、Cookie 或回调信息。'),
          step('测试连接', '确认凭据有效且授权范围包含内容发布。'),
          step('设置默认规则', '配置默认分类、作者、封面和人工审核要求。')
        ],
        keywords: ['渠道', '媒体', '授权', 'Token', '连接']
      },
      {
        id: 'publish', title: '审核并发布内容', time: '5 分钟',
        summary: '选择文章、渠道和时间，完成最终检查后发布。',
        route: '/workspace/publish', routeLabel: '进入发布中心',
        result: '文章成功进入目标渠道，系统保存目标 URL 和结果。',
        steps: [
          step('选择文章', '筛选已审核且配图、摘要完整的文章。'),
          step('选择渠道', '按内容策略选择一个或多个已连接渠道。'),
          step('最终预览', '检查标题、图片裁切、链接、格式和移动端展示。'),
          step('立即或定时发布', '选择时间并确认，避免同一渠道短时间重复投放。'),
          step('检查结果', '前往内容回测/发布记录查看成功、失败和目标链接。')
        ],
        keywords: ['发布', '审核', '定时', '预览', '渠道']
      },
      {
        id: 'automation', title: '配置自动发布', time: '8 分钟', role: '企业管理员',
        summary: '用规则自动选择合格内容并投放到指定渠道。',
        route: '/workspace/automations', routeLabel: '创建自动化',
        result: '规则启用并能在计划时间触发，失败时可追踪原因。',
        steps: [
          step('创建规则', '选择触发方式、执行频率和适用文章范围。'),
          step('设置质量门槛', '建议要求审核通过、引用预测达标且已配置封面。'),
          step('选择渠道与时间', '为每个渠道设置频率，避免重复发布。'),
          step('先试运行', '使用少量内容验证格式、授权和失败处理。'),
          step('持续看日志', '定期检查成功率，授权异常时及时暂停。')
        ],
        keywords: ['自动发布', '规则', '定时', '自动化', '日志']
      }
    ]
  },
  {
    id: 'monitor', index: '06', title: '监测与归因', eyebrow: '证明效果', color: '#34764b',
    description: '追踪收录、健康、AI Bot、引用流量和转化，把内容投入与业务结果连接。',
    guides: [
      {
        id: 'crawler', title: 'AI 收录检测与内容回测', time: '5–15 分钟',
        summary: '检查 URL 是否可访问、可抓取，并持续验证 AI 引用变化。',
        route: '/workspace/crawler', routeLabel: '创建收录检测',
        result: '获得 URL 级技术报告和发布后的复测记录。',
        steps: [
          step('创建抓取任务', '输入已发布 URL 或批量导入链接，选择模拟抓取器。'),
          step('检查技术状态', '查看状态码、robots、正文提取、Schema、canonical 和加载方式。'),
          step('修复阻塞', '处理 4xx/5xx、禁止抓取、空正文、重复 canonical 等问题。'),
          step('发起内容回测', '进入内容回测，按发布时间运行复测。'),
          step('比较效果', '对比优化前后的提及、引用和排名变化。')
        ],
        keywords: ['收录', '抓取', '回测', 'URL', 'robots', 'canonical']
      },
      {
        id: 'health', title: '内容健康与实时预警', time: '6 分钟',
        summary: '发现内容过期、链接失效、排名下滑或负面回答并及时处理。',
        route: '/workspace/content-health', routeLabel: '查看内容健康',
        result: '建立健康检查和高风险事件处理机制。',
        steps: [
          step('查看健康问题', '按严重程度检查过期信息、失效链接、证据不足和重复内容。'),
          step('分配负责人', '高影响问题优先，并在团队协作中明确负责人和期限。'),
          step('配置预警', '设置品牌消失、负面情感、引用下降等触发阈值。'),
          step('选择通知方式', '启用站内通知及已接入的外部通知渠道。'),
          step('修复后复测', '更新知识或内容后重新检测并关闭已解决预警。')
        ],
        keywords: ['内容健康', '预警', '过期', '失效链接', '通知']
      },
      {
        id: 'attribution', title: '打通 AI 流量归因', time: '10–20 分钟',
        summary: '识别来自 AI 平台的访问、会话和转化，判断内容的业务价值。',
        route: '/workspace/referral-analytics', routeLabel: '查看 AI 引用引流',
        result: '仪表盘能够展示 AI 来源、着陆页、会话和转化。',
        steps: [
          step('获取追踪代码', '进入 AI 引用引流，复制系统提供的追踪脚本或事件代码。'),
          step('安装到全站', '将脚本放入网站公共模板或标签管理器，覆盖目标落地页。'),
          step('配置转化事件', '为咨询、表单、注册、下单等关键动作设置事件名称和价值。'),
          step('完成测试访问', '使用测试入口访问网站并触发事件，确认实时会话可以识别。'),
          step('分析来源与 URL', '按 AI 平台、着陆页和文章查看访问—互动—转化漏斗。'),
          step('反哺策略', '扩大高转化主题，优化高流量低转化页面。')
        ],
        tips: ['不要采集不必要的姓名、手机号等敏感信息。'],
        keywords: ['AI 流量', '归因', '转化', '追踪代码', '事件', '着陆页']
      },
      {
        id: 'bot-shopping', title: 'Bot 流量与 AI 购物追踪', time: '6 分钟',
        summary: '识别 AI 爬虫访问，并监测商品在 AI 购物答案中的表现。',
        route: '/workspace/bot-traffic', routeLabel: '查看 Bot 流量',
        result: '了解哪些 Bot 正在抓取哪些页面，以及商品露出是否准确。',
        steps: [
          step('查看 Bot 趋势', '按 Bot、时间和 URL 查看访问频次，区分正常爬虫与异常流量。'),
          step('检查重点页面', '确认核心产品和知识页被抓取，低价值路径不过度消耗资源。'),
          step('配置购物追踪', '电商业务进入 AI 购物追踪，添加商品、品牌和目标问题。'),
          step('分析商品表现', '观察商品出现、价格准确度、竞品替代和推荐理由。')
        ],
        keywords: ['Bot', '爬虫', '流量', '购物', '商品', '电商']
      }
    ]
  },
  {
    id: 'growth', index: '07', title: '增长运营', eyebrow: '持续迭代', color: '#5263a8',
    description: '用趋势、URL 引用地图、实验和飞轮，把一次优化升级为持续增长系统。',
    guides: [
      {
        id: 'growth-map', title: '趋势发现 → 引用地图 → Agent 交付', time: '12 分钟',
        summary: '发现需求变化，定位 URL 机会，并把公开知识交付给 AI Agent。',
        route: '/workspace/growth-center', routeLabel: '打开增长行动中心',
        result: '得到趋势机会、URL 行动清单，并验证 Agent 资源可访问。',
        steps: [
          step('发现 Prompt 趋势', '选择业务主题，观察问题热度、增速和竞争程度。'),
          step('选择优先机会', '优先处理相关度高、上升明显且品牌当前覆盖弱的问题。'),
          step('查看 URL 引用地图', '按问题查看 AI 已引用来源、我方目标 URL 和覆盖缺口。'),
          step('创建内容行动', '无页面时新建文章；有页面但未引用时增强证据、结构和直接答案。'),
          step('检查 Agent 交付', '复制 llms.txt、资源清单或 Markdown 地址，并点击打开验证。'),
          step('回到监测复测', '发布并等待抓取后重新运行可见度检测。')
        ],
        tips: ['Agent 链接应使用正式域名，不要使用服务器 IP 或内部端口。'],
        keywords: ['Prompt 趋势', 'URL 引用地图', 'Agent', 'llms.txt', 'Markdown']
      },
      {
        id: 'experiment', title: '增长实验与自动驾驶', time: '8 分钟',
        summary: '用假设、指标和周期管理实验，让系统持续提出下一步行动。',
        route: '/workspace/growth-center', routeLabel: '创建增长实验',
        result: '建立一个有基线、有目标、有复盘结论的实验。',
        steps: [
          step('定义假设', '明确对哪些页面做什么，会让哪个指标在多久内提升多少。'),
          step('记录基线', '选择提及率、引用率、目标 URL 引用或转化，并保存实验前数值。'),
          step('执行单一变量', '一次尽量只改变一个核心因素，便于判断提升来源。'),
          step('启用自动驾驶建议', '系统根据异常和机会生成候选行动，重要变更仍由人工确认。'),
          step('复盘沉淀', '记录有效、无效或不确定，把有效方法纳入内容模板。')
        ],
        keywords: ['增长实验', '自动驾驶', '基线', '指标', '复盘']
      },
      {
        id: 'flywheel', title: '运行 7 步 GEO 飞轮', time: '5 分钟',
        summary: '串联诊断、资产、创作、发布、收录、归因和迭代。',
        route: '/workspace/flywheel', routeLabel: '查看 7 步飞轮',
        result: '能看到每个阶段的状态，并从阻塞阶段继续推进。',
        steps: [
          step('确认当前阶段', '查看七个阶段的完成度和阻塞项。'),
          step('处理最早阻塞', '上游资产不足会影响后续环节，应从最早未完成阶段开始。'),
          step('进入对应功能', '点击阶段行动跳转到知识库、检测、创作、发布或归因。'),
          step('按周期复盘', '建议每周推进任务，每月对比核心指标并调整优先级。')
        ],
        keywords: ['飞轮', '七步', '闭环', '运营', '阶段']
      }
    ]
  },
  {
    id: 'team', index: '08', title: '团队与设置', eyebrow: '规模化协作', color: '#5b6674',
    description: '管理成员、额度、集成、安全和审计，让多人运营清晰可靠、可追溯。',
    guides: [
      {
        id: 'team', title: '团队协作与成员权限', time: '8 分钟',
        summary: '邀请成员、分配角色，并围绕 GEO 行动完成任务协同。',
        route: '/workspace/collaboration', routeLabel: '打开团队协作',
        result: '成员权限合理，重点行动都有负责人和截止时间。',
        steps: [
          step('邀请成员', '管理员在“成员权限”中填写信息并选择角色。'),
          step('遵循最小权限', '执行人员使用企业成员角色，敏感设置仅授予管理员。'),
          step('创建协作任务', '将诊断、内容或预警行动分配给具体负责人。'),
          step('更新进度', '执行人记录状态、结果和阻塞，避免任务只停留在线下沟通。'),
          step('定期清理', '成员离职或职责变化后立即调整权限。')
        ],
        keywords: ['团队', '成员', '权限', '协作', '任务', '角色']
      },
      {
        id: 'wallet', title: '套餐、额度与用量', time: '4 分钟', role: '企业管理员',
        summary: '查看套餐权益和 AI 调用额度，避免任务因余额不足中断。',
        route: '/workspace/wallet', routeLabel: '查看套餐与额度',
        result: '了解剩余额度、消耗来源和续费时间。',
        steps: [
          step('查看套餐权益', '核对成员数、检测次数、创作和其他功能上限。'),
          step('分析用量', '按时间与能力查看消耗，识别异常高频调用。'),
          step('充值或升级', '额度不足时按页面提示充值或选择新套餐。'),
          step('制定使用规范', '对批量检测和生成任务设置内部规则，减少无效消耗。')
        ],
        keywords: ['套餐', '额度', '钱包', '充值', '用量']
      },
      {
        id: 'enterprise', title: '集成、SSO 与审计日志', time: '10–30 分钟', role: '企业管理员',
        summary: '连接外部系统，配置企业登录，并追踪关键管理操作。',
        route: '/workspace/integrations', routeLabel: '打开集成中心',
        result: '所需集成正常，企业登录安全，关键操作可追溯。',
        steps: [
          step('选择集成', '连接业务需要的通知、发布、数据或自动化系统。'),
          step('授权并测试', '按最小权限创建凭据，保存后执行连通性测试。'),
          step('配置企业 SSO', '填写身份服务商参数，先用测试账号验证再全量启用。'),
          step('查看审计日志', '按成员、操作和时间查询敏感配置、权限及内容变更。'),
          step('轮换凭据', '凭据泄漏、成员变更或达到安全周期时及时更新。')
        ],
        tips: ['SSO 全量启用前务必保留一个管理员恢复入口。'],
        keywords: ['集成', 'SSO', '审计', '安全', '授权', '凭据']
      }
    ]
  }
]

export const tutorialFaqs = [
  { question: 'AI 创作一直停在生成中怎么办？', answer: '先测试 API Key 连通性并确认账号余额；刷新文章列表查看后台任务是否完成。仍无结果时缩短篇幅后重试，并把发生时间和文章标题提供给管理员。' },
  { question: '为什么检测任务没有立刻完成？', answer: '检测需要依次调用多个 AI 引擎，问题越多耗时越长。可以离开页面，任务会在后台继续，完成后通知中心会提示。' },
  { question: '为什么发布成功但 AI 还没有引用？', answer: '发布不等于立即收录。先检查页面可抓取性，再等待 AI 平台抓取和索引，通过收录检测和可见度复测观察变化。' },
  { question: '生成内容可以直接发布吗？', answer: '不建议。至少检查事实、来源、品牌口径、图片版权和产品细节，并运行引用预测；高风险行业必须由专业人员审核。' },
  { question: '成员为什么看不到部分菜单？', answer: '认证、成员、套餐、SSO、审计及部分集成仅对企业管理员开放，请管理员确认成员角色或代为操作。' },
  { question: 'Agent 内容交付链接打不开怎么办？', answer: '请使用系统展示的正式域名链接，不要使用服务器 IP 或 4000/8080 内部端口；先打开 llms.txt 验证公开入口，再确认文章已发布。' }
]
