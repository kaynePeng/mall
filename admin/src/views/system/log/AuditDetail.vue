<template>
  <PageWrap>
      <div class="detail-head">
        <div class="head-left">
          <el-button link :icon="ArrowLeft" @click="$router.back()">返回</el-button>
          <span class="title">操作详情</span>
          <el-tag v-if="row" :type="row.result === '成功' ? 'success' : 'danger'" effect="light" size="small">{{ row.result }}</el-tag>
        </div>
        <div v-if="row" class="summary">
          {{ row.operatorName || '—' }}({{ row.operatorNo || '—' }})·{{ row.createTime || '—' }}·耗时{{ row.costMs }}ms·{{ row.ip || '—' }}
        </div>
      </div>

      <template v-if="row">
        <el-divider />
        <div class="section-title">基础信息</div>
        <el-descriptions :column="2" border>
        <el-descriptions-item label="模块">{{ row.module || '—' }}</el-descriptions-item>
        <el-descriptions-item label="操作类型">{{ row.action || '—' }}</el-descriptions-item>
        <el-descriptions-item label="结果">
          <el-tag :type="row.result === '成功' ? 'success' : 'danger'" size="small">{{ row.result || '—' }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="耗时">{{ row.costMs }}ms</el-descriptions-item>
        <el-descriptions-item label="操作人">
          {{ row.operatorName || '—' }}({{ row.operatorNo || '—' }})
        </el-descriptions-item>
        <el-descriptions-item label="权限">—</el-descriptions-item>
        <el-descriptions-item label="业务ID">{{ row.businessId || '—' }}</el-descriptions-item>
        <el-descriptions-item label="慢操作">{{ row.slow ? '是' : '否' }}</el-descriptions-item>
        <el-descriptions-item label="请求" :span="2">
          <span class="req">{{ row.method }} {{ row.uri || '—' }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="来源页面">{{ row.page || '—' }}</el-descriptions-item>
        <el-descriptions-item label="操作时间">{{ row.createTime || '—' }}</el-descriptions-item>
        <el-descriptions-item label="TraceId">
          <code class="mono">{{ row.traceId || '—' }}</code>
        </el-descriptions-item>
        <el-descriptions-item label="EventId">
          <code class="mono">{{ row.eventId || '—' }}</code>
        </el-descriptions-item>
        <el-descriptions-item v-if="row.exceptionType" label="异常类型">
          <code class="mono">{{ row.exceptionType }}</code>
        </el-descriptions-item>
        <el-descriptions-item v-if="row.exceptionMsg" label="异常消息">{{ row.exceptionMsg }}</el-descriptions-item>
      </el-descriptions>
        <el-divider />
        <el-tabs v-model="tab">
        <el-tab-pane label="请求参数" name="req">
          <div class="code-block">
            <div class="code-toolbar">
              <span class="file">{{ tabFile }}</span>
              <el-button link type="primary" :icon="CopyDocument" @click="copy(activeJson)">复制</el-button>
            </div>
            <pre class="code-body">{{ pretty(row.requestParams) }}</pre>
          </div>
        </el-tab-pane>
        <el-tab-pane label="响应内容" name="resp">
          <div class="code-block">
            <div class="code-toolbar">
              <span class="file">{{ tabFile }}</span>
              <el-button link type="primary" :icon="CopyDocument" @click="copy(activeJson)">复制</el-button>
            </div>
            <pre class="code-body">{{ pretty(row.response) }}</pre>
          </div>
        </el-tab-pane>
        <el-tab-pane v-if="row.exceptionStack" label="异常堆栈" name="stack">
          <div class="code-block">
            <div class="code-toolbar">
              <span class="file">exception-stack.txt</span>
              <el-button link type="primary" :icon="CopyDocument" @click="copy(row.exceptionStack)">复制</el-button>
            </div>
            <pre class="code-body stack">{{ row.exceptionStack }}</pre>
          </div>
        </el-tab-pane>
      </el-tabs>
      </template>
  </PageWrap>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, CopyDocument } from '@element-plus/icons-vue'
import { getAudit } from '../../../api'

const route = useRoute()
const row = ref(null)
const tab = ref('req')

const tabFile = computed(() => (tab.value === 'stack' ? 'exception-stack.txt' : `${tab.value === 'req' ? 'request-params' : 'response'}.json`))
const activeJson = computed(() => (tab.value === 'stack' ? row.value?.exceptionStack : tab.value === 'req' ? row.value?.requestParams : row.value?.response))

const pretty = (s) => {
  if (!s || !s.trim()) return '(空)'
  try { return JSON.stringify(JSON.parse(s), null, 2) } catch (e) { return s }
}

const copy = (text) => {
  if (!text) { ElMessage.info('没有可复制的内容'); return }
  navigator.clipboard.writeText(text).then(
    () => ElMessage.success('已复制'),
    () => ElMessage.error('复制失败')
  )
}

onMounted(async () => {
  row.value = await getAudit(route.query.id)
})
</script>

<style scoped>
.section-title { font-size: 15px; font-weight: 600; color: var(--ui-text-1, #0f172a); margin-bottom: 14px; }
:deep(.el-divider) { margin: 18px 0; }
.detail-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap; }
.head-left { display: flex; align-items: center; gap: 10px; }
.title { font-size: 16px; font-weight: 700; color: var(--ui-text-1, #0f172a); }
.summary { color: var(--ui-text-2, #475569); font-size: 13px; }
.req { font-family: 'Segoe UI', Consolas, monospace; font-size: 13px; }
.mono { font-family: 'Segoe UI', Consolas, monospace; font-size: 12.5px; }
.code-block { border: 1px solid var(--ui-border, #eef1f6); border-radius: 10px; overflow: hidden; }
.code-toolbar {
  display: flex; align-items: center; justify-content: space-between;
  padding: 8px 14px; background: #f8fafc; border-bottom: 1px solid var(--ui-border, #eef1f6);
}
.file { font-size: 13px; color: var(--ui-text-2, #475569); }
.code-body {
  margin: 0; padding: 14px 16px; font-family: 'Segoe UI', Consolas, 'Courier New', monospace;
  font-size: 12.5px; line-height: 1.6; color: #334155; background: #fff;
  overflow: auto; max-height: 420px;
}
.code-body.stack { color: #b91c1c; }
</style>

