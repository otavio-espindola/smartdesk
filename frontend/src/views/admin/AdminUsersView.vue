<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Password from 'primevue/password'
import Select from 'primevue/select'
import ToggleSwitch from 'primevue/toggleswitch'
import Dialog from 'primevue/dialog'
import DataTable from 'primevue/datatable'
import Column from 'primevue/column'
import Tag from 'primevue/tag'
import { useToast } from 'primevue/usetoast'
import { api, errorMessage } from '@/api/client'
import type { PageResponse, Role, User, UserUpdateResponse } from '@/api/types'
import { formatDate, roleLabel, roleLabels } from '@/utils/format'

const toast = useToast()
const users = ref<User[]>([])
const total = ref(0)
const page = ref(1)
const size = 10
const loading = ref(false)
const search = ref('')
const showDialog = ref(false)
const editing = ref<User | null>(null)

const form = reactive({
  name: '',
  email: '',
  password: '',
  role: 'CLIENTE' as Role,
  active: true
})

const roleOptions = (Object.entries(roleLabels) as [Role, string][]).map(([value, label]) => ({ label, value }))
const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size)))
const canSave = computed(() =>
  form.name.trim().length > 0 &&
  (editing.value ? true : form.email.trim().length > 0 && form.password.length >= 8)
)
const willLoseStaffAccess = computed(() => {
  const current = editing.value
  if (!current || current.role === 'CLIENTE') {
    return false
  }
  return !form.active || form.role === 'CLIENTE'
})

onMounted(load)

async function load(): Promise<void> {
  loading.value = true
  try {
    const { data } = await api.get<PageResponse<User>>('/admin/users', {
      params: {
        page: page.value - 1,
        size,
        search: search.value.trim() || undefined,
        sort: 'createdAt,desc'
      }
    })
    users.value = data.content
    total.value = data.totalElements
  } catch (e) {
    toast.add({ severity: 'error', summary: 'Erro', detail: errorMessage(e), life: 3500 })
  } finally {
    loading.value = false
  }
}

async function searchUsers(): Promise<void> {
  page.value = 1
  await load()
}

function openCreate(): void {
  editing.value = null
  Object.assign(form, { name: '', email: '', password: '', role: 'CLIENTE', active: true })
  showDialog.value = true
}

function openEdit(user: User): void {
  editing.value = user
  Object.assign(form, { name: user.name, email: user.email, password: '', role: user.role, active: user.active })
  showDialog.value = true
}

async function save(): Promise<void> {
  try {
    let releasedTickets = 0
    if (editing.value) {
      const { data } = await api.patch<UserUpdateResponse>(`/admin/users/${editing.value.id}`, {
        name: form.name,
        role: form.role,
        active: form.active
      })
      releasedTickets = data.releasedTickets
    } else {
      await api.post('/admin/users', {
        name: form.name,
        email: form.email,
        password: form.password,
        role: form.role
      })
    }
    showDialog.value = false
    await load()
    toast.add({ severity: 'success', summary: 'Usuário salvo', life: 2000 })
    if (releasedTickets > 0) {
      toast.add({
        severity: 'info',
        summary: 'Chamados devolvidos à fila',
        detail: `${releasedTickets} chamado(s) sem responsável agora podem ser assumidos pela equipe.`,
        life: 5000
      })
    }
  } catch (e) {
    toast.add({ severity: 'error', summary: 'Erro', detail: errorMessage(e), life: 3500 })
  }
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
</script>

<template>
  <div class="page-stack">
    <div class="card">
      <div class="toolbar">
        <InputText v-model="search" placeholder="Buscar por nome ou e-mail" @keyup.enter="searchUsers" />
        <Button icon="pi pi-search" rounded @click="searchUsers" />
        <span class="spacer" />
        <Button label="Novo usuário" icon="pi pi-user-plus" @click="openCreate" />
      </div>
    </div>

    <div class="card">
      <DataTable :value="users" :loading="loading" data-key="id" striped-rows>
        <Column field="name" header="Nome" />
        <Column field="email" header="E-mail" />
        <Column header="Perfil" style="min-width: 130px">
          <template #body="{ data }"><Tag :value="roleLabel(data.role)" severity="contrast" /></template>
        </Column>
        <Column header="Situação" style="min-width: 110px">
          <template #body="{ data }">
            <Tag :value="data.active ? 'Ativo' : 'Inativo'" :severity="data.active ? 'success' : 'danger'" />
          </template>
        </Column>
        <Column header="Criado em" style="min-width: 120px">
          <template #body="{ data }"><span class="muted small">{{ formatDate(data.createdAt) }}</span></template>
        </Column>
        <Column header="" style="width: 90px">
          <template #body="{ data }">
            <Button label="Editar" size="small" text @click="openEdit(data)" />
          </template>
        </Column>
        <template #empty>
          <div class="empty"><i class="pi pi-users" /> Nenhum usuário encontrado.</div>
        </template>
      </DataTable>

      <div class="pager">
        <Button icon="pi pi-angle-left" text rounded :disabled="page <= 1" @click="prev" />
        <span>Página {{ page }} de {{ totalPages }}</span>
        <Button icon="pi pi-angle-right" text rounded :disabled="page >= totalPages" @click="next" />
      </div>
    </div>

    <Dialog v-model:visible="showDialog" :header="editing ? 'Editar usuário' : 'Novo usuário'"
            :style="{ width: '460px' }" modal>
      <div class="form-grid">
        <div class="field full">
          <label for="user-name">Nome</label>
          <InputText id="user-name" v-model="form.name" />
        </div>
        <div v-if="!editing" class="field full">
          <label for="user-email">E-mail</label>
          <InputText id="user-email" v-model="form.email" type="email" />
        </div>
        <div v-if="!editing" class="field full">
          <label for="user-password">Senha</label>
          <Password id="user-password" v-model="form.password" :feedback="false" toggle-mask input-id="user-password" />
          <span class="muted small">Mínimo de 8 caracteres.</span>
        </div>
        <div class="field">
          <label for="user-role">Perfil</label>
          <Select id="user-role" v-model="form.role" :options="roleOptions" option-label="label" option-value="value" />
        </div>
        <div v-if="editing" class="field">
          <label for="user-active">Ativo</label>
          <ToggleSwitch id="user-active" v-model="form.active" />
        </div>
      </div>
      <div v-if="willLoseStaffAccess" class="form-warning">
        Ao desativar ou mudar o perfil para cliente, os chamados abertos deste usuário serão
        devolvidos à fila sem responsável.
      </div>
      <template #footer>
        <Button label="Cancelar" severity="secondary" text @click="showDialog = false" />
        <Button label="Salvar" icon="pi pi-check" :disabled="!canSave" @click="save" />
      </template>
    </Dialog>
  </div>
</template>
