import type { MediaCreateRequest, MediaOutlet } from '@/api/media'

export function createDefaultMediaForm(): MediaCreateRequest {
  return {
    code: '',
    name: '',
    category: 'PAID_OFFICIAL',
    region: '',
    price: 0,
    deliveryTime: '',
    notes: '',
    isAvailable: true
  }
}

export function mediaToForm(media: MediaOutlet): MediaCreateRequest {
  return {
    code: media.code,
    name: media.name,
    category: media.category,
    region: media.region,
    price: media.price,
    deliveryTime: media.deliveryTime,
    notes: media.notes,
    isAvailable: media.isAvailable
  }
}

export function splitTags(value: string) {
  return value
    .split(',')
    .map((tag) => tag.trim())
    .filter(Boolean)
}
