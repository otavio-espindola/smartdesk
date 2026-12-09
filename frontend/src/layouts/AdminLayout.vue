<script setup lang="ts">
import AppShell from '@/components/AppShell.vue'

const items = [
  { label: 'Indicadores', to: '/admin', icon: 'pi pi-chart-bar' },
  { label: 'Usuários', to: '/admin/users', icon: 'pi pi-users' },
  { label: 'Categorias', to: '/admin/categories', icon: 'pi pi-tags' },
  { label: 'SLA', to: '/admin/sla', icon: 'pi pi-clock' },
  { label: 'Auditoria', to: '/admin/audit', icon: 'pi pi-history' }
]
</script>

<template>
  <AppShell area-label="Administração" :items="items">
    <RouterView />
  </AppShell>
</template>
