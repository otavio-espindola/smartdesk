<script setup lang="ts">
import Tag from 'primevue/tag'
import type { TicketStatus } from '@/api/types'
import { statusLabels, statusSeverity } from '@/utils/format'

const props = defineProps<{ status: TicketStatus }>()
</script>

<template>
  <Tag :value="statusLabels[props.status]" :severity="statusSeverity[props.status]" />
</template>
