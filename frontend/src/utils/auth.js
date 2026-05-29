export function resolveHomeRoute(role) {
  return role === 'ADMIN' ? '/admin/dashboard' : '/graphrag'
}

export function normalizeRole(role) {
  return role === 'ADMIN' ? 'ADMIN' : 'USER'
}

export function resolveEntryRoute(role, entryType) {
  if (entryType === 'admin' && normalizeRole(role) === 'ADMIN') {
    return '/admin/dashboard'
  }

  return '/graphrag'
}

export function canEnterAdmin(role, entryType) {
  if (entryType !== 'admin') {
    return true
  }

  return normalizeRole(role) === 'ADMIN'
}
