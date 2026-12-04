<template>
  <PageWrap>
    <template #header>
      <div class="head">
        <span class="head-title">登录日志看板</span>
        <span class="head-desc">登录趋势 · 失败预警 · 账号与来源分布</span>
      </div>
      <div class="head-actions">
        <el-radio-group v-model="platform" size="small" @change="load">
          <el-radio-button label="" >两端合计</el-radio-button>
          <el-radio-button label="admin">管理后台</el-radio-button>
          <el-radio-button label="mall">小程序/H5</el-radio-button>
        </el-radio-group>
        <span class="head-time">更新于 {{ data?.updatedAt || '—' }}</span>
        <el-button size="small" :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
      </div>
    </template>

    <!-- 概览指标 -->
    <div class="kpi-row">
      <div class="kpi">
        <div class="kpi-label">今日登录</div>
        <div class="kpi-value">{{ loaded ? fmt(ov.todayTotal) : '—' }}</div>
        <div class="kpi-sub">其中成功 <b>{{ loaded ? fmt(ov.todaySuccess) : '—' }}</b> 次</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">今日失败</div>
        <div class="kpi-value" :class="{ bad: (ov.todayFail || 0) > 0 }">{{ loaded ? fmt(ov.todayFail) : '—' }}</div>
        <div class="kpi-sub">近 7 日失败 <b>{{ loaded ? fmt(ov.weekFail) : '—' }}</b> 次</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">今日失败率</div>
        <div class="kpi-value" :class="{ bad: (ov.todayFailRate || 0) > 0 }">{{ loaded ? (ov.todayFailRate ?? 0) + '%' : '—' }}</div>
        <div class="kpi-sub">失败次数 / 今日登录次数</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">今日登录账号</div>
        <div class="kpi-value">{{ loaded ? fmt(ov.todayUsers) : '—' }}</div>
        <div class="kpi-sub">近 7 日登录 <b>{{ loaded ? fmt(ov.weekTotal) : '—' }}</b> 次 / 累计 {{ loaded ? fmt(ov.total) : '—' }} 次</div>
      </div>
    </div>

    <!-- 趋势与分布 -->
    <div class="chart-row">
      <div class="panel">
        <div class="panel-title">近 14 天登录趋势</div>
        <div ref="trendRef" class="chart"></div>
      </div>
      <div class="panel">
        <div class="panel-title">今日 24 小时登录分布</div>
        <div ref="hourRef" class="chart"></div>
      </div>
    </div>

    <!-- TOP 榜 -->
    <div class="list-row">
      <div v-for="list in topLists" :key="list.title" class="panel">
        <div class="panel-title">{{ list.title }}</div>
        <div v-if="!list.rows.length" class="empty">暂无数据</div>
        <ul v-else class="rank">
          <li v-for="(r, i) in list.rows" :key="r.k">
            <span class="rank-no" :class="{ top: i < 3 }">{{ i + 1 }}</span>
            <span class="rank-label" :title="r.k">{{ r.k || '未知' }}</span>
            <span class="rank-value">{{ r.v }}</span>
          </li>
        </ul>
      </div>
    </div>

    <!-- 最近失败 -->
    <div class="panel">
      <div class="panel-title">最近 10 条失败登录</div>
      <DataTable :columns="failColumns" :data="data?.recentFails || []" :show-pager="false" empty-text="暂无失败记录">
        <template #platform="{ row }">{{ row.platform === 'mall' ? '小程序/H5' : '管理后台' }}</template>
      </DataTable>
    </div>
  </PageWrap>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import * as echarts from 'echarts'
import { Refresh } from '@element-plus/icons-vue'
import PageWrap from '../../../components/PageWrap.vue'
import DataTable from '../../../components/DataTable.vue'
import type { ColumnConfig } from '../../../components/table.types'
import { getLoginLogBoard } from '../../../api'

/** 最近失败列表列配置（DataTable 统一渲染） */
const failColumns: ColumnConfig[] = [
  { prop: 'platform',  label: '端',     minWidth: 100, slot: 'platform' },
  { prop: 'loginTime', label: '时间',   minWidth: 160 },
  { prop: 'username',  label: '登录名', minWidth: 110 },
  { prop: 'realName',  label: '姓名',   minWidth: 90 },
  { prop: 'ip',        label: 'IP',     minWidth: 120 },
  { prop: 'location',  label: '地点',   minWidth: 140 },
  { prop: 'message',   label: '原因',   minWidth: 160 }
]

const data = ref<any>(null)
const loading = ref(false)
const loaded = ref(false)
const platform = ref('')
const ov = reactive<any>({})

