import { defineStore } from 'pinia'
import { reactive, ref } from 'vue'
import { api } from '@/api/client'
import type {
  Attachment,
  MessageVisibility,
  PageResponse,
  TicketDetail,
  TicketEvent,
  TicketPriority,
  TicketStatus,
  TicketSummary
} from '@/api/types'

export const useTicketStore = defineStore('tickets', () => {
  const list = ref<TicketSummary[]>([])
  const total = ref(0)
  const loading = ref(false)
  const current = ref<TicketDetail | null>(null)
  const events = ref<TicketEvent[]>([])

  const filters = reactive({
    status: null as TicketStatus | null,
    priority: null as TicketPriority | null,
    search: '',
    overdue: false,
    page: 1,
    size: 10
  })

  async function fetchList(): Promise<void> {
    loading.value = true
    try {
      const params: Record<string, unknown> = {
        page: filters.page - 1,
        size: filters.size,
        sort: 'createdAt,desc'
      }
      if (filters.status) params.status = filters.status
      if (filters.priority) params.priority = filters.priority
      if (filters.search.trim()) params.search = filters.search.trim()
      if (filters.overdue) params.overdue = true
      const { data } = await api.get<PageResponse<TicketSummary>>('/tickets', { params })
      list.value = data.content
      total.value = data.totalElements
    } finally {
      loading.value = false
    }
  }

  async function fetchOne(id: string): Promise<void> {
    const { data } = await api.get<TicketDetail>(`/tickets/${id}`)
    current.value = data
  }

  async function fetchEvents(id: string): Promise<void> {
    const { data } = await api.get<TicketEvent[]>(`/tickets/${id}/events`)
    events.value = data
  }

  async function create(payload: {
    title: string
    description: string
    categoryId?: string | null
    priority?: TicketPriority | null
  }): Promise<TicketDetail> {
    const { data } = await api.post<TicketDetail>('/tickets', payload)
    return data
  }

  async function addMessage(id: string, body: string, visibility: MessageVisibility): Promise<void> {
    await api.post(`/tickets/${id}/messages`, { body, visibility })
    await fetchOne(id)
  }

  async function uploadAttachment(id: string, file: File, internal = false): Promise<void> {
    const form = new FormData()
    form.append('file', file)
    await api.post(`/tickets/${id}/attachments`, form, { params: { internal } })
    await fetchOne(id)
  }

  async function assign(id: string, assigneeId?: string | null): Promise<void> {
    await api.post(`/tickets/${id}/assign`, assigneeId ? { assigneeId } : {})
    await fetchOne(id)
  }

  async function changeStatus(id: string, status: TicketStatus, reason?: string): Promise<void> {
    await api.post(`/tickets/${id}/status`, { status, reason })
    await fetchOne(id)
  }

  async function reopen(id: string): Promise<void> {
    await api.post(`/tickets/${id}/reopen`)
    await fetchOne(id)
  }

  async function update(id: string, payload: Record<string, unknown>): Promise<void> {
    await api.patch(`/tickets/${id}`, payload)
    await fetchOne(id)
  }

  async function downloadAttachment(attachment: Attachment): Promise<void> {
    const { data } = await api.get(`/attachments/${attachment.id}`, { responseType: 'blob' })
    const url = URL.createObjectURL(data as Blob)
    const link = document.createElement('a')
    link.href = url
    link.download = attachment.originalName
    link.click()
    URL.revokeObjectURL(url)
  }

  function reset(): void {
    list.value = []
    total.value = 0
    current.value = null
    events.value = []
    filters.page = 1
  }

  return {
    list, total, loading, current, events, filters,
    fetchList, fetchOne, fetchEvents, create, addMessage, uploadAttachment,
    assign, changeStatus, reopen, update, downloadAttachment, reset
  }
})
