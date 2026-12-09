<script setup lang="ts">
import { onMounted, ref } from 'vue'
import Button from 'primevue/button'
import InputNumber from 'primevue/inputnumber'
import DataTable from 'primevue/datatable'
import Column from 'primevue/column'
import PriorityTag from '@/components/PriorityTag.vue'
import { useToast } from 'primevue/usetoast'
import { api, errorMessage } from '@/api/client'
import type { SlaPolicy } from '@/api/types'

const toast = useToast()
const policies = ref<SlaPolicy[]>([])
const loading = ref(false)
const saving = ref<string | null>(null)

onMounted(load)

async function load(): Promise<void> {
  loading.value = true
  try {
    policies.value = (await api.get<SlaPolicy[]>('/admin/sla')).data
  } catch (e) {
    toast.add({ severity: 'error', summary: 'Erro', detail: errorMessage(e), life: 3500 })
  } finally {
    loading.value = false
  }
}

async function save(policy: SlaPolicy): Promise<void> {
  saving.value = policy.priority
  try {
    await api.patch(`/admin/sla/${policy.priority}`, { resolutionHours: policy.resolutionHours })
    toast.add({ severity: 'success', summary: 'SLA atualizado', life: 2000 })
    await load()
  } catch (e) {
    toast.add({ severity: 'error', summary: 'Erro', detail: errorMessage(e), life: 3500 })
  } finally {
    saving.value = null
  }
}
</script>

<template>
  <div class="page-stack">
    <div class="card">
      <div class="card-header">
        <div>
          <h2>Políticas de SLA</h2>
          <p class="sub">Prazo de resolução por prioridade, contado em horas corridas a partir da abertura.
            Alterações valem para chamados criados depois da mudança.</p>
        </div>
      </div>

      <DataTable :value="policies" :loading="loading" data-key="priority" striped-rows>
        <Column header="Prioridade" style="min-width: 140px">
          <template #body="{ data }"><PriorityTag :priority="data.priority" /></template>
        </Column>
        <Column header="Prazo de resolução (horas)" style="min-width: 220px">
          <template #body="{ data }">
            <InputNumber v-model="data.resolutionHours" :min="1" :max="720" show-buttons />
          </template>
        </Column>
        <Column header="" style="width: 120px">
          <template #body="{ data }">
            <Button label="Salvar" size="small" icon="pi pi-check"
                    :loading="saving === data.priority" @click="save(data)" />
          </template>
        </Column>
      </DataTable>
    </div>
  </div>
</template>
