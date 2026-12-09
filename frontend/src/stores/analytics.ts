import { defineStore } from 'pinia'
import { ref } from 'vue'
import { api } from '@/api/client'
import type { AgentPerformance, CategoryCount, MonthlyPoint, Overview, SlaStats } from '@/api/types'

export const useAnalyticsStore = defineStore('analytics', () => {
  const overview = ref<Overview | null>(null)
  const byCategory = ref<CategoryCount[]>([])
  const byAgent = ref<AgentPerformance[]>([])
  const monthly = ref<MonthlyPoint[]>([])
  const sla = ref<SlaStats | null>(null)
  const loading = ref(false)

  async function loadAll(): Promise<void> {
    loading.value = true
    try {
      const [o, c, a, m, s] = await Promise.all([
        api.get('/analytics/overview'),
        api.get('/analytics/by-category'),
        api.get('/analytics/by-agent'),
        api.get('/analytics/monthly'),
        api.get('/analytics/sla')
      ])
      overview.value = o.data
      byCategory.value = c.data
      byAgent.value = a.data
      monthly.value = m.data
      sla.value = s.data
    } finally {
      loading.value = false
    }
  }

  return { overview, byCategory, byAgent, monthly, sla, loading, loadAll }
})
