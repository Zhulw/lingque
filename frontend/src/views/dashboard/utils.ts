export function toNumber(value: unknown, fallback = 0) {
  const num = Number(value)
  return Number.isFinite(num) ? num : fallback
}

export function getCurrentMonthDay() {
  const now = new Date()
  return `${now.getMonth() + 1}月${now.getDate()}日`
}

export function buildPolylinePoints(values: number[]) {
  const safeValues = values.length > 1 ? values : [0, 0]
  const width = 640
  const height = 220
  const padding = 24
  const max = Math.max(...safeValues, 100)
  const min = 0
  const step = width / (safeValues.length - 1)

  return safeValues
    .map((value, index) => {
      const x = index * step
      const ratio = (value - min) / (max - min || 1)
      const y = height - padding - ratio * (height - padding * 2)
      return `${x},${y}`
    })
    .join(' ')
}
