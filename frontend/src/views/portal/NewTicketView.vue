<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { toTypedSchema } from '@vee-validate/zod'
import { useForm } from 'vee-validate'
import { z } from 'zod'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Textarea from 'primevue/textarea'
import Select from 'primevue/select'
import { api, errorMessage } from '@/api/client'
import { useTicketStore } from '@/stores/tickets'
import type { Category } from '@/api/types'
import { priorityLabels } from '@/utils/format'

const router = useRouter()
const store = useTicketStore()

const categories = ref<Category[]>([])
const serverError = ref('')
const priorityOptions = Object.entries(priorityLabels).map(([value, label]) => ({ label, value }))

const schema = toTypedSchema(
  z.object({
    title: z.string().min(5, 'Mínimo de 5 caracteres').max(200),
    description: z.string().min(10, 'Descreva com ao menos 10 caracteres').max(20000),
    categoryId: z.string().nullable().optional(),
    priority: z.enum(['BAIXA', 'MEDIA', 'ALTA', 'CRITICA']).nullable().optional()
  })
)

const { handleSubmit, errors, defineField, isSubmitting } = useForm({ validationSchema: schema })
const [title, titleAttrs] = defineField('title')
const [description, descriptionAttrs] = defineField('description')
const [categoryId] = defineField('categoryId')
const [priority] = defineField('priority')

onMounted(async () => {
  const { data } = await api.get<Category[]>('/categories')
  categories.value = data
})

const submit = handleSubmit(async (values) => {
  serverError.value = ''
  try {
    const detail = await store.create({
      title: values.title,
      description: values.description,
      categoryId: values.categoryId ?? null,
      priority: values.priority ?? null
    })
    await router.push(`/portal/tickets/${detail.ticket.id}`)
  } catch (error) {
    serverError.value = errorMessage(error)
  }
})
</script>

<template>
  <div class="page-stack">
    <div class="card">
      <div class="card-header">
        <div>
          <h2>Abrir novo chamado</h2>
          <p class="sub">Descreva o problema com o máximo de detalhes possível.</p>
        </div>
      </div>

      <form class="form-grid" @submit.prevent="submit">
        <div class="field full">
          <label for="title">Título</label>
          <InputText id="title" v-model="title" v-bind="titleAttrs" placeholder="Ex.: Não consigo acessar minha conta" :invalid="!!errors.title" />
          <span v-if="errors.title" class="form-error">{{ errors.title }}</span>
        </div>

        <div class="field full">
          <label for="description">Descrição</label>
          <Textarea id="description" v-model="description" v-bind="descriptionAttrs" rows="6" auto-resize
                    placeholder="O que aconteceu? Desde quando? Há mensagem de erro?" :invalid="!!errors.description" />
          <span v-if="errors.description" class="form-error">{{ errors.description }}</span>
        </div>

        <div class="field">
          <label for="category">Categoria</label>
          <Select id="category" v-model="categoryId" :options="categories" option-label="name" option-value="id"
                  placeholder="Selecione (opcional)" show-clear />
        </div>

        <div class="field">
          <label for="priority">Prioridade</label>
          <Select id="priority" v-model="priority" :options="priorityOptions" option-label="label"
                  option-value="value" placeholder="A IA pode sugerir depois" show-clear />
        </div>

        <div v-if="serverError" class="form-error full">{{ serverError }}</div>

        <div class="full toolbar">
          <Button type="submit" label="Abrir chamado" icon="pi pi-send" :loading="isSubmitting" />
          <Button type="button" label="Cancelar" severity="secondary" text @click="router.push('/portal')" />
        </div>
      </form>
    </div>
  </div>
</template>
