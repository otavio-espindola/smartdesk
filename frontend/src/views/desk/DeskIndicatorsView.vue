<script setup lang="ts">
import { computed, onMounted } from 'vue'
import KpiCard from '@/components/KpiCard.vue'
import ProgressBar from 'primevue/progressbar'
import { useAnalyticsStore } from '@/stores/analytics'
import { formatHours, formatPercent } from '@/utils/format'

const store = useAnalyticsStore()

onMounted(() => store.loadAll())

const overview = computed(() => store.overview)
const sla = computed(() => store.sla)
</script>

<template>
  <div class="page-stack">
    <div class="kpi-grid">
      <KpiCard label="Meus chamados" :value="overview?.total ?? 0" hint="Atribuídos a você" />
      <KpiCard label="Em aberto" :value="overview?.open ?? 0" hint="Aguardando atendimento" />
      <KpiCard label="Resolvidos" :value="overview?.resolved ?? 0" hint="Resolvidos ou fechados" />
      <KpiCard label="Tempo médio" :value="formatHours(overview?.avgResolutionHours)" hint="Da abertura à resolução" />
      <KpiCard label="Atrasados" :value="overview?.overdue ?? 0" hint="SLA estourado" danger />
      <KpiCard label="Aceite da IA" :value="formatPercent(overview?.aiAcceptanceRate ?? 0)"
               :hint="`${overview?.aiAccepted ?? 0} aceitas · ${overview?.aiRejected ?? 0} descartadas`" />
    </div>

    <div class="grid-2">
      <div class="card">
        <div class="card-header">
          <div>
            <h2>Cumprimento de SLA</h2>
            <p class="sub">Nos chamados atribuídos a você</p>
          </div>
        </div>
        <div style="display: flex; justify-content: space-between; font-size: 0.85rem; margin-bottom: 6px">
          <span>Taxa de cumprimento</span>
          <strong>{{ formatPercent(sla?.complianceRate ?? 0) }}</strong>
        </div>
        <ProgressBar :value="Math.round((sla?.complianceRate ?? 0) * 100)" />
        <div class="sla-facts">
          <div class="sla-fact"><div class="n">{{ sla?.resolvedInSla ?? 0 }}</div><div class="l">Dentro do SLA</div></div>
          <div class="sla-fact"><div class="n">{{ sla?.resolvedLate ?? 0 }}</div><div class="l">Resolvidos com atraso</div></div>
          <div class="sla-fact"><div class="n">{{ sla?.openOverdue ?? 0 }}</div><div class="l">Abertos atrasados</div></div>
          <div class="sla-fact"><div class="n">{{ sla?.atRisk ?? 0 }}</div><div class="l">Vencendo em 24h</div></div>
        </div>
      </div>

      <div class="card">
        <div class="card-header">
          <div>
            <h2>Meu desempenho</h2>
            <p class="sub">Resumo dos chamados atribuídos a você</p>
          </div>
        </div>
        <div v-if="store.byAgent.length === 0" class="empty">
          <i class="pi pi-user" />
          Nenhum chamado atribuído ainda.
        </div>
        <div v-for="agent in store.byAgent" :key="agent.agentId" class="attachment-row">
          <i class="pi pi-user" />
          <div style="flex: 1; min-width: 0">
            <div class="table-title">{{ agent.agentName }}</div>
            <div class="muted small">
              Atribuídos: {{ agent.assigned }} · Resolvidos: {{ agent.resolved }} · Atrasados: {{ agent.overdue }}
            </div>
          </div>
          <span class="mono">{{ formatHours(agent.avgResolutionHours) }}</span>
        </div>
      </div>
    </div>
  </div>
</template>
