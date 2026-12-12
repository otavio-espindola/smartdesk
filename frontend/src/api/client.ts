import axios, { type AxiosRequestConfig } from 'axios'

export const api = axios.create({
  baseURL: '/api/v1',
  withCredentials: true
})

let accessToken: string | null = null
let authFailureHandler: (() => void) | null = null

export function setAccessToken(token: string | null): void {
  accessToken = token
}

export function getAccessToken(): string | null {
  return accessToken
}

export function setAuthFailureHandler(handler: () => void): void {
  authFailureHandler = handler
}

api.interceptors.request.use((config) => {
  if (accessToken) {
    config.headers.Authorization = `Bearer ${accessToken}`
  }
  return config
})

let refreshPromise: Promise<string | null> | null = null

export async function refreshAccessToken(): Promise<string | null> {
  try {
    const { data } = await axios.post('/api/v1/auth/refresh', {}, { withCredentials: true })
    setAccessToken(data.accessToken)
    return data.accessToken as string
  } catch {
    setAccessToken(null)
    return null
  }
}

interface RetryableConfig extends AxiosRequestConfig {
  _retry?: boolean
}

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const original = error.config as RetryableConfig | undefined
    const url = String(original?.url ?? '')
    if (
      error.response?.status === 401 &&
      original &&
      !original._retry &&
      !url.includes('/auth/')
    ) {
      original._retry = true
      refreshPromise = refreshPromise ?? refreshAccessToken().finally(() => { refreshPromise = null })
      const token = await refreshPromise
      if (token) {
        original.headers = { ...original.headers, Authorization: `Bearer ${token}` }
        return api(original)
      }
      authFailureHandler?.()
    }
    return Promise.reject(error)
  }
)

export function errorMessage(error: unknown): string {
  if (axios.isAxiosError(error)) {
    const data = error.response?.data
    if (typeof data === 'string' && data.trim()) {
      return data.trim() // ex.: "Invalid CORS request"
    }
    const body = data as { message?: string; details?: Record<string, string> } | undefined
    if (body?.details && Object.keys(body.details).length > 0) {
      return Object.values(body.details).join(' ')
    }
    if (body?.message) {
      return body.message
    }
    if (error.response?.status === 401) {
      return 'Sessão expirada. Entre novamente.'
    }
  }
  return 'Não foi possível concluir a operação. Tente novamente.'
}
