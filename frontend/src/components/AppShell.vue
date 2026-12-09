<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Button from 'primevue/button'
import { useAuthStore } from '@/stores/auth'
import { initialsOf, roleLabel } from '@/utils/format'

interface NavItem {
  label: string
  to: string
  icon: string
}

const props = defineProps<{ areaLabel: string; items: NavItem[] }>()

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const title = computed(() => (route.meta.title as string | undefined) ?? 'SmartDesk')
const initials = computed(() => initialsOf(auth.user?.name))

async function logout(): Promise<void> {
  await auth.logout()
  router.push({ name: 'login' })
}
</script>

<template>
  <div class="shell">
    <aside class="sidebar">
      <div class="brand">
        <span class="brand-mark">SD</span>
        <div>
          <strong>SmartDesk</strong>
          <small>{{ props.areaLabel }}</small>
        </div>
      </div>

      <nav class="nav">
        <RouterLink
          v-for="item in props.items"
          :key="item.to"
          :to="item.to"
          class="nav-link"
          exact-active-class="active"
        >
          <i :class="item.icon" />
          <span>{{ item.label }}</span>
        </RouterLink>
      </nav>

      <div class="sidebar-footer">
        <div class="user-chip">
          <span class="avatar">{{ initials }}</span>
          <div class="user-info">
            <strong>{{ auth.user?.name }}</strong>
            <small>{{ roleLabel(auth.user?.role) }}</small>
          </div>
          <Button
            icon="pi pi-sign-out"
            text
            rounded
            severity="secondary"
            aria-label="Sair"
            @click="logout"
          />
        </div>
      </div>
    </aside>

    <main class="main">
      <header class="topbar">
        <h1>{{ title }}</h1>
      </header>
      <section class="content">
        <slot />
      </section>
    </main>
  </div>
</template>
