import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { api, refreshAccessToken, setAccessToken } from '@/api/client'
import type { Role, User } from '@/api/types'

export const useAuthStore = defineStore('auth', () => {
  const user = ref<User | null>(null)
  const initialized = ref(false)
  const loading = ref(false)
  let restorePromise: Promise<void> | null = null

  const isAuthenticated = computed(() => user.value !== null)
  const role = computed<Role | null>(() => user.value?.role ?? null)

  async function login(email: string, password: string): Promise<void> {
    loading.value = true
    try {
      const { data } = await api.post('/auth/login', { email, password })
      setAccessToken(data.accessToken)
      user.value = data.user
    } finally {
      loading.value = false
    }
  }

  async function register(name: string, email: string, password: string): Promise<void> {
    await api.post('/auth/register', { name, email, password })
    await login(email, password)
  }

  function restore(): Promise<void> {
    if (initialized.value) return Promise.resolve()
    if (restorePromise) return restorePromise
    restorePromise = (async () => {
      try {
        const token = await refreshAccessToken()
        if (token) {
          const { data } = await api.get('/auth/me')
          user.value = data
        }
      } catch {
        clear()
      } finally {
        initialized.value = true
        restorePromise = null
      }
    })()
    return restorePromise
  }

  async function logout(): Promise<void> {
    try {
      await api.post('/auth/logout')
    } catch {
      // segue com a limpeza local mesmo se o servidor não responder
    }
    clear()
  }

  function clear(): void {
    user.value = null
    setAccessToken(null)
  }

  return { user, initialized, loading, isAuthenticated, role, login, register, restore, logout, clear }
})
