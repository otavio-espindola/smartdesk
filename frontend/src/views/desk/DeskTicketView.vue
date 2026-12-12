<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { useToast } from 'primevue/usetoast'
import Button from 'primevue/button'
import Select from 'primevue/select'
import Textarea from 'primevue/textarea'
import Dialog from 'primevue/dialog'
import Tag from 'primevue/tag'
import StatusTag from '@/components/StatusTag.vue'
import PriorityTag from '@/components/PriorityTag.vue'
import MessageItem from '@/components/MessageItem.vue'
import AttachmentList from '@/components/AttachmentList.vue'
import AiPanel from '@/components/AiPanel.vue'
import { api, errorMessage } from '@/api/client'
import { useAuthStore } from '@/stores/auth'
import { useTicketStore } from '@/stores/tickets'
import type { Category, PageResponse, TicketEvent, TicketPriority, TicketStatus, User } from '@/api/types'
import { auditActionLabel, formatDateTime, priorityLabels, statusLabels } from '@/utils/format'

const route = useRoute()
const id = String(route.params.id)
const store = useTicketStore()
const auth = useAuthStore()
const toast = useToast()

const categories = ref<Category[]>([])
const selectedCategory = ref<string | null>(null)
const selectedPriority = ref<TicketPriority | null>(null)
const reply = ref('')
const visibility = ref<'PUBLICA' | 'INTERNA'>('PUBLICA')
const sending = ref(false)
const saving = ref(false)
const error = ref('')
const showCancel = ref(false)
const cancelReason = ref('')
const fileInput = ref<HTMLInputElement | null>(null)
const staff = ref<User[]>([])
const selectedAssignee = ref<string | null>(null)

const ticket = computed(() => store.current?.ticket ?? null)
const isAdmin = computed(() => auth.user?.role === 'ADMIN')
const priorityOptions = (Object.entries(priorityLabels) as [TicketPriority, string][])
  .map(([value, label]) => ({ label, value }))
const visibilityOptions = [
  { label: 'Resposta pública', value: 'PUBLICA' },
  { label: 'Nota interna', value: 'INTERNA' }
]

onMounted(async () => {
  await load()
  await loadStaff()
})

async function load(): Promise<void> {
  try {
    await store.fetchOne(id)
    await store.fetchEvents(id)
    selectedCategory.value = store.current?.ticket.category?.id ?? null
    selectedPriority.value = store.current?.ticket.priority ?? null
    selectedAssignee.value = store.current?.ticket.assignee?.id ?? null
  } catch (e) {
    error.value = errorMessage(e)
  }
  if (categories.value.length === 0) {
    try {
      categories.value = (await api.get<Category[]>('/categories')).data
    } catch {
      // a lista de categorias pode ficar vazia sem impedir o atendimento
    }
  }
}

async function loadStaff(): Promise<void> {
  if (!isAdmin.value) {
    return
  }
  try {
    const { data } = await api.get<PageResponse<User>>('/admin/users', {
      params: { active: true, size: 200, sort: 'name' }
    })
    staff.value = data.content.filter((user) => user.role !== 'CLIENTE')
  } catch {
    // a atribuição continua disponível para o próprio admin
  }
}

async function execute(action: () => Promise<void>, summary: string): Promise<void> {
  error.value = ''
  try {
    await action()
    toast.add({ severity: 'success', summary, life: 2500 })
    await load()
  } catch (e) {
    error.value = errorMessage(e)
  }
}

function assume(): Promise<void> {
  return execute(() => store.assign(id), 'Chamado assumido')
}

function assignTo(): Promise<void> {
  return execute(() => store.assign(id, selectedAssignee.value), 'Responsável atualizado')
}

function setStatus(status: TicketStatus): Promise<void> {
  return execute(() => store.changeStatus(id, status), 'Estado atualizado')
}

function reopen(): Promise<void> {
  return execute(() => store.reopen(id), 'Chamado reaberto')
}

async function saveMeta(): Promise<void> {
  saving.value = true
  try {
    await execute(
      () => store.update(id, { categoryId: selectedCategory.value, priority: selectedPriority.value }),
      'Chamado atualizado'
    )
  } finally {
    saving.value = false
  }
}

