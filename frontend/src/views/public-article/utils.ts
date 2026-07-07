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

    if (/^-\\s+/.test(line)) {
      if (!inList) {
        closeLists()
        html.push('<ul>')
        inList = true
      }
      html.push(`<li>${renderInlineMarkdown(line.replace(/^-\\s+/, ''))}</li>`)
      continue
    }

    if (/^\\d+\\.\\s+/.test(line)) {
      if (!inOrderedList) {
        closeLists()
        html.push('<ol>')
        inOrderedList = true
      }
      html.push(`<li>${renderInlineMarkdown(line.replace(/^\\d+\\.\\s+/, ''))}</li>`)
      continue
    }

    closeLists()
    html.push(`<p>${renderInlineMarkdown(line)}</p>`)
  }

  closeLists()
  return html.join('')
}
