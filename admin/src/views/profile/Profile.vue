<template>
  <PageWrap style="max-width: 560px">
    <template #header><b>个人中心</b></template>
    <el-descriptions :column="1" border class="info">
      <el-descriptions-item label="用户名">{{ auth.user?.username }}</el-descriptions-item>
      <el-descriptions-item label="姓名">{{ auth.user?.realName }}</el-descriptions-item>
      <el-descriptions-item label="部门">{{ auth.user?.deptName || '-' }}</el-descriptions-item>
      <el-descriptions-item label="角色">
        <el-tag v-for="r in auth.roles" :key="r" size="small" style="margin-right:6px">{{ r }}</el-tag>
      </el-descriptions-item>
    </el-descriptions>

    <el-divider />
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item label="原密码" prop="oldPassword">
        <el-input v-model="form.oldPassword" type="password" show-password />
      </el-form-item>
      <el-form-item label="新密码" prop="newPassword">
        <el-input v-model="form.newPassword" type="password" show-password />
      </el-form-item>
      <el-form-item label="确认新密码" prop="confirm">
        <el-input v-model="form.confirm" type="password" show-password />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="onSubmit">修改密码</el-button>
      </el-form-item>
    </el-form>
  </PageWrap>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { changePassword } from '../../api'
import { useAuthStore } from '../../stores/auth'

const auth = useAuthStore()
const formRef = ref()
const loading = ref(false)
const form = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const rules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '至少 6 位', trigger: 'blur' }
  ],
  confirm: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    { validator: (r, v, cb) => v === form.newPassword ? cb() : cb(new Error('两次输入不一致')), trigger: 'blur' }
  ]
}

const onSubmit = async () => {
  await formRef.value.validate()
  loading.value = true
  try {
    await changePassword({ oldPassword: form.oldPassword, newPassword: form.newPassword })
    ElMessage.success('密码修改成功')
    Object.assign(form, { oldPassword: '', newPassword: '', confirm: '' })
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.info { margin-bottom: 8px; }
</style>
