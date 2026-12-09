<script setup lang="ts">
import AppShell from '@/components/AppShell.vue'

const items = [
  { label: 'Meus chamados', to: '/portal', icon: 'pi pi-inbox' },
  { label: 'Novo chamado', to: '/portal/new', icon: 'pi pi-plus-circle' }
]
</script>

<template>
  <AppShell area-label="Portal do cliente" :items="items">
    <RouterView />
  </AppShell>
</template>