async function send(): Promise<void> {
  if (!reply.value.trim()) return
  sending.value = true
  error.value = ''
  try {
    await store.addMessage(id, reply.value, visibility.value)
    reply.value = ''
    toast.add({ severity: 'success', summary: 'Mensagem enviada', life: 2000 })
    await store.fetchEvents(id)
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    sending.value = false
  }
}

async function cancel(): Promise<void> {
  error.value = ''
  try {
    await store.changeStatus(id, 'CANCELADO', cancelReason.value)
    showCancel.value = false
    cancelReason.value = ''
    toast.add({ severity: 'success', summary: 'Chamado cancelado', life: 2500 })
    await load()
  } catch (e) {
    error.value = errorMessage(e)
  }
}

async function onFile(event: Event): Promise<void> {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  try {
    await store.uploadAttachment(id, file, visibility.value === 'INTERNA')
    toast.add({ severity: 'success', summary: 'Anexo enviado', life: 2000 })
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    input.value = ''
  }
}

function onUseReply(body: string): void {
  reply.value = body
  visibility.value = 'PUBLICA'
}

function detail(event: TicketEvent, field: string): string {
  const value = event.details[field]
  return value === undefined || value === null ? '' : String(value)
}
</script>

<template>
  <div class="page-stack">
    <div v-if="error" class="card" style="border-color: #fecaca; color: var(--sd-danger)">{{ error }}</div>

    <template v-if="ticket">
      <div class="card ticket-hero">
        <div>
          <div class="protocol">{{ ticket.protocol }}</div>
          <h2>{{ ticket.title }}</h2>
          <div class="tag-row">
            <StatusTag :status="ticket.status" />
            <PriorityTag :priority="ticket.priority" />
            <Tag v-if="ticket.overdue" value="SLA estourado" severity="danger" />
            <span v-if="ticket.category" class="muted small">{{ ticket.category.name }}</span>
          </div>
        </div>
        <div class="meta-row" style="flex-direction: column; align-items: flex-end; gap: 4px">
          <span><i class="pi pi-clock" /> SLA: {{ formatDateTime(ticket.slaDueAt) }}</span>
          <span>Aberto em {{ formatDateTime(ticket.createdAt) }}</span>
          <span v-if="ticket.assignee"><i class="pi pi-user" /> {{ ticket.assignee.name }}</span>
        </div>
      </div>

      <div class="detail-grid">
        <div class="page-stack">
          <div class="card">
            <div class="card-header">
              <h2>Descrição</h2>
            </div>
            <p style="white-space: pre-wrap; margin: 0; line-height: 1.6">{{ store.current?.description }}</p>
          </div>

          <div class="card">
            <div class="card-header">
              <h2>Conversa</h2>
              <span class="muted small">{{ store.current?.messages.length ?? 0 }} mensagem(ns)</span>
            </div>
            <div v-if="!store.current?.messages.length" class="empty">
              <i class="pi pi-comments" />
              Nenhuma mensagem ainda.
            </div>
            <div class="message-list">
              <MessageItem v-for="message in store.current?.messages" :key="message.id" :message="message" />
            </div>

            <div class="composer" style="margin-top: 16px">
              <div class="toolbar">
                <Select v-model="visibility" :options="visibilityOptions" option-label="label"
                        option-value="value" style="min-width: 180px" />
                <span class="muted small">Notas internas não aparecem para o cliente.</span>
              </div>
              <Textarea v-model="reply" rows="4" auto-resize placeholder="Escreva a resposta ou nota interna..." />
              <div class="composer-actions">
                <Button label="Enviar" icon="pi pi-send" :loading="sending" :disabled="!reply.trim()" @click="send" />
                <Button label="Anexar arquivo" icon="pi pi-paperclip" text @click="fileInput?.click()" />
                <input ref="fileInput" type="file" class="hidden" @change="onFile" />
              </div>
            </div>
          </div>

          <div class="card">
            <div class="card-header">
              <h2>Histórico</h2>
            </div>
            <div v-if="store.events.length === 0" class="muted small">Nenhum evento registrado.</div>
            <div v-for="event in store.events" :key="event.id" class="attachment-row">
              <i class="pi pi-history" />
              <div style="flex: 1; min-width: 0">
                <div>{{ auditActionLabel(event.action) }}</div>
                <div class="muted small">
                  {{ event.actorName ?? 'Sistema' }} · {{ formatDateTime(event.createdAt) }}
                  <span v-if="detail(event, 'reason')"> · “{{ detail(event, 'reason') }}”</span>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="side-stack">
          <div class="card">
            <div class="card-header">
              <h2>Dados do chamado</h2>
            </div>
            <div class="field" style="margin-bottom: 12px">
              <label>Solicitante</label>
              <div>{{ ticket.requester.name }}</div>
            </div>
            <div class="field" style="margin-bottom: 12px">
              <label for="assignee">Responsável</label>
              <div v-if="isAdmin" class="toolbar">
                <Select id="assignee" v-model="selectedAssignee" :options="staff" option-label="name"
                        option-value="id" placeholder="Sem responsável" show-clear style="flex: 1" />
                <Button label="Atribuir" icon="pi pi-user-edit" size="small" @click="assignTo" />
              </div>
              <div v-else>{{ ticket.assignee?.name ?? 'Não atribuído' }}</div>
            </div>
            <div class="field" style="margin-bottom: 12px">
              <label for="category">Categoria</label>
              <Select id="category" v-model="selectedCategory" :options="categories" option-label="name"
                      option-value="id" show-clear />
            </div>
            <div class="field" style="margin-bottom: 14px">
              <label for="priority">Prioridade</label>
              <Select id="priority" v-model="selectedPriority" :options="priorityOptions" option-label="label"
                      option-value="value" />
            </div>
            <Button label="Salvar alterações" icon="pi pi-check" size="small" :loading="saving" @click="saveMeta" />
          </div>

          <div class="card">
            <div class="card-header">
              <h2>SLA e ações</h2>
            </div>
            <div class="tag-row" style="margin-bottom: 12px">
              <Tag v-if="ticket.overdue" value="Atrasado" severity="danger" />
              <span class="muted small">Prazo: {{ formatDateTime(ticket.slaDueAt) }}</span>
            </div>
            <div class="toolbar">
              <Button v-if="!ticket.assignee" label="Assumir chamado" icon="pi pi-user-plus" size="small" @click="assume" />
              <Button v-if="ticket.status === 'EM_ATENDIMENTO'" label="Aguardando cliente" icon="pi pi-hourglass"
                      size="small" outlined @click="setStatus('AGUARDANDO_CLIENTE')" />
              <Button v-if="ticket.status === 'AGUARDANDO_CLIENTE'" label="Retomar" icon="pi pi-play"
                      size="small" outlined @click="setStatus('EM_ATENDIMENTO')" />
              <Button v-if="ticket.status === 'EM_ATENDIMENTO' || ticket.status === 'AGUARDANDO_CLIENTE'"
                      label="Resolver" icon="pi pi-check-circle" size="small" severity="success" outlined
                      @click="setStatus('RESOLVIDO')" />
              <Button v-if="ticket.status === 'RESOLVIDO'" label="Fechar" icon="pi pi-lock" size="small"
                      @click="setStatus('FECHADO')" />
              <Button v-if="store.current?.canReopen" label="Reabrir"
                      icon="pi pi-refresh" size="small" severity="warn" outlined @click="reopen" />
              <Button v-if="isAdmin && ticket.status !== 'FECHADO' && ticket.status !== 'CANCELADO'"
                      label="Cancelar" icon="pi pi-times" size="small" severity="danger" text
                      @click="showCancel = true" />
            </div>
          </div>

          <div class="card">
            <div class="card-header">
              <h2>Anexos</h2>
            </div>
            <AttachmentList :attachments="store.current?.attachments ?? []" />
          </div>

          <AiPanel :ticket-id="id" @use-reply="onUseReply" @changed="load" />
        </div>
      </div>
    </template>

    <div v-else class="card muted">Carregando chamado...</div>

    <Dialog v-model:visible="showCancel" header="Cancelar chamado" :style="{ width: '420px' }" modal>
      <div class="field">
        <label for="cancel-reason">Motivo do cancelamento</label>
        <Textarea id="cancel-reason" v-model="cancelReason" rows="3" auto-resize placeholder="Explique brevemente o motivo" />
      </div>
      <template #footer>
        <Button label="Voltar" severity="secondary" text @click="showCancel = false" />
        <Button label="Confirmar cancelamento" severity="danger" icon="pi pi-times"
                :disabled="!cancelReason.trim()" @click="cancel" />
      </template>
    </Dialog>
  </div>
</template>
