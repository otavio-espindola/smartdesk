<script setup lang="ts">
import Tag from 'primevue/tag'
import type { TicketPriority } from '@/api/types'
import { priorityLabels, prioritySeverity } from '@/utils/format'

const props = defineProps<{ priority: TicketPriority }>()
</script>

<template>
  <Tag :value="priorityLabels[props.priority]" :severity="prioritySeverity[props.priority]" />
</template>
