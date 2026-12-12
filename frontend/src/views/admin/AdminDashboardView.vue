<script setup lang="ts">
import { computed, onMounted } from 'vue'
import KpiCard from '@/components/KpiCard.vue'
import ChartCard from '@/components/ChartCard.vue'
import ProgressBar from 'primevue/progressbar'
import { useAnalyticsStore } from '@/stores/analytics'
import { formatHours, formatPercent } from '@/utils/format'
import type { EChartsOption } from 'echarts'

const store = useAnalyticsStore()

onMounted(() => store.loadAll())

const overview = computed(() => store.overview)
const sla = computed(() => store.sla)

// Paleta editorial: terracota, azul-petróleo, ocre, oliva, argila
const ink = '#191510'
const muted = '#786a58'
const hair = '#e2d8c7'
const accent = '#b1461f'
const navy = '#33566b'
const palette = [accent, navy, '#8a6b3f', '#5c6650', '#8c5a52']

const axisBase = {
  axisLine: { lineStyle: { color: hair } },
  axisTick: { show: false },
  axisLabel: { color: muted, fontSize: 11 },
  splitLine: { lineStyle: { color: hair, type: 'dashed' as const } }
}

const tooltipBase = {
  backgroundColor: '#fffdf8',
  borderColor: '#cbbda8',
  borderWidth: 1,
  padding: 10,
  textStyle: { color: ink, fontSize: 12, fontFamily: '"Segoe UI", system-ui, sans-serif' },
  extraCssText: 'border-radius:3px;box-shadow:none;'
}

const monthlyOption = computed<EChartsOption>(() => ({
  color: palette,
  textStyle: { fontFamily: '"Segoe UI", system-ui, sans-serif', color: ink },
  tooltip: { ...tooltipBase, trigger: 'axis', axisPointer: { lineStyle: { color: hair } } },
  legend: { data: ['Abertos', 'Resolvidos'], bottom: 0, icon: 'rect', itemWidth: 8, itemHeight: 8, textStyle: { color: muted, fontSize: 11 } },
  grid: { left: 34, right: 16, top: 16, bottom: 42 },
  xAxis: { type: 'category', data: store.monthly.map((point) => point.month), ...axisBase, splitLine: { show: false } },
  yAxis: { type: 'value', minInterval: 1, ...axisBase, axisLine: { show: false } },
  series: [
    {
      name: 'Abertos',
      type: 'line',
      symbol: 'circle',
      symbolSize: 4,
      lineStyle: { width: 1.6 },
      itemStyle: { color: accent },
      areaStyle: { color: accent, opacity: 0.06 },
      data: store.monthly.map((point) => point.created)
    },
    {
      name: 'Resolvidos',
      type: 'line',
      symbol: 'circle',
      symbolSize: 4,
      lineStyle: { width: 1.6, type: 'dashed' },
      itemStyle: { color: navy },
      data: store.monthly.map((point) => point.resolved)
    }
  ]
}))

const categoryOption = computed<EChartsOption>(() => ({
  color: palette,
  textStyle: { fontFamily: '"Segoe UI", system-ui, sans-serif', color: ink },
  tooltip: { ...tooltipBase, trigger: 'item' },
  series: [
    {
      type: 'pie',
      radius: ['44%', '70%'],
      itemStyle: { borderRadius: 0, borderColor: '#fffdf8', borderWidth: 2 },
      label: { show: false },
      data: store.byCategory.map((item) => ({ name: item.category, value: item.count }))
    }
  ]
}))

const agentOption = computed<EChartsOption>(() => ({
  color: palette,
  textStyle: { fontFamily: '"Segoe UI", system-ui, sans-serif', color: ink },
  tooltip: { ...tooltipBase, trigger: 'axis', axisPointer: { type: 'shadow', shadowStyle: { color: 'rgba(177, 70, 31, 0.06)' } } },
  grid: { left: 110, right: 16, top: 10, bottom: 28 },
  xAxis: { type: 'value', minInterval: 1, ...axisBase, axisLine: { show: false } },
  yAxis: { type: 'category', data: store.byAgent.map((agent) => agent.agentName), ...axisBase, splitLine: { show: false } },
  series: [
    {
      type: 'bar',
      data: store.byAgent.map((agent) => agent.resolved),
      barWidth: 12,
      itemStyle: { color: navy, borderRadius: 0 }
    }
  ]
}))
</script>

<template>
  <div class="page-stack">
    <div class="kpi-grid">
      <KpiCard label="Total de chamados" :value="overview?.total ?? 0" hint="Todos os registros" />
      <KpiCard label="Em aberto" :value="overview?.open ?? 0" hint="Aguardando atendimento" />
      <KpiCard label="Resolvidos" :value="overview?.resolved ?? 0" hint="Resolvidos ou fechados" />
      <KpiCard label="Tempo médio" :value="formatHours(overview?.avgResolutionHours)" hint="Da abertura à resolução" />
      <KpiCard label="Atrasados" :value="overview?.overdue ?? 0" hint="SLA estourado e ainda abertos" danger />
      <KpiCard label="Aceite da IA" :value="formatPercent(overview?.aiAcceptanceRate ?? 0)"
               :hint="`${overview?.aiAccepted ?? 0} aceitas · ${overview?.aiRejected ?? 0} descartadas`" />
    </div>

    <div class="chart-grid">
      <div class="card">
        <div class="card-header">
          <div>
            <h2>Evolução mensal</h2>
            <p class="sub">Abertos e resolvidos nos últimos 12 meses</p>
          </div>
        </div>
        <ChartCard :option="monthlyOption" height="320px" />
      </div>

      <div class="card">
        <div class="card-header">
          <div>
            <h2>Chamados por categoria</h2>
            <p class="sub">Distribuição atual</p>
          </div>
        </div>
        <ChartCard :option="categoryOption" height="320px" />
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <div class="card-header">
          <div>
            <h2>Desempenho por atendente</h2>
            <p class="sub">Chamados resolvidos</p>
          </div>
        </div>
        <ChartCard :option="agentOption" height="280px" />
      </div>

      <div class="card">
        <div class="card-header">
          <div>
            <h2>Cumprimento de SLA</h2>
            <p class="sub">Resolvidos dentro do prazo</p>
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
    </div>
  </div>
</template>
