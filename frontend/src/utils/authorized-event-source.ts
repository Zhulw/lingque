import { getToken } from '@/api/request'

type EventListener = (event: MessageEvent<string>) => void

export class AuthorizedEventSource {
  onopen: ((event: Event) => void) | null = null
  onerror: ((event: Event) => void) | null = null

  private readonly controller = new AbortController()
  private readonly listeners = new Map<string, Set<EventListener>>()
  private readonly url: string
  private closed = false

  constructor(url: string) {
    this.url = url
    void this.connect()
  }

  addEventListener(type: string, listener: EventListener) {
    const listeners = this.listeners.get(type) || new Set<EventListener>()
    listeners.add(listener)
    this.listeners.set(type, listeners)
  }

  close() {
    this.closed = true
    this.controller.abort()
    this.listeners.clear()
  }

  private async connect() {
    try {
      const token = getToken()
      const response = await fetch(this.url, {
        method: 'GET',
        headers: {
          Accept: 'text/event-stream',
          ...(token ? { Authorization: `Bearer ${token}` } : {})
        },
        cache: 'no-store',
        credentials: 'same-origin',
        signal: this.controller.signal
      })

      if (!response.ok || !response.body) {
        throw new Error(`实时进度连接失败（HTTP ${response.status}）`)
      }

      this.onopen?.(new Event('open'))
      await this.readStream(response.body)

      if (!this.closed) {
        this.onerror?.(new Event('error'))
      }
    } catch (error) {
      if (this.closed || (error instanceof DOMException && error.name === 'AbortError')) return
      this.onerror?.(new Event('error'))
    }
  }

  private async readStream(stream: ReadableStream<Uint8Array>) {
    const reader = stream.getReader()
    const decoder = new TextDecoder()
    let buffer = ''

    while (!this.closed) {
      const { done, value } = await reader.read()
      if (done) break

      buffer += decoder.decode(value, { stream: true })
      let separator = buffer.match(/\r?\n\r?\n/)

      while (separator?.index !== undefined) {
        const block = buffer.slice(0, separator.index)
        buffer = buffer.slice(separator.index + separator[0].length)
        this.dispatch(block)
        separator = buffer.match(/\r?\n\r?\n/)
      }
    }
  }

  private dispatch(block: string) {
    let eventType = 'message'
    const data: string[] = []

    for (const line of block.split(/\r?\n/)) {
      if (!line || line.startsWith(':')) continue
      if (line.startsWith('event:')) {
        eventType = line.slice(6).trim() || 'message'
      } else if (line.startsWith('data:')) {
        data.push(line.slice(5).trimStart())
      }
    }

    if (!data.length) return

    const event = new MessageEvent<string>(eventType, { data: data.join('\n') })
    this.listeners.get(eventType)?.forEach((listener) => listener(event))
  }
}
