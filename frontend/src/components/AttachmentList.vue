<script setup lang="ts">
import Button from 'primevue/button'
import Tag from 'primevue/tag'
import type { Attachment } from '@/api/types'
import { formatBytes, formatDateTime } from '@/utils/format'
import { useTicketStore } from '@/stores/tickets'

const props = defineProps<{ attachments: Attachment[] }>()
const store = useTicketStore()

async function download(attachment: Attachment): Promise<void> {
  await store.downloadAttachment(attachment)
}
</script>

<template>
  <div v-if="props.attachments.length === 0" class="muted small">Nenhum anexo.</div>
  <div v-for="attachment in props.attachments" :key="attachment.id" class="attachment-row">
    <i class="pi pi-paperclip" />
    <div style="flex: 1; min-width: 0">
      <div class="table-title" style="overflow: hidden; text-overflow: ellipsis; white-space: nowrap">
        {{ attachment.originalName }}
      </div>
      <div class="muted small">{{ formatBytes(attachment.sizeBytes) }} · {{ formatDateTime(attachment.createdAt) }}</div>
    </div>
    <Tag v-if="attachment.internal" value="Interno" severity="warn" />
    <Button icon="pi pi-download" text rounded aria-label="Baixar anexo" @click="download(attachment)" />
  </div>
</template>
