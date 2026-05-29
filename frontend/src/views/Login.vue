<template>
  <div class="login-page">
    <div class="login-page__glow login-page__glow--blue"></div>
    <div class="login-page__glow login-page__glow--green"></div>

    <el-card class="login-card" shadow="never">
      <div class="login-card__badge">GraphRAG</div>
      <h1 class="login-card__title">基于知识图谱的变压器状态诊断系统</h1>
      <p class="login-card__subtitle">
        请选择入口并登录，进入知识图谱驱动的变压器诊断平台。
      </p>

      <el-radio-group v-model="entryType" size="large" class="entry-segmented">
        <el-radio-button label="user" value="user">用户入口</el-radio-button>
        <el-radio-button label="admin" value="admin">管理员入口</el-radio-button>
      </el-radio-group>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        class="login-form"
        @submit.prevent
      >
        <el-form-item label="用户名" prop="username">
          <el-input
            v-model="form.username"
            size="large"
            placeholder="请输入用户名"
            :prefix-icon="User"
            @keyup.enter="handleLogin"
          />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            size="large"
            placeholder="请输入密码"
            :prefix-icon="Lock"
            @keyup.enter="handleLogin"
          />
        </el-form-item>

        <el-button
          class="login-form__submit"
          type="primary"
          size="large"
          :loading="submitting"
          @click="handleLogin"
        >
          {{ entryType === 'admin' ? '进入后台管理' : '进入诊断工作台' }}
        </el-button>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { requestJson } from '../utils/request'
import { canEnterAdmin, normalizeRole, resolveEntryRoute } from '../utils/auth'

const router = useRouter()
const formRef = ref(null)
const submitting = ref(false)
const entryType = ref('user')

