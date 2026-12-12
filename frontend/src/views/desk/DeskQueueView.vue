<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Select from 'primevue/select'
import ToggleSwitch from 'primevue/toggleswitch'
import DataTable from 'primevue/datatable'
import Column from 'primevue/column'
import Tag from 'primevue/tag'
import StatusTag from '@/components/StatusTag.vue'
import PriorityTag from '@/components/PriorityTag.vue'
import { useTicketStore } from '@/stores/tickets'
import { formatDateTime, priorityLabels, statusLabels } from '@/utils/format'
import type { TicketPriority, TicketStatus, TicketSummary } from '@/api/types'

const router = useRouter()
const store = useTicketStore()

const statusOptions: { label: string; value: TicketStatus | null }[] = [
  { label: 'Todos os estados', value: null },
  ...(Object.entries(statusLabels) as [TicketStatus, string][]).map(([value, label]) => ({ label, value }))
]

const priorityOptions: { label: string; value: TicketPriority | null }[] = [
  { label: 'Todas as prioridades', value: null },
  ...(Object.entries(priorityLabels) as [TicketPriority, string][]).map(([value, label]) => ({ label, value }))
]

const totalPages = computed(() => Math.max(1, Math.ceil(store.total / store.filters.size)))

onMounted(() => store.fetchList())

async function reload(): Promise<void> {
  store.filters.page = 1
  await store.fetchList()
}

async function prev(): Promise<void> {
  if (store.filters.page > 1) {
    store.filters.page--
    await store.fetchList()
  }
}

async function next(): Promise<void> {
  if (store.filters.page < totalPages.value) {
    store.filters.page++
    await store.fetchList()
  }
}

function openTicket(event: { data: TicketSummary }): void {
  router.push(`/desk/tickets/${event.data.id}`)
}
</script>

<template>
  <div class="page-stack">
    <div class="card">
      <div class="toolbar">
        <InputText v-model="store.filters.search" placeholder="Buscar por título ou protocolo"
                   @keyup.enter="reload" />
        <Select v-model="store.filters.status" :options="statusOptions" option-label="label"
                option-value="value" placeholder="Estado" style="min-width: 180px" @change="reload" />
        <Select v-model="store.filters.priority" :options="priorityOptions" option-label="label"
                option-value="value" placeholder="Prioridade" style="min-width: 180px" @change="reload" />
        <div style="display: flex; align-items: center; gap: 8px">
          <ToggleSwitch v-model="store.filters.overdue" input-id="overdue" @change="reload" />
          <label for="overdue" class="small">Apenas atrasados</label>
        </div>
        <Button icon="pi pi-search" rounded @click="reload" />
        <span class="spacer" />
        <span class="muted small">{{ store.total }} chamado(s)</span>
      </div>
    </div>

    <div class="card">
      <DataTable :value="store.list" :loading="store.loading" data-key="id" striped-rows
                 selection-mode="single" @row-click="openTicket">
        <Column header="Protocolo" style="min-width: 118px">
          <template #body="{ data }"><span class="protocol">{{ data.protocol }}</span></template>
        </Column>
        <Column field="title" header="Assunto" style="min-width: 210px" />
        <Column header="Solicitante" style="min-width: 128px">
          <template #body="{ data }"><span class="small">{{ data.requester.name }}</span></template>
        </Column>
        <Column header="Status" style="min-width: 132px">
          <template #body="{ data }"><StatusTag :status="data.status" /></template>
        </Column>
        <Column header="Prioridade" style="min-width: 100px">
          <template #body="{ data }"><PriorityTag :priority="data.priority" /></template>
        </Column>
        <Column header="Responsável" style="min-width: 120px">
          <template #body="{ data }"><span class="small">{{ data.assignee?.name ?? '—' }}</span></template>
        </Column>
        <Column header="SLA" style="min-width: 146px">
          <template #body="{ data }">
            <div class="tag-row">
              <Tag v-if="data.overdue" value="Atrasado" severity="danger" />
              <span class="muted small">{{ formatDateTime(data.slaDueAt) }}</span>
            </div>
          </template>
        </Column>
        <Column header="" style="width: 76px">
          <template #body="{ data }">
            <Button label="Atender" size="small" text @click.stop="router.push(`/desk/tickets/${data.id}`)" />
          </template>
        </Column>
        <template #empty>
          <div class="empty"><i class="pi pi-check-circle" /> Nenhum chamado na fila com esses filtros.</div>
        </template>
      </DataTable>

      <div class="pager">
        <Button icon="pi pi-angle-left" text rounded :disabled="store.filters.page <= 1" @click="prev" />
        <span>Página {{ store.filters.page }} de {{ totalPages }}</span>
        <Button icon="pi pi-angle-right" text rounded :disabled="store.filters.page >= totalPages" @click="next" />
      </div>
    </div>
  </div>
</template>
