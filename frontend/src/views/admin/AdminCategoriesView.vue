<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import ToggleSwitch from 'primevue/toggleswitch'
import Dialog from 'primevue/dialog'
import DataTable from 'primevue/datatable'
import Column from 'primevue/column'
import Tag from 'primevue/tag'
import { useToast } from 'primevue/usetoast'
import { api, errorMessage } from '@/api/client'
import type { Category } from '@/api/types'

const toast = useToast()
const categories = ref<Category[]>([])
const loading = ref(false)
const showDialog = ref(false)
const editing = ref<Category | null>(null)
const form = reactive({ name: '', description: '', active: true })

onMounted(load)

async function load(): Promise<void> {
  loading.value = true
  try {
    categories.value = (await api.get<Category[]>('/admin/categories')).data
  } catch (e) {
    toast.add({ severity: 'error', summary: 'Erro', detail: errorMessage(e), life: 3500 })
  } finally {
    loading.value = false
  }
}

function openCreate(): void {
  editing.value = null
  Object.assign(form, { name: '', description: '', active: true })
  showDialog.value = true
}

function openEdit(category: Category): void {
  editing.value = category
  Object.assign(form, {
    name: category.name,
    description: category.description ?? '',
    active: category.active
  })
  showDialog.value = true
}

async function save(): Promise<void> {
  try {
    const payload = { name: form.name, description: form.description, active: form.active }
    if (editing.value) {
      await api.patch(`/admin/categories/${editing.value.id}`, payload)
    } else {
      await api.post('/admin/categories', payload)
    }
    showDialog.value = false
    await load()
    toast.add({ severity: 'success', summary: 'Categoria salva', life: 2000 })
  } catch (e) {
    toast.add({ severity: 'error', summary: 'Erro', detail: errorMessage(e), life: 3500 })
  }
}
</script>

<template>
  <div class="page-stack">
    <div class="card">
      <div class="toolbar">
        <span class="spacer" />
        <Button label="Nova categoria" icon="pi pi-plus" @click="openCreate" />
      </div>
    </div>

    <div class="card">
      <DataTable :value="categories" :loading="loading" data-key="id" striped-rows>
        <Column field="name" header="Nome" />
        <Column field="description" header="Descrição" />
        <Column header="Situação" style="min-width: 110px">
          <template #body="{ data }">
            <Tag :value="data.active ? 'Ativa' : 'Inativa'" :severity="data.active ? 'success' : 'danger'" />
          </template>
        </Column>
        <Column header="" style="width: 90px">
          <template #body="{ data }">
            <Button label="Editar" size="small" text @click="openEdit(data)" />
          </template>
        </Column>
        <template #empty>
          <div class="empty"><i class="pi pi-tags" /> Nenhuma categoria.</div>
        </template>
      </DataTable>
    </div>

    <Dialog v-model:visible="showDialog" :header="editing ? 'Editar categoria' : 'Nova categoria'"
            :style="{ width: '440px' }" modal>
      <div class="field" style="margin-bottom: 14px">
        <label for="category-name">Nome</label>
        <InputText id="category-name" v-model="form.name" />
      </div>
      <div class="field" style="margin-bottom: 14px">
        <label for="category-description">Descrição</label>
        <InputText id="category-description" v-model="form.description" />
      </div>
      <div class="field">
        <label for="category-active">Ativa</label>
        <ToggleSwitch id="category-active" v-model="form.active" />
      </div>
      <template #footer>
        <Button label="Cancelar" severity="secondary" text @click="showDialog = false" />
        <Button label="Salvar" icon="pi pi-check" :disabled="!form.name.trim()" @click="save" />
      </template>
    </Dialog>
  </div>
</template>