const form = reactive({
  username: '',
  password: '',
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

async function handleLogin() {
  if (!formRef.value || submitting.value) {
    return
  }

  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }

  submitting.value = true

  try {
    const payload = await requestJson('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({
        username: form.username.trim(),
        password: form.password,
      }),
    })

    const token = payload?.data?.token
    const role = normalizeRole(payload?.data?.role)
    const username = payload?.data?.username || form.username.trim()

    if (!token) {
      throw new Error('登录成功，但未获取到令牌')
    }

    if (!canEnterAdmin(role, entryType.value)) {
      throw new Error('当前账号无管理员权限，请使用管理员账号登录')
    }

    localStorage.setItem('token', token)
    localStorage.setItem('role', role)
    localStorage.setItem('username', username)

    const nextRoute = resolveEntryRoute(role, entryType.value)
    ElMessage.success(entryType.value === 'admin' ? '管理员登录成功' : '登录成功')
    router.push(nextRoute)
  } catch (error) {
    localStorage.removeItem('token')
    localStorage.removeItem('role')
    localStorage.removeItem('username')
    ElMessage.error(error.message || '登录失败，请稍后重试')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
:global(body) {
  margin: 0;
}

:global(#app) {
  min-height: 100vh;
}

.login-page {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  padding: 24px;
  overflow: hidden;
  background:
    radial-gradient(circle at 18% 20%, rgba(58, 118, 246, 0.12), transparent 24%),
    radial-gradient(circle at 82% 78%, rgba(71, 191, 98, 0.12), transparent 24%),
    linear-gradient(180deg, #f6f9fc 0%, #eef3f8 100%);
  font-family:
    'MiSans',
    'HarmonyOS Sans SC',
    'PingFang SC',
    'Noto Sans SC',
    sans-serif;
}

.login-page__glow {
  position: absolute;
  width: 360px;
  height: 360px;
  border-radius: 999px;
  filter: blur(80px);
  opacity: 0.5;
  pointer-events: none;
}

.login-page__glow--blue {
  top: 8%;
  left: 10%;
  background: rgba(58, 118, 246, 0.18);
}

.login-page__glow--green {
  right: 8%;
  bottom: 10%;
  background: rgba(71, 191, 98, 0.18);
}

.login-card {
  position: relative;
  z-index: 1;
  width: min(460px, 100%);
  padding: 14px 8px 8px;
  border: 1px solid rgba(227, 234, 243, 0.95);
  border-radius: 28px;
  background: rgba(255, 255, 255, 0.88);
  box-shadow:
    0 28px 64px rgba(25, 42, 70, 0.12),
    inset 0 1px 0 rgba(255, 255, 255, 0.65);
  backdrop-filter: blur(22px);
}

.login-card__badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 6px 12px;
  border: 1px solid #e1e9f4;
  border-radius: 999px;
  color: #4d6d92;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.08em;
}

.login-card__title {
  margin: 18px 0 10px;
  color: #20324b;
  font-size: 30px;
  line-height: 1.2;
  letter-spacing: -0.03em;
}

.login-card__subtitle {
  margin: 0 0 24px;
  color: #7c8ba0;
  font-size: 14px;
  line-height: 1.8;
}

.entry-segmented {
  display: flex;
  width: 100%;
  margin-bottom: 22px;
  padding: 6px;
  border-radius: 18px;
  background: #f7f8fa;
  box-sizing: border-box;
}

.entry-segmented :deep(.el-radio-button) {
  flex: 1;
}

.entry-segmented :deep(.el-radio-button__inner) {
  width: 100%;
  min-height: 44px;
  border: none;
  border-radius: 14px;
  background: transparent;
  color: #607084;
  font-size: 14px;
  font-weight: 700;
  line-height: 44px;
  box-shadow: none;
  transition:
    background 0.2s ease,
    color 0.2s ease,
    box-shadow 0.2s ease,
    transform 0.2s ease;
}

.entry-segmented :deep(.el-radio-button:first-child .el-radio-button__inner),
.entry-segmented :deep(.el-radio-button:last-child .el-radio-button__inner) {
  border-radius: 14px;
}

.entry-segmented :deep(.el-radio-button__original-radio:checked + .el-radio-button__inner) {
  background: linear-gradient(135deg, #409eff, #5ea9ff);
  color: #ffffff;
  box-shadow: none;
}

.entry-segmented :deep(.el-radio-button__inner:hover) {
  color: #2d74d7;
}

.login-form :deep(.el-form-item) {
  margin-bottom: 20px;
}

.login-form :deep(.el-form-item__label) {
  padding-bottom: 8px;
  color: #51637b;
  font-weight: 700;
}

.login-form :deep(.el-input__wrapper) {
  min-height: 50px;
  border-radius: 14px;
  background: #ffffff;
  box-shadow: 0 0 0 1px #ebeef5;
  transition:
    box-shadow 0.18s ease,
    transform 0.18s ease;
}

.login-form :deep(.el-input__wrapper:hover) {
  transform: translateY(-1px);
  box-shadow: 0 0 0 1px #e2e7f0;
}

.login-form :deep(.el-input__wrapper.is-focus) {
  box-shadow:
    0 0 0 1px #409eff,
    0 12px 22px rgba(74, 124, 242, 0.12);
}

.login-form :deep(.el-input__prefix-inner) {
  color: #8ca0b8;
}

.login-form__submit {
  width: 100%;
  min-height: 50px;
  margin-top: 6px;
  border: none;
  border-radius: 14px;
  background: linear-gradient(135deg, #3a76f6, #5b8fff);
  box-shadow: 0 16px 30px rgba(58, 118, 246, 0.24);
  transition:
    transform 0.18s ease,
    box-shadow 0.18s ease,
    filter 0.18s ease;
}

.login-form__submit:hover {
  transform: translateY(-1px);
  box-shadow: 0 20px 34px rgba(58, 118, 246, 0.28);
  filter: brightness(1.02);
}

.login-form__submit:active {
  transform: translateY(0);
  box-shadow: 0 10px 18px rgba(58, 118, 246, 0.22);
}
</style>
