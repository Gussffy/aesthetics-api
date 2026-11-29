const baseUrl = (import.meta.env.VITE_API_BASE_URL || '/api').replace(/\/$/, '')

export class ApiError extends Error {
  constructor(status, message) {
    super(message || ({
      400: 'Confira os dados informados.',
      401: 'Entre na sua conta para continuar.',
      403: 'Sua conta não tem acesso a esta ação.',
      404: 'Registro não encontrado.',
      409: 'Houve um conflito com os dados atuais. Atualize e tente novamente.',
    }[status] || 'Não foi possível completar a solicitação. Tente novamente.'))
    this.status = status
  }
}

export async function request(path, { method = 'GET', body, headers: extraHeaders, signal } = {}) {
  const headers = { Accept: 'application/json' }
  if (body) headers['Content-Type'] = 'application/json'

  const response = await fetch(`${baseUrl}${path}`, {
    method,
    headers: { ...headers, ...extraHeaders },
    credentials: 'same-origin',
    body: body ? JSON.stringify(body) : undefined,
    signal,
  })
  if (!response.ok) {
    const type = response.headers.get('Content-Type') || ''
    const detail = response.status < 500 && type.startsWith('text/plain') ? await response.text() : undefined
    throw new ApiError(response.status, detail)
  }
  const text = await response.text()
  return text ? JSON.parse(text) : undefined
}

export async function mutate(path, body, method = 'POST') {
  const { headerName, token } = await request('/web/auth/csrf')
  return request(path, { method, headers: { [headerName]: token }, body })
}

export function login(email, password) {
  return mutate('/web/auth/session', { email, password })
}

export function getSession(signal) {
  return request('/web/auth/session', { signal })
}

export function logout() {
  return mutate('/web/auth/logout')
}

export async function getAgenda(signal) {
  const appointments = await request('/web/appointments/agenda', { signal })
  if (!Array.isArray(appointments)) throw new Error('Resposta da agenda inválida')
  return appointments
}
