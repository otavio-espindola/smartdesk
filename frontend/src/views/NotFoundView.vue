<script setup lang="ts">
import Button from 'primevue/button'
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<template>
  <div class="auth-page">
    <div class="auth-card" style="text-align: center">
      <div style="font-family: var(--sd-serif); font-size: 4rem; font-weight: 600; line-height: 1; color: var(--sd-accent)">404</div>
      <h1 class="auth-title">Página não encontrada</h1>
      <p class="auth-sub">O endereço que você tentou acessar não existe.</p>
      <Button label="Voltar ao início" icon="pi pi-home" @click="router.push('/')" />
    </div>
  </div>
</template>
