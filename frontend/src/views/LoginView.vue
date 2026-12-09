<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { toTypedSchema } from '@vee-validate/zod'
import { useForm } from 'vee-validate'
import { z } from 'zod'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Password from 'primevue/password'
import { useAuthStore } from '@/stores/auth'
import { errorMessage } from '@/api/client'
import { homeFor } from '@/utils/format'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const serverError = ref('')

const schema = toTypedSchema(
  z.object({
    email: z.string().min(1, 'Informe o e-mail').email('E-mail inválido'),
    password: z.string().min(1, 'Informe a senha')
  })
)

const { handleSubmit, errors, defineField, isSubmitting } = useForm({ validationSchema: schema })
const [email, emailAttrs] = defineField('email')
const [password, passwordAttrs] = defineField('password')

const submit = handleSubmit(async (values) => {
  serverError.value = ''
  try {
    await auth.login(values.email, values.password)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : null
    await router.push(redirect ?? homeFor(auth.user!.role))
  } catch (error) {
    serverError.value = errorMessage(error)
  }
})
</script>

<template>
  <div class="auth-page">
    <div class="auth-card">
      <div class="auth-brand">
        <span class="brand-mark">SD</span>
        <div>
          <strong>SmartDesk</strong>
          <div class="muted small">Central de atendimento</div>
        </div>
      </div>

      <h1 class="auth-title">Bem-vindo de volta</h1>
      <p class="auth-sub">Entre com sua conta para abrir ou acompanhar chamados.</p>

      <form class="auth-form" @submit.prevent="submit">
        <div class="field">
          <label for="email">E-mail</label>
          <InputText id="email" v-model="email" v-bind="emailAttrs" type="email" autocomplete="email" :invalid="!!errors.email" />
          <span v-if="errors.email" class="form-error">{{ errors.email }}</span>
        </div>

        <div class="field">
          <label for="password">Senha</label>
          <Password id="password" v-model="password" v-bind="passwordAttrs" :feedback="false" toggle-mask
                    input-id="password" :invalid="!!errors.password" />
          <span v-if="errors.password" class="form-error">{{ errors.password }}</span>
        </div>

        <div v-if="serverError" class="form-error">{{ serverError }}</div>

        <Button type="submit" label="Entrar" icon="pi pi-sign-in" :loading="isSubmitting" />
      </form>

      <div class="auth-footer">
        Ainda não tem conta? <RouterLink to="/register">Criar conta</RouterLink>
      </div>

      <div class="demo-box">
        <strong>Contas de demonstração</strong><br />
        Admin: <code>admin@smartdesk.dev</code><br />
        Atendente: <code>bruno@smartdesk.dev</code><br />
        Cliente: <code>joao@cliente.dev</code><br />
        Senha: <code>SmartDesk@123</code>
      </div>
    </div>
  </div>
</template>
