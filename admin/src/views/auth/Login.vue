<template>
  <div class="login-page">
    <div class="login-card">
      <!-- 左侧 · 品牌插画区 -->
      <aside class="brand">
        <div class="brand-top">
          <div class="logo-mark">
            <SvgIcon class="logo-mark-icon" name="svg-brand-sys-logo"
                     width="100%" height="100%" color="var(--ui-primary)" />
          </div>
          <div class="wordmark">
            <span class="en">MALL ADMIN</span>
            <span class="zh">商城管理后台</span>
          </div>
        </div>

        <div class="brand-illustration">
          <img src="/login-illustration.png" alt="系统协作插画" />
        </div>

        <p class="brand-slogan">商品上架、订单发货、售后处理——商城日常运营，一处完成。</p>
      </aside>

      <!-- 右侧 · 登录表单 -->
      <main class="form-wrap">
        <div class="form-card">
          <h2>欢迎回来</h2>
          <p class="sub">Hello, welcome back · 登录以继续使用系统</p>

          <el-form ref="formRef" :model="form" :rules="rules" size="large" @submit.prevent>
            <el-form-item prop="username">
              <el-input v-model="form.username" placeholder="用户名" :prefix-icon="User" />
            </el-form-item>
            <el-form-item prop="password">
              <el-input v-model="form.password" type="password" placeholder="密码" show-password
                        :prefix-icon="Lock" @keyup.enter="onSubmit" />
            </el-form-item>
            <div class="form-row">
              <el-checkbox v-model="remember">记住我</el-checkbox>
              <a class="forgot" href="#">忘记密码？</a>
            </div>
            <el-button type="primary" class="login-btn" :loading="loading" @click="onSubmit">
              登 录
            </el-button>
          </el-form>

          <div class="foot">© 2026 商城管理后台 · Mall Management Platform</div>
        </div>
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { useAuthStore } from '../../stores/auth'
import SvgIcon from '../../components/SvgIcon.vue'

const router = useRouter()
const auth = useAuthStore()
const formRef = ref()
const loading = ref(false)
const remember = ref(true)
const form = ref({ username: 'admin', password: '123456' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const onSubmit = async () => {
  await formRef.value.validate()
  loading.value = true
  try {
    await auth.login(form.value)
    ElMessage.success('登录成功')
    // 首页由菜单决定：跳根路径，由路由守卫重定向到第一个可见叶子菜单（如 /goods）
    router.push('/')
  } catch (e) {
    /* 错误已由拦截器提示 */
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px 24px;
  position: relative;
  overflow: hidden;
  background:
    radial-gradient(800px 500px at 12% 10%, var(--ui-primary-weak), transparent 60%),
    radial-gradient(800px 500px at 90% 90%, var(--ui-primary-weak), transparent 55%),
    var(--ui-bg-deep);
}

/* ── 居中卡片 ── */
.login-card {
  position: relative;
  width: 100%;
  max-width: 1020px;
  background: var(--ui-card);
  border-radius: 24px;
  overflow: hidden;
  display: grid;
  grid-template-columns: 1.05fr 1fr;
  box-shadow:
    0 2px 6px rgba(15, 23, 42, .05),
    0 24px 60px -24px rgba(15, 23, 42, .18);
}

/* ── 左侧品牌插画区 ── */
.brand {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 36px 38px 30px;
  background: linear-gradient(165deg, var(--ui-primary-weak) 0%, var(--ui-bg-deep) 100%);
}
.brand::before,
.brand::after {
  content: "";
  position: absolute;
  border-radius: 24px;
  background: var(--ui-primary-weak);
  opacity: .7;
  pointer-events: none;
}
.brand::before { width: 120px; height: 120px; right: -40px; top: 40px; transform: rotate(20deg); }
.brand::after { width: 90px; height: 90px; left: -30px; bottom: 30px; transform: rotate(-15deg); }

.brand-top { position: relative; z-index: 1; display: flex; align-items: center; gap: 14px; }
.logo-mark {
  width: 40px; height: 40px; flex: none;
  border-radius: 10px;
  overflow: hidden;
  box-shadow: 0 6px 18px -4px color-mix(in srgb, var(--ui-primary) 55%, transparent);
}
.logo-mark-icon { width: 100%; height: 100%; }
.wordmark { display: flex; flex-direction: column; line-height: 1.1; }
.wordmark .en { font-size: 19px; font-weight: 700; letter-spacing: .14em; color: var(--ui-text-1); font-family: "Space Grotesk", "Inter", sans-serif; }
.wordmark .zh { font-size: 11.5px; color: var(--ui-text-3); letter-spacing: .08em; margin-top: 3px; }

.brand-illustration {
  position: relative; z-index: 1;
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px 0;
}
.brand-illustration img { width: 100%; max-width: 420px; height: auto; }

.brand-slogan {
  position: relative; z-index: 1;
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--ui-text-2);
  max-width: 100%;
}

/* ── 右侧表单区 ── */
.form-wrap {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 48px 44px;
}
.form-card { width: 100%; max-width: 360px; }
.form-card h2 {
  font-size: 28px;
  font-weight: 700;
  color: var(--ui-text-1);
  letter-spacing: -.01em;
}
.form-card .sub { font-size: 13.5px; color: var(--ui-text-3); margin: 8px 0 30px; }

.form-row { display: flex; align-items: center; justify-content: space-between; margin: 4px 0 22px; font-size: 13px; }
.forgot { color: var(--ui-primary); font-weight: 500; text-decoration: none; }
.login-btn {
  width: 100%; height: 46px; font-size: 15px; font-weight: 600; letter-spacing: .06em;
  background: var(--ui-primary); border-color: var(--ui-primary);
}
.login-btn:hover { background: var(--el-color-primary-dark-2); border-color: var(--el-color-primary-dark-2); }

.foot { margin-top: 24px; text-align: center; font-size: 11.5px; color: var(--ui-text-3); }

@media (max-width: 900px) {
  .login-card { grid-template-columns: 1fr; max-width: 440px; }
  .brand { display: none; }
}
</style>

