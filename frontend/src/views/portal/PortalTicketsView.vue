<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Select from 'primevue/select'
import DataTable from 'primevue/datatable'
import Column from 'primevue/column'
import StatusTag from '@/components/StatusTag.vue'
import PriorityTag from '@/components/PriorityTag.vue'
import { useTicketStore } from '@/stores/tickets'
import { formatDateTime, statusLabels } from '@/utils/format'
import type { TicketStatus } from '@/api/types'

const router = useRouter()
const store = useTicketStore()

const statusOptions: { label: string; value: TicketStatus | null }[] = [
  { label: 'Todos os estados', value: null },
  ...(Object.entries(statusLabels) as [TicketStatus, string][]).map(([value, label]) => ({ label, value }))
]

const totalPages = computed(() => Math.max(1, Math.ceil(store.total / store.filters.size)))

onMounted(() => store.fetchList())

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

async function open(id: string): Promise<void> {
  await router.push(`/portal/tickets/${id}`)
}
</script>

<template>
  <div class="page-stack">
    <div class="card">
      <div class="toolbar">
        <InputText v-model="store.filters.search" placeholder="Buscar por título ou protocolo"
                   @keyup.enter="store.filters.page = 1; store.fetchList()" />
        <Select v-model="store.filters.status" :options="statusOptions" option-label="label"
                option-value="value" placeholder="Estado" style="min-width: 190px"
                @change="store.filters.page = 1; store.fetchList()" />
        <span class="spacer" />
        <Button label="Novo chamado" icon="pi pi-plus" @click="router.push('/portal/new')" />
      </div>
    </div>

    <div class="card">
      <div class="card-header">
        <div>
          <h2>Meus chamados</h2>
          <p class="sub">{{ store.total }} chamado(s) registrado(s)</p>
        </div>
      </div>

      <DataTable :value="store.list" :loading="store.loading" data-key="id" striped-rows>
        <Column header="Protocolo" style="min-width: 118px">
          <template #body="{ data }"><span class="protocol">{{ data.protocol }}</span></template>
        </Column>
        <Column field="title" header="Assunto" style="min-width: 240px" />
        <Column header="Status" style="min-width: 136px">
          <template #body="{ data }"><StatusTag :status="data.status" /></template>
        </Column>
        <Column header="Prioridade" style="min-width: 104px">
          <template #body="{ data }"><PriorityTag :priority="data.priority" /></template>
        </Column>
        <Column header="Atualizado" style="min-width: 140px">
          <template #body="{ data }"><span class="muted small">{{ formatDateTime(data.updatedAt) }}</span></template>
        </Column>
        <Column header="" style="width: 76px">
          <template #body="{ data }">
            <Button label="Abrir" size="small" text @click="open(data.id)" />
          </template>
        </Column>
        <template #empty>
          <div class="empty"><i class="pi pi-inbox" /> Nenhum chamado encontrado.</div>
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
