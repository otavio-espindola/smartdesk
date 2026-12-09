<script setup lang="ts">
import AppShell from '@/components/AppShell.vue'

const items = [
  { label: 'Fila de atendimento', to: '/desk', icon: 'pi pi-list-check' },
  { label: 'Meus indicadores', to: '/desk/indicators', icon: 'pi pi-chart-line' }
]
</script>

<template>
  <AppShell area-label="Mesa de atendimento" :items="items">
    <RouterView />
  </AppShell>
</template>
