type RedirectQuery = string | null | (string | null)[] | undefined
export type LoginRole = 'PLATFORM_ADMIN' | 'TENANT_ADMIN' | 'TENANT_MEMBER' | 'UNKNOWN'

export function normalizeLoginRole(role?: string): LoginRole {
  const value = String(role || '').trim().toUpperCase().replace(/-/g, '_')

  if (value === 'PLATFORM_ADMIN') return 'PLATFORM_ADMIN'
  if (value === 'TENANT_ADMIN' || value === 'CLIENT' || value === 'ADMIN') {
    return 'TENANT_ADMIN'
  }
  if (value === 'TENANT_MEMBER' || value === 'MEMBER') return 'TENANT_MEMBER'

  return 'UNKNOWN'
}

export function getRoleHome(role?: string) {
  return normalizeLoginRole(role) === 'PLATFORM_ADMIN'
    ? '/platform/certifications'
    : '/workspace/dashboard'
}

export function getRedirectPath(redirect: RedirectQuery, role?: string) {
  const target = Array.isArray(redirect) ? redirect[0] : redirect
  const normalizedRole = normalizeLoginRole(role)

  if (target && normalizedRole === 'PLATFORM_ADMIN' && target.startsWith('/platform')) {
    return target
  }
  if (
    target
    && normalizedRole !== 'PLATFORM_ADMIN'
    && (target.startsWith('/workspace') || target.startsWith('/dashboard'))
  ) {
    return target
  }

  return getRoleHome(role)
}
