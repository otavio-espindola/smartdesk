<script setup lang="ts">
import { onMounted, ref } from 'vue'
import Button from 'primevue/button'
import Tag from 'primevue/tag'
import { api, errorMessage } from '@/api/client'
import type { AiSuggestion, AiSuggestionKind } from '@/api/types'
import { aiKindLabels } from '@/utils/format'

const props = defineProps<{ ticketId: string }>()
const emit = defineEmits<{
  (e: 'use-reply', body: string): void
  (e: 'changed'): void
}>()

const suggestions = ref<AiSuggestion[]>([])
const running = ref<AiSuggestionKind | null>(null)
const error = ref<string | null>(null)

const endpoints: Record<AiSuggestionKind, string> = {
  CLASSIFICACAO: 'classify',
  PRIORIDADE: 'priority',
  RESPOSTA: 'reply',
  RESUMO: 'summary'
}

const statusSeverity: Record<string, 'success' | 'info' | 'secondary' | 'warn' | 'danger' | 'contrast'> = {
  PENDENTE: 'info',
  ACEITA: 'success',
  REJEITADA: 'secondary',
  INVALIDA: 'danger'
}

async function load(): Promise<void> {
  try {
    const { data } = await api.get<AiSuggestion[]>(`/tickets/${props.ticketId}/ai/suggestions`)
    suggestions.value = data
  } catch (e) {
    error.value = errorMessage(e)
  }
}

async function run(kind: AiSuggestionKind): Promise<void> {
  running.value = kind
  error.value = null
  try {
    await api.post(`/tickets/${props.ticketId}/ai/${endpoints[kind]}`)
    await load()
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    running.value = null
  }
}

async function decide(suggestion: AiSuggestion, action: 'accept' | 'reject'): Promise<void> {
  error.value = null
  try {
    const { data } = await api.post(`/ai/suggestions/${suggestion.id}/${action}`)
    if (action === 'accept' && suggestion.kind === 'RESPOSTA') {
      emit('use-reply', String(data.payload?.body ?? ''))
    }
    if (action === 'accept' && (suggestion.kind === 'CLASSIFICACAO' || suggestion.kind === 'PRIORIDADE')) {
      emit('changed')
    }
    await load()
  } catch (e) {
    error.value = errorMessage(e)
  }
}

function stringField(suggestion: AiSuggestion, field: string): string {
  const value = suggestion.payload[field]
  return value === null || value === undefined ? '' : String(value)
}

function keyPoints(suggestion: AiSuggestion): string[] {
  const value = suggestion.payload.keyPoints
  return Array.isArray(value) ? value.map(String) : []
}

function confidence(suggestion: AiSuggestion): string {
  const value = Number(suggestion.payload.confidence)
  return Number.isFinite(value) ? `${Math.round(value * 100)}%` : ''
}

onMounted(load)
</script>

<template>
  <div class="card ai-panel">
    <div class="card-header">
      <div>
        <h2>Assistente de IA</h2>
        <p class="sub">Sugestões precisam da sua aprovação antes de valer.</p>
      </div>
    </div>

    <div class="ai-actions">
      <Button label="Classificar" icon="pi pi-tags" size="small" outlined
              :loading="running === 'CLASSIFICACAO'" @click="run('CLASSIFICACAO')" />
      <Button label="Urgência" icon="pi pi-exclamation-triangle" size="small" outlined
              :loading="running === 'PRIORIDADE'" @click="run('PRIORIDADE')" />
      <Button label="Sugerir resposta" icon="pi pi-comment" size="small" outlined
              :loading="running === 'RESPOSTA'" @click="run('RESPOSTA')" />
      <Button label="Resumir" icon="pi pi-align-left" size="small" outlined
              :loading="running === 'RESUMO'" @click="run('RESUMO')" />
    </div>

    <div v-if="error" class="form-error" style="margin-bottom: 10px">{{ error }}</div>

    <div v-if="suggestions.length === 0" class="empty">
      <i class="pi pi-sparkles" />
      Nenhuma sugestão ainda. Use um dos botões acima.
    </div>

    <div v-for="suggestion in suggestions.slice(0, 8)" :key="suggestion.id" class="ai-card">
      <div class="ai-card-head">
        <Tag :value="aiKindLabels[suggestion.kind]" severity="contrast" />
        <Tag :value="suggestion.status" :severity="statusSeverity[suggestion.status]" />
      </div>

      <template v-if="suggestion.kind === 'CLASSIFICACAO'">
        <p>
          <strong>{{ stringField(suggestion, 'categoryName') || 'Sem categoria' }}</strong>
          <span v-if="confidence(suggestion)" class="muted small"> · confiança {{ confidence(suggestion) }}</span>
        </p>
        <p class="muted small">{{ stringField(suggestion, 'rationale') }}</p>
      </template>

      <template v-else-if="suggestion.kind === 'PRIORIDADE'">
        <p>
          <strong>{{ stringField(suggestion, 'priority') }}</strong>
          <span v-if="confidence(suggestion)" class="muted small"> · confiança {{ confidence(suggestion) }}</span>
        </p>
        <p class="muted small">{{ stringField(suggestion, 'rationale') }}</p>
      </template>

      <template v-else-if="suggestion.kind === 'RESPOSTA'">
        <p>{{ stringField(suggestion, 'body') }}</p>
      </template>

      <template v-else>
        <p>{{ stringField(suggestion, 'summary') }}</p>
        <ul v-if="keyPoints(suggestion).length">
          <li v-for="point in keyPoints(suggestion)" :key="point">{{ point }}</li>
        </ul>
        <p v-if="stringField(suggestion, 'nextStep')" class="muted small">
          Próximo passo: {{ stringField(suggestion, 'nextStep') }}
        </p>
      </template>

      <div v-if="suggestion.status === 'PENDENTE'" class="ai-footer">
        <Button label="Aceitar" size="small" icon="pi pi-check" @click="decide(suggestion, 'accept')" />
        <Button label="Descartar" size="small" severity="secondary" text @click="decide(suggestion, 'reject')" />
      </div>
    </div>
  </div>
</template>
