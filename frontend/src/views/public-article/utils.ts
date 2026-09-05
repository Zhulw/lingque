export function formatDate(value?: string) {
  if (!value) return ''
  return value.replace('T', ' ').slice(0, 16)
}

function escapeHtml(value: string) {
  return value
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#039;')
}

function renderInlineMarkdown(value: string) {
  return value
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
    .replace(/`(.+?)`/g, '<code>$1</code>')
}

const IMAGE_PATTERN = /^!\[([^\]]*)\]\(([^)\s]+)\)$/

// 只有真实可访问的配图（已解析的 blob 或系统文件服务的 URL）才渲染 <img>，
// 其余（AI 幻觉的 /images/xxx.png、外链等）渲染为优雅占位，避免破图图标。
function isResolvableImage(src: string) {
  return src.startsWith('blob:') || src.startsWith('/api/v1/files/') || src.startsWith('data:')
}

function renderImageLine(line: string) {
  const match = line.match(IMAGE_PATTERN)
  if (!match) return null
  const alt = match[1]
  // escapeHtml 会把 URL 中的 & 转义为 &amp;，需还原避免带 query 的图片加载失败
  const src = match[2].replace(/&amp;/g, '&')
  if (!isResolvableImage(src)) {
    const label = alt || '配图'
    return `<figure class="content-image content-image-missing" title="配图暂不可用：${src}"><span class="content-image-placeholder">配图待生成</span><figcaption>${label}</figcaption></figure>`
  }
  return `<figure class="content-image"><img src="${src}" alt="${alt}" loading="lazy" /></figure>`
}

export function renderMarkdown(value?: string) {
  if (!value) return ''

  const lines = escapeHtml(value).split('\n')
  const html: string[] = []
  let inList = false
  let inOrderedList = false

  function closeLists() {
    if (inList) {
      html.push('</ul>')
      inList = false
    }
    if (inOrderedList) {
      html.push('</ol>')
      inOrderedList = false
    }
  }

  for (const rawLine of lines) {
    const line = rawLine.trim()

    if (!line) {
      closeLists()
      continue
    }

    const imageHtml = renderImageLine(line)
    if (imageHtml) {
      closeLists()
      html.push(imageHtml)
      continue
    }

    if (line.startsWith('### ')) {
      closeLists()
      html.push(`<h3>${renderInlineMarkdown(line.slice(4))}</h3>`)
      continue
    }

    if (line.startsWith('## ')) {
      closeLists()
      html.push(`<h2>${renderInlineMarkdown(line.slice(3))}</h2>`)
      continue
    }

    if (line.startsWith('# ')) {
      closeLists()
      html.push(`<h1>${renderInlineMarkdown(line.slice(2))}</h1>`)
      continue
    }

    if (/^-\s+/.test(line)) {
      if (!inList) {
        closeLists()
        html.push('<ul>')
        inList = true
      }
      html.push(`<li>${renderInlineMarkdown(line.replace(/^-\s+/, ''))}</li>`)
      continue
    }

    if (/^\d+\.\s+/.test(line)) {
      if (!inOrderedList) {
        closeLists()
        html.push('<ol>')
        inOrderedList = true
      }
      html.push(`<li>${renderInlineMarkdown(line.replace(/^\d+\.\s+/, ''))}</li>`)
      continue
    }

    closeLists()
    html.push(`<p>${renderInlineMarkdown(line)}</p>`)
  }

  closeLists()
  return html.join('')
}
