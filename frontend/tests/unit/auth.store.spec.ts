import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useAuthStore } from '@/stores/auth'
import * as client from '@/api/client'

vi.mock('@/api/client', () => ({
  api: { post: vi.fn(), get: vi.fn() },
  setAccessToken: vi.fn(),
  refreshAccessToken: vi.fn()
}))

const mocked = client as unknown as {
  api: { post: ReturnType<typeof vi.fn>; get: ReturnType<typeof vi.fn> }
  setAccessToken: ReturnType<typeof vi.fn>
  refreshAccessToken: ReturnType<typeof vi.fn>
}

const demoUser = {
  id: '1',
  name: 'Ana',
  email: 'ana@x.dev',
  role: 'ADMIN',
  active: true,
  createdAt: '2026-01-01T00:00:00Z'
}

describe('auth store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
  })

  it('login guarda o usuário e o access token', async () => {
    mocked.api.post.mockResolvedValue({ data: { accessToken: 'abc', user: demoUser } })

    const auth = useAuthStore()
    await auth.login('ana@x.dev', 'segredo')

    expect(auth.user?.name).toBe('Ana')
    expect(auth.isAuthenticated).toBe(true)
    expect(mocked.setAccessToken).toHaveBeenCalledWith('abc')
  })

  it('logout limpa o estado', async () => {
    mocked.api.post
      .mockResolvedValueOnce({ data: { accessToken: 'abc', user: demoUser } })
      .mockResolvedValueOnce({ data: {} })

    const auth = useAuthStore()
    await auth.login('ana@x.dev', 'segredo')
    await auth.logout()

    expect(auth.user).toBeNull()
    expect(mocked.setAccessToken).toHaveBeenLastCalledWith(null)
  })

  it('restore não autentica quando não há refresh válido', async () => {
    mocked.refreshAccessToken.mockResolvedValue(null)

    const auth = useAuthStore()
    await auth.restore()

    expect(auth.isAuthenticated).toBe(false)
    expect(auth.initialized).toBe(true)
  })
})
