const UUID_IMAGE_FILE = '[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(?:png|jpg)'
const STORAGE_KEY_PATTERN = new RegExp(`^upload://(${UUID_IMAGE_FILE})$`, 'i')
const IMAGE_API_PATH_PATTERN = new RegExp(`/api/upload/image/(${UUID_IMAGE_FILE})$`, 'i')
const LEGACY_IMAGE_PATH_PATTERN = new RegExp(`/upload/images/(${UUID_IMAGE_FILE})$`, 'i')
const BASE_URL = import.meta.env.BASE_URL.endsWith('/')
  ? import.meta.env.BASE_URL
  : `${import.meta.env.BASE_URL}/`

function getSameOriginPath(value) {
  if (value.startsWith('/')) {
    return value.split(/[?#]/, 1)[0]
  }

  if (!/^https?:\/\//i.test(value) || typeof window === 'undefined') {
    return null
  }

  try {
    const parsed = new URL(value)
    return parsed.origin === window.location.origin ? parsed.pathname : null
  } catch {
    return null
  }
}

export function toUploadStorageKey(value) {
  const source = String(value ?? '').trim()
  const storageKeyMatch = source.match(STORAGE_KEY_PATTERN)
  if (storageKeyMatch) {
    return `upload://${storageKeyMatch[1].toLowerCase()}`
  }

  const sameOriginPath = getSameOriginPath(source)
  const fileName = sameOriginPath?.match(IMAGE_API_PATH_PATTERN)?.[1]
    || sameOriginPath?.match(LEGACY_IMAGE_PATH_PATTERN)?.[1]
  return fileName ? `upload://${fileName.toLowerCase()}` : source
}

export function resolveUploadUrl(value) {
  const source = String(value ?? '').trim()
  if (!source) {
    return ''
  }

  const storageKeyMatch = source.match(STORAGE_KEY_PATTERN)
  if (storageKeyMatch) {
    return `${BASE_URL}api/upload/image/${storageKeyMatch[1].toLowerCase()}`
  }

  const sameOriginPath = getSameOriginPath(source)
  const apiFileName = sameOriginPath?.match(IMAGE_API_PATH_PATTERN)?.[1]
  if (apiFileName) {
    return `${BASE_URL}api/upload/image/${apiFileName.toLowerCase()}`
  }

  const legacyFileName = sameOriginPath?.match(LEGACY_IMAGE_PATH_PATTERN)?.[1]
  if (legacyFileName) {
    return `${BASE_URL}upload/images/${legacyFileName.toLowerCase()}`
  }

  return source
}
