<script setup lang="ts">
import Tag from 'primevue/tag'
import type { Message } from '@/api/types'
import { formatDateTime, roleLabels } from '@/utils/format'

defineProps<{ message: Message }>()
</script>

<template>
  <article class="message" :class="{ internal: message.visibility === 'INTERNA' }">
    <div class="message-head">
      <div>
        <strong>{{ message.author.name }}</strong>
        <span> · {{ roleLabels[message.author.role] }}</span>
      </div>
      <div class="tag-row">
        <Tag v-if="message.visibility === 'INTERNA'" value="Nota interna" severity="warn" />
        <span>{{ formatDateTime(message.createdAt) }}</span>
      </div>
    </div>
    <div class="message-body">{{ message.body }}</div>
  </article>
</template>
