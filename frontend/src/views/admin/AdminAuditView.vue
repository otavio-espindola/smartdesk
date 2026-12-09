<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import DataTable from 'primevue/datatable'
import Column from 'primevue/column'
import { useToast } from 'primevue/usetoast'
import { api, errorMessage } from '@/api/client'
import type { AuditEntry, PageResponse } from '@/api/types'
import { auditActionLabel, formatDateTime } from '@/utils/format'

const toast = useToast()
const entries = ref<AuditEntry[]>([])
const total = ref(0)
const page = ref(1)
const size = 20
const action = ref('')
const loading = ref(false)

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size)))

onMounted(load)

async function load(): Promise<void> {
  loading.value = true
  try {
    const { data } = await api.get<PageResponse<AuditEntry>>('/admin/audit', {
      params: {
        page: page.value - 1,
        size,
        action: action.value.trim() || undefined,
        sort: 'createdAt,desc'
      }
    })
    entries.value = data.content
    total.value = data.totalElements
  } catch (e) {
    toast.add({ severity: 'error', summary: 'Erro', detail: errorMessage(e), life: 3500 })
  } finally {
    loading.value = false
  }
}

async function searchAudit(): Promise<void> {
  page.value = 1
  await load()
}

async function prev(): Promise<void> {
  if (page.value > 1) {
    page.value--
    await load()
  }
}

async function next(): Promise<void> {
  if (page.value < totalPages.value) {
    page.value++
    await load()
  }
}

function detailsText(entry: AuditEntry): string {
  const json = JSON.stringify(entry.details)
  return json === '{}' ? '' : json
}
</script>

<template>
  <div class="page-stack">
    <div class="card">
      <div class="toolbar">
        <InputText v-model="action" placeholder="Filtrar por ação (ex.: TICKET_CRIADO)" @keyup.enter="searchAudit" />
        <Button icon="pi pi-search" rounded @click="searchAudit" />
        <span class="spacer" />
        <span class="muted small">{{ total }} registro(s)</span>
      </div>
    </div>

    <div class="card">
      <DataTable :value="entries" :loading="loading" data-key="id" striped-rows>
        <Column header="Data/hora" style="min-width: 150px">
          <template #body="{ data }"><span class="muted small">{{ formatDateTime(data.createdAt) }}</span></template>
        </Column>
        <Column header="Ação" style="min-width: 180px">
          <template #body="{ data }">
            <div>{{ auditActionLabel(data.action) }}</div>
            <div class="protocol">{{ data.action }}</div>
          </template>
        </Column>
        <Column header="Ator" style="min-width: 140px">
          <template #body="{ data }">{{ data.actorName ?? 'Sistema' }}</template>
        </Column>
        <Column header="Chamado" style="min-width: 120px">
          <template #body="{ data }"><span class="protocol">{{ data.ticketId ? data.ticketId.slice(0, 8) : '—' }}</span></template>
        </Column>
        <Column header="Detalhes">
          <template #body="{ data }"><span class="mono small">{{ detailsText(data) }}</span></template>
        </Column>
        <template #empty>
          <div class="empty"><i class="pi pi-history" /> Nenhum registro de auditoria.</div>
        </template>
      </DataTable>

      <div class="pager">
        <Button icon="pi pi-angle-left" text rounded :disabled="page <= 1" @click="prev" />
        <span>Página {{ page }} de {{ totalPages }}</span>
        <Button icon="pi pi-angle-right" text rounded :disabled="page >= totalPages" @click="next" />
      </div>
    </div>
  </div>
</template>
