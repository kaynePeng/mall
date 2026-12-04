<script setup lang="ts">
import { useRouter } from 'vue-router'
const router = useRouter()
</script>

<template>
  <div class="error-page">
    <div class="error-code">401</div>
    <h2 class="error-title">无访问权限</h2>
    <p class="error-desc">抱歉，你没有权限访问该页面。<br />如有需要，请联系管理员开通相应权限。</p>
    <el-button type="primary" size="large" @click="router.push('/')">返回首页</el-button>
  </div>
</template>

<style scoped>
.error-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 16px;
  background: #f5f7fa;
}
.error-code {
  font-size: 96px;
  font-weight: 700;
  line-height: 1;
  color: var(--el-color-primary, #2563eb);
}
.error-title {
  font-size: 24px;
  font-weight: 600;
  color: #303133;
  margin: 0;
}
.error-desc {
  font-size: 14px;
  color: #909399;
  text-align: center;
  margin: 0;
}
</style>
