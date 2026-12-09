<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import Button from 'primevue/button'
import Textarea from 'primevue/textarea'
import Dialog from 'primevue/dialog'
import StatusTag from '@/components/StatusTag.vue'
import PriorityTag from '@/components/PriorityTag.vue'
import MessageItem from '@/components/MessageItem.vue'
import AttachmentList from '@/components/AttachmentList.vue'
import { useTicketStore } from '@/stores/tickets'
import { errorMessage } from '@/api/client'
import { auditActionLabel, formatDateTime } from '@/utils/format'

const route = useRoute()
const store = useTicketStore()
const id = String(route.params.id)

const reply = ref('')
const sending = ref(false)
const error = ref('')
const showCancel = ref(false)
const cancelReason = ref('')
const fileInput = ref<HTMLInputElement | null>(null)

const ticket = computed(() => store.current?.ticket ?? null)
const canReply = computed(() => ticket.value && !['FECHADO', 'CANCELADO'].includes(ticket.value.status))
const canCancel = computed(() => ticket.value && !['FECHADO', 'CANCELADO'].includes(ticket.value.status))

onMounted(load)

async function load(): Promise<void> {
  try {
    await store.fetchOne(id)
    await store.fetchEvents(id)
  } catch (e) {
    error.value = errorMessage(e)
  }
}

async function send(): Promise<void> {
  if (!reply.value.trim()) return
  sending.value = true
  error.value = ''
  try {
    await store.addMessage(id, reply.value, 'PUBLICA')
    reply.value = ''
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    sending.value = false
  }
}

async function reopen(): Promise<void> {
  try {
    await store.reopen(id)
  } catch (e) {
    error.value = errorMessage(e)
  }
}

async function cancel(): Promise<void> {
  try {
    await store.changeStatus(id, 'CANCELADO', cancelReason.value)
    showCancel.value = false
    cancelReason.value = ''
  } catch (e) {
    error.value = errorMessage(e)
  }
}

async function onFile(event: Event): Promise<void> {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  try {
    await store.uploadAttachment(id, file, false)
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    input.value = ''
  }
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
            <span v-if="ticket.category" class="muted small">{{ ticket.category.name }}</span>
          </div>
        </div>
        <div class="meta-row" style="flex-direction: column; align-items: flex-end; gap: 4px">
          <span><i class="pi pi-clock" /> SLA: {{ formatDateTime(ticket.slaDueAt) }}</span>
          <span>Aberto em {{ formatDateTime(ticket.createdAt) }}</span>
          <span v-if="ticket.assignee"><i class="pi pi-user" /> {{ ticket.assignee.name }}</span>
        </div>
      </div>

      <div class="card">
        <div class="card-header">
          <h2>Descrição</h2>
        </div>
        <p style="white-space: pre-wrap; margin: 0; line-height: 1.6">{{ store.current?.description }}</p>
      </div>

      <div class="grid-2">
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

          <div v-if="canReply" class="composer" style="margin-top: 16px">
            <Textarea v-model="reply" rows="4" auto-resize placeholder="Escreva uma mensagem..." />
            <div class="composer-actions">
              <Button label="Enviar" icon="pi pi-send" :loading="sending" :disabled="!reply.trim()" @click="send" />
              <Button label="Anexar arquivo" icon="pi pi-paperclip" text @click="fileInput?.click()" />
              <input ref="fileInput" type="file" class="hidden" @change="onFile" />
            </div>
          </div>
        </div>

        <div class="side-stack">
          <div class="card">
            <div class="card-header">
              <h2>Anexos</h2>
            </div>
            <AttachmentList :attachments="store.current?.attachments ?? []" />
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
                <div class="muted small">{{ formatDateTime(event.createdAt) }}</div>
              </div>
            </div>
          </div>

          <div class="card">
            <div class="card-header">
              <h2>Ações</h2>
            </div>
            <div class="toolbar">
              <Button v-if="store.current?.canReopen" label="Reabrir chamado" icon="pi pi-refresh" outlined @click="reopen" />
              <Button v-if="canCancel" label="Cancelar chamado" icon="pi pi-times" severity="danger" text @click="showCancel = true" />
              <span v-if="!store.current?.canReopen && !canCancel" class="muted small">Nenhuma ação disponível.</span>
            </div>
          </div>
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
        <Button label="Confirmar cancelamento" severity="danger" icon="pi pi-times" :disabled="!cancelReason.trim()" @click="cancel" />
      </template>
    </Dialog>
  </div>
</template>
