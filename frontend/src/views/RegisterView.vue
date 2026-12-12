<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { toTypedSchema } from '@vee-validate/zod'
import { useForm } from 'vee-validate'
import { z } from 'zod'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Password from 'primevue/password'
import { useAuthStore } from '@/stores/auth'
import { errorMessage } from '@/api/client'

const router = useRouter()
const auth = useAuthStore()
const serverError = ref('')

const schema = toTypedSchema(
  z.object({
    name: z.string().min(3, 'Informe seu nome').max(120),
    email: z.string().min(1, 'Informe o e-mail').email('E-mail inválido'),
    password: z.string().min(8, 'A senha deve ter ao menos 8 caracteres')
  })
)

const { handleSubmit, errors, defineField, isSubmitting } = useForm({ validationSchema: schema })
const [name, nameAttrs] = defineField('name')
const [email, emailAttrs] = defineField('email')
const [password, passwordAttrs] = defineField('password')

const submit = handleSubmit(async (values) => {
  serverError.value = ''
  try {
    await auth.register(values.name, values.email, values.password)
    await router.push('/portal')
  } catch (error) {
    serverError.value = errorMessage(error)
  }
})
</script>

<template>
  <div class="auth-page">
    <div class="auth-shell">
      <aside class="auth-aside">
        <div class="wordmark">SmartDesk<span>.</span></div>
        <p class="auth-aside-kicker">Cadastro</p>

        <h2 class="auth-aside-title">Seu primeiro chamado em poucos minutos.</h2>
        <p class="auth-aside-text">
          Acompanhe cada etapa do atendimento com histórico completo, anexos e prazos
          de SLA visíveis do início ao fim.
        </p>

        <ul class="auth-aside-list">
          <li>Protocolo único por chamado</li>
          <li>Histórico completo do atendimento</li>
          <li>Prazos de SLA por prioridade</li>
        </ul>
      </aside>

      <div class="auth-card">
        <p class="auth-eyebrow">Cadastro</p>
        <h1 class="auth-title">Criar conta</h1>
        <p class="auth-sub">Cadastre-se para abrir chamados e acompanhar o atendimento.</p>

        <form class="auth-form" @submit.prevent="submit">
          <div class="field">
            <label for="name">Nome</label>
            <InputText id="name" v-model="name" v-bind="nameAttrs" autocomplete="name" :invalid="!!errors.name" />
            <span v-if="errors.name" class="form-error">{{ errors.name }}</span>
          </div>

          <div class="field">
            <label for="email">E-mail</label>
            <InputText id="email" v-model="email" v-bind="emailAttrs" type="email" autocomplete="email" :invalid="!!errors.email" />
            <span v-if="errors.email" class="form-error">{{ errors.email }}</span>
          </div>

          <div class="field">
            <label for="password">Senha</label>
            <Password id="password" v-model="password" v-bind="passwordAttrs" toggle-mask
                      input-id="password" :invalid="!!errors.password" />
            <span v-if="errors.password" class="form-error">{{ errors.password }}</span>
          </div>

          <div v-if="serverError" class="form-error">{{ serverError }}</div>

          <Button type="submit" label="Criar conta" icon="pi pi-user-plus" :loading="isSubmitting" />
        </form>

        <div class="auth-footer">
          Já tem conta? <RouterLink to="/login">Entrar</RouterLink>
        </div>
      </div>
    </div>
  </div>
</template>
