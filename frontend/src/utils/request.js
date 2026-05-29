function redirectToLogin() {
  localStorage.removeItem('token')
  localStorage.removeItem('role')
  localStorage.removeItem('username')
  if (window.location.pathname !== '/login') {
    window.location.href = '/login'
  }
}

const HTML_LIKE_PATTERN = /<\/?[a-z][\s\S]*>/i

export function sanitizeErrorMessage(message, fallback = '服务暂时不可用，请稍后重试') {
  if (!message || typeof message !== 'string') {
    return fallback
  }

  const normalized = message.replace(/\s+/g, ' ').trim()
  if (!normalized) {
    return fallback
  }

  if (HTML_LIKE_PATTERN.test(normalized) || normalized.includes('Whitelabel Error Page')) {
    return fallback
  }

  if (normalized.length > 160) {
    return `${normalized.slice(0, 160)}...`
  }

  return normalized
}

export function normalizeClientError(error, fallback = '服务暂时不可用，请稍后重试') {
  if (!error) {
    return fallback
  }

  return sanitizeErrorMessage(error.message, fallback)
}

async function extractErrorMessage(response) {
  const statusFallback = response.status >= 500
    ? '服务暂时不可用，请稍后重试'
    : `请求失败，状态码：${response.status}`

  try {
    const payload = await response.clone().json()
    if (payload?.msg) {
      return sanitizeErrorMessage(payload.msg, statusFallback)
    }
  } catch {
    // ignore json parse failure
  }

  try {
    const text = await response.clone().text()
    if (text) {
      return sanitizeErrorMessage(text, statusFallback)
    }
  } catch {
    // ignore text parse failure
  }

  return statusFallback
}

function handleAuthError(response) {
  if (response.status === 401) {
    redirectToLogin()
    throw new Error('登录状态已失效，请重新登录')
  }

  if (response.status === 403) {
    throw new Error('当前账号无权限访问该功能')
  }
}

export async function request(url, options = {}) {
  const token = localStorage.getItem('token')
  const headers = new Headers(options.headers || {})

  if (token) {
    headers.set('Authorization', `Bearer ${token}`)
  }

  if (options.body && !headers.has('Content-Type') && !(options.body instanceof FormData)) {
    headers.set('Content-Type', 'application/json')
  }

  const response = await fetch(url, {
    ...options,
    headers,
  })

  handleAuthError(response)

  if (!response.ok) {
    throw new Error(await extractErrorMessage(response))
  }

  return response
}

export async function requestJson(url, options = {}) {
  const response = await request(url, options)
  return response.json()
}

export async function createSseRequest(url, payload, options = {}) {
  const token = localStorage.getItem('token')
  const headers = new Headers(options.headers || {})

  headers.set('Accept', 'text/event-stream')
  headers.set('Content-Type', 'application/json')

  if (token) {
    headers.set('Authorization', `Bearer ${token}`)
  }

  const response = await fetch(url, {
    method: 'POST',
    ...options,
    headers,
    body: JSON.stringify(payload),
  })

  handleAuthError(response)

  if (!response.ok) {
    throw new Error(await extractErrorMessage(response))
  }

  return response
}