const trendRef = ref<HTMLElement>()
const hourRef = ref<HTMLElement>()
let trendChart: echarts.ECharts | null = null
let hourChart: echarts.ECharts | null = null

const fmt = (n: any) => (n == null ? '—' : Number(n).toLocaleString())

const topLists = computed(() => [
  { title: '登录用户 TOP8', rows: data.value?.topUsers || [] },
  { title: '登录地点 TOP8', rows: data.value?.topLocations || [] },
  { title: '失败原因 TOP6', rows: data.value?.failReasons || [] }
])

function renderCharts() {
  if (!data.value) return
  const d = data.value
  if (trendRef.value) {
    trendChart = trendChart || echarts.init(trendRef.value)
    trendChart.setOption({
      grid: { left: 40, right: 16, top: 32, bottom: 28 },
      tooltip: { trigger: 'axis' },
      legend: { top: 0, right: 8, itemWidth: 10, itemHeight: 10 },
      xAxis: { type: 'category', data: d.dates, boundaryGap: false },
      yAxis: { type: 'value', minInterval: 1 },
      series: [
        { name: '成功', type: 'line', smooth: true, data: d.success, itemStyle: { color: '#2a9d8f' }, areaStyle: { opacity: 0.15 } },
        { name: '失败', type: 'line', smooth: true, data: d.fail, itemStyle: { color: '#e63946' }, areaStyle: { opacity: 0.12 } }
      ]
    }, true)
  }
  if (hourRef.value) {
    hourChart = hourChart || echarts.init(hourRef.value)
    hourChart.setOption({
      grid: { left: 40, right: 16, top: 24, bottom: 28 },
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: Array.from({ length: 24 }, (_, h) => String(h).padStart(2, '0') + ':00') },
      yAxis: { type: 'value', minInterval: 1 },
      series: [{ name: '登录次数', type: 'bar', data: d.hourly, itemStyle: { color: '#457b9d', borderRadius: [3, 3, 0, 0] } }]
    }, true)
  }
}

function onResize() {
  trendChart?.resize()
  hourChart?.resize()
}

async function load() {
  loading.value = true
  try {
    data.value = await getLoginLogBoard(platform.value || undefined)
    Object.assign(ov, data.value?.overview || {})
    loaded.value = true
    await nextTick()
    renderCharts()
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  load()
  window.addEventListener('resize', onResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  trendChart?.dispose()
  hourChart?.dispose()
})
</script>

<style scoped>
.head { display: flex; align-items: baseline; gap: 12px; }
.head-title { font-size: 15px; font-weight: 600; }
.head-desc { font-size: 12px; color: var(--ui-text-3); }
.head-actions { display: flex; align-items: center; justify-content: flex-end; gap: 10px; }
.head-time { font-size: 12px; color: var(--ui-text-3); }

.kpi-row { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; }
.kpi { border: 1px solid var(--ui-border); border-radius: var(--ui-radius-lg); padding: 14px; background: var(--ui-bg-soft, transparent); }
.kpi-label { font-size: 12px; color: var(--ui-text-3); }
.kpi-value { font-size: 26px; font-weight: 600; margin: 6px 0 4px; color: var(--ui-text-1); }
.kpi-value.bad { color: #e63946; }
.kpi-sub { font-size: 12px; color: var(--ui-text-3); }

.chart-row { display: grid; grid-template-columns: 3fr 2fr; gap: 12px; margin-top: 12px; }
.panel { border: 1px solid var(--ui-border); border-radius: var(--ui-radius-lg); padding: 12px; }
.panel-title { font-size: 13px; font-weight: 600; margin-bottom: 8px; color: var(--ui-text-1); }
.chart { height: 260px; }

.list-row { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; margin: 12px 0; }
.rank { list-style: none; padding: 0; margin: 0; }
.rank li { display: flex; align-items: center; gap: 8px; padding: 6px 0; font-size: 13px; }
.rank-no { width: 18px; height: 18px; line-height: 18px; text-align: center; border-radius: 50%; background: var(--ui-bg-soft, #f2f3f5); color: var(--ui-text-3); font-size: 12px; flex: none; }
.rank-no.top { background: #e63946; color: #fff; }
.rank-label { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.rank-value { color: var(--ui-text-2); font-weight: 600; }
.empty { color: var(--ui-text-3); font-size: 12px; padding: 12px 0; }

@media (max-width: 1200px) {
  .kpi-row { grid-template-columns: repeat(2, 1fr); }
  .chart-row { grid-template-columns: 1fr; }
  .list-row { grid-template-columns: 1fr; }
}
</style>

