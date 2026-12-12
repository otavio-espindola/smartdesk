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
    <div class="auth-shell">
      <aside class="auth-aside">
        <div class="wordmark">SmartDesk<span>.</span></div>
        <p class="auth-aside-kicker">Central de atendimento</p>

        <h2 class="auth-aside-title">Chamados, fila e SLA sem ruído.</h2>
        <p class="auth-aside-text">
          Helpdesk com IA assistiva: classificação, prioridade e respostas sugeridas —
          sempre com revisão e aceite humano.
        </p>

        <div class="demo-box">
          <strong>Contas de demonstração</strong>
          <dl>
            <div><dt>Admin</dt><dd><code>admin@smartdesk.dev</code></dd></div>
            <div><dt>Atendente</dt><dd><code>bruno@smartdesk.dev</code></dd></div>
            <div><dt>Cliente</dt><dd><code>joao@cliente.dev</code></dd></div>
            <div><dt>Senha</dt><dd><code>SmartDesk@123</code></dd></div>
          </dl>
        </div>
      </aside>

      <div class="auth-card">
        <p class="auth-eyebrow">Acesso</p>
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
      </div>
    </div>
  </div>
</template>
