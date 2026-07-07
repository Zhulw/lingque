type RedirectQuery = string | null | (string | null)[] | undefined

export function getRedirectPath(redirect: RedirectQuery) {
  const target = Array.isArray(redirect) ? redirect[0] : redirect

  if (target && (target.startsWith('/workspace') || target.startsWith('/dashboard'))) {
    return target
  }

  return '/workspace/dashboard'
}
