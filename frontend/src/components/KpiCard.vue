<script setup lang="ts">
defineProps<{ label: string; value: string | number; hint?: string; danger?: boolean }>()
</script>

<template>
  <div class="kpi-card" :class="{ danger }">
    <div class="label">{{ label }}</div>
    <div class="value">{{ value }}</div>
    <div v-if="hint" class="hint">{{ hint }}</div>
  </div>
</template>
