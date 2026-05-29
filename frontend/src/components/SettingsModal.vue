<template>
  <el-dialog
    :model-value="props.modelValue"
    width="860px"
    top="8vh"
    destroy-on-close
    append-to-body
    class="settings-modal"
    @close="emit('update:modelValue', false)"
  >
    <template #header>
      <div class="settings-modal__header">
        <div class="settings-modal__title">系统设置</div>
        <div class="settings-modal__subtitle">管理主题、账号资料与对话数据</div>
      </div>
    </template>

    <div class="settings-layout">
      <aside class="settings-nav">
        <button
          v-for="item in navItems"
          :key="item.key"
          type="button"
          class="settings-nav__item"
          :class="{ 'settings-nav__item--active': activeTab === item.key }"
          @click="activeTab = item.key"
        >
          {{ item.label }}
        </button>
      </aside>

      <section class="settings-content">
        <div v-if="activeTab === 'general'" class="settings-panel">
          <div class="settings-panel__title">通用设置</div>
          <div class="settings-panel__desc">选择系统显示主题。</div>

          <div class="theme-grid">
            <label
              v-for="item in themeOptions"
              :key="item.value"
              class="theme-card"
              :class="{ 'theme-card--active': themeMode === item.value }"
            >
              <input v-model="themeMode" type="radio" :value="item.value" class="theme-card__input" />
              <div class="theme-card__label">{{ item.label }}</div>
              <div class="theme-card__desc">{{ item.desc }}</div>
            </label>
          </div>
        </div>

        <div v-else-if="activeTab === 'account'" class="settings-panel">
          <div class="settings-panel__title">账号管理</div>
          <div class="settings-panel__desc">你可以在这里绑定或修改邮箱与手机号，用于账号资料管理。</div>

          <div v-loading="loadingProfile" class="account-list">
            <div class="account-row">
              <span class="account-row__label">用户名</span>
              <div class="account-row__actions">
                <span class="account-row__value">{{ profile.username || localUsername }}</span>
                <span class="account-row__hint">{{ profile.role === 'ADMIN' ? '管理员' : '普通用户' }}</span>
              </div>
            </div>

            <div class="account-row">
              <span class="account-row__label">邮箱</span>
              <div class="account-row__actions">
                <span class="account-row__value" :class="{ 'account-row__value--muted': !profile.email }">
                  {{ profile.email || '未绑定' }}
                </span>
                <el-button text type="primary" @click="openBindingDialog('email')">
                  {{ profile.email ? '修改' : '绑定' }}
                </el-button>
              </div>
            </div>

            <div class="account-row">
              <span class="account-row__label">手机号</span>
              <div class="account-row__actions">
                <span class="account-row__value" :class="{ 'account-row__value--muted': !profile.phone }">
                  {{ profile.phone || '未绑定' }}
                </span>
                <el-button text type="primary" @click="openBindingDialog('phone')">
                  {{ profile.phone ? '修改' : '绑定' }}
                </el-button>
              </div>
            </div>
          </div>

          <div class="danger-zone">
            <button type="button" class="danger-zone__link" @click="logout">登出当前账号</button>
            <button type="button" class="danger-zone__link danger-zone__link--strong" @click="emit('delete-account')">
              注销账号
            </button>
          </div>
        </div>

        <div v-else class="settings-panel">
          <div class="settings-panel__title">数据管理</div>

          <div class="data-card">
            <div class="data-card__main">
              <div class="data-card__title">导出所有历史对话</div>
              <div class="data-card__desc">
                导出内容中将包含你的账号信息和所有历史对话。导出可能需要一段时间，下载链接的有效期为 7 天。
              </div>
            </div>
            <el-button type="primary" plain :loading="exporting" @click="handleExportChats">导出</el-button>
          </div>

          <div class="data-card">
            <div class="data-card__main">
              <div class="data-card__title">删除所有对话</div>
              <div class="data-card__desc">该操作会清空当前账号下全部历史问答记录，且删除后无法恢复。</div>
            </div>
            <el-button type="danger" plain :loading="clearing" @click="handleClearChats">删除</el-button>
          </div>
        </div>
      </section>
    </div>

    <el-dialog
      :model-value="bindingVisible"
      width="420px"
      append-to-body
      @close="closeBindingDialog"
    >
      <template #header>
        <div class="binding-dialog__title">{{ bindingField === 'email' ? '绑定邮箱' : '绑定手机号' }}</div>
      </template>

      <el-form label-position="top">
        <el-form-item :label="bindingField === 'email' ? '邮箱地址' : '手机号'">
          <el-input
            v-model="bindingValue"
            :placeholder="bindingField === 'email' ? '请输入邮箱地址' : '请输入手机号'"
            size="large"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <div class="binding-dialog__footer">
          <el-button @click="closeBindingDialog">取消</el-button>
          <el-button type="primary" :loading="savingProfile" @click="saveBinding">保存</el-button>
        </div>
      </template>
    </el-dialog>
  </el-dialog>
</template>

<script setup>
import { reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { request, requestJson } from '../utils/request'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits(['update:modelValue', 'clear-chat-stream', 'delete-account'])

const router = useRouter()
const activeTab = ref('general')
const themeMode = ref('system')
const exporting = ref(false)
const clearing = ref(false)
const bindingVisible = ref(false)
const bindingField = ref('email')
const bindingValue = ref('')
const loadingProfile = ref(false)
const savingProfile = ref(false)
const localUsername = localStorage.getItem('username') || '当前用户'

const profile = reactive({
  username: '',
  email: '',
  phone: '',
  role: 'USER',
})

const navItems = [
  { key: 'general', label: '通用设置' },
  { key: 'account', label: '账号管理' },
  { key: 'data', label: '数据管理' },
]

const themeOptions = [
  { value: 'light', label: '浅色', desc: '始终使用浅色外观' },
  { value: 'dark', label: '深色', desc: '始终使用深色外观' },
  { value: 'system', label: '跟随系统', desc: '自动匹配系统设置' },
]

watch(
  () => props.modelValue,
  async (visible) => {
    if (!visible) {
      bindingVisible.value = false
      bindingValue.value = ''
      activeTab.value = 'general'
      return
    }

    if (activeTab.value === 'account') {
      await fetchProfile()
    }
  },
)

watch(
  () => activeTab.value,
  async (tab) => {
    if (tab === 'account' && props.modelValue) {
      await fetchProfile()
    }
  },
)

function logout() {
  localStorage.removeItem('token')
  localStorage.removeItem('role')
  localStorage.removeItem('username')
  emit('update:modelValue', false)
  router.push('/login')
}

async function fetchProfile() {
  if (loadingProfile.value) {
    return
  }

  loadingProfile.value = true
  try {
    const payload = await requestJson('/api/user/profile', {
      method: 'GET',
    })
    const data = payload?.data || {}
    profile.username = data.username || ''
    profile.email = data.email || ''
    profile.phone = data.phone || ''
    profile.role = data.role || 'USER'
  } catch (error) {
    ElMessage.error(error.message || '账号资料加载失败')
  } finally {
    loadingProfile.value = false
  }
}

function openBindingDialog(field) {
  bindingField.value = field
  bindingValue.value = field === 'email' ? profile.email : profile.phone
  bindingVisible.value = true
}

function closeBindingDialog() {
  bindingVisible.value = false
  bindingValue.value = ''
}

async function saveBinding() {
  if (savingProfile.value) {
    return
  }

  const value = bindingValue.value.trim()
  if (!value) {
    ElMessage.warning(bindingField.value === 'email' ? '请输入邮箱地址' : '请输入手机号')
    return
  }

  savingProfile.value = true
  try {
    const payload = await requestJson('/api/user/profile', {
      method: 'PUT',
      body: JSON.stringify({
        email: bindingField.value === 'email' ? value : profile.email,
        phone: bindingField.value === 'phone' ? value : profile.phone,
      }),
    })
    const data = payload?.data || {}
    profile.email = data.email || ''
    profile.phone = data.phone || ''
    profile.role = data.role || profile.role
    profile.username = data.username || profile.username
    ElMessage.success(bindingField.value === 'email' ? '邮箱保存成功' : '手机号保存成功')
    closeBindingDialog()
  } catch (error) {
    ElMessage.error(error.message || '保存失败，请稍后重试')
  } finally {
    savingProfile.value = false
  }
}

async function handleExportChats() {
  if (exporting.value) {
    return
  }

  exporting.value = true
  try {
    const response = await request('/api/user/export-chats', {
      method: 'GET',
    })
    const blob = await response.blob()
    const url = window.URL.createObjectURL(blob)
    const anchor = document.createElement('a')
    const disposition = response.headers.get('Content-Disposition') || ''
    const matchedFileName = disposition.match(/filename=([^;]+)/i)
    const fileName = matchedFileName?.[1] || 'transformer_diagnosis_history.json'

    anchor.href = url
    anchor.download = fileName.replace(/"/g, '')
    document.body.appendChild(anchor)
    anchor.click()
    document.body.removeChild(anchor)
    window.URL.revokeObjectURL(url)
    ElMessage.success('历史对话导出成功')
  } catch (error) {
    ElMessage.error(error.message || '导出失败，请稍后重试')
  } finally {
    exporting.value = false
  }
}

async function handleClearChats() {
  if (clearing.value) {
    return
  }

  try {
    await ElMessageBox.confirm(
      '确认删除当前账号下的全部历史对话吗？该操作不可恢复。',
      '删除确认',
      {
        type: 'warning',
        confirmButtonText: '删除',
        cancelButtonText: '取消',
      },
    )
  } catch {
    return
  }

  clearing.value = true
  try {
    await request('/api/user/clear-chats', {
      method: 'DELETE',
    })
    emit('clear-chat-stream')
    ElMessage.success('所有历史对话已删除')
  } catch (error) {
    ElMessage.error(error.message || '删除失败，请稍后重试')
  } finally {
    clearing.value = false
  }
}
</script>

<style scoped>
.settings-modal :deep(.el-dialog) {
  border: 1px solid #e7ebf2;
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.98);
  box-shadow: 0 26px 60px rgba(27, 40, 60, 0.16);
}

.settings-modal :deep(.el-dialog__header) {
  margin-right: 0;
  padding: 22px 24px 10px;
}

.settings-modal :deep(.el-dialog__body) {
  padding: 8px 24px 24px;
}

.settings-modal__header {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.settings-modal__title {
  font-size: 20px;
  font-weight: 800;
  color: #24364c;
}

.settings-modal__subtitle {
  font-size: 13px;
  color: #8a97a8;
}

.settings-layout {
  display: flex;
  min-height: 520px;
  border-top: 1px solid #eef2f6;
}

.settings-nav {
  width: 180px;
  flex-shrink: 0;
  padding: 18px 16px 0 0;
  border-right: 1px solid #edf1f6;
}

.settings-nav__item {
  display: block;
  width: 100%;
  margin-bottom: 8px;
  padding: 12px 14px;
  border: none;
  border-radius: 14px;
  background: transparent;
  color: #617184;
  text-align: left;
  font-size: 14px;
  font-weight: 700;
  cursor: pointer;
  transition:
    background 0.18s ease,
    color 0.18s ease;
}

.settings-nav__item:hover {
  background: #f4f7fb;
  color: #305dbe;
}

.settings-nav__item--active {
  background: #edf4ff;
  color: #2f6ff2;
}

.settings-content {
  flex: 1;
  min-width: 0;
  padding: 22px 0 0 24px;
}

.settings-panel__title {
  font-size: 18px;
  font-weight: 800;
  color: #24364c;
}

.settings-panel__desc {
  margin-top: 6px;
  margin-bottom: 18px;
  font-size: 13px;
  color: #8a97a8;
}

.theme-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.theme-card {
  position: relative;
  padding: 18px 16px;
  border: 1px solid #e6ebf2;
  border-radius: 18px;
  background: linear-gradient(180deg, #ffffff, #fbfcfe);
  cursor: pointer;
  transition:
    border-color 0.18s ease,
    box-shadow 0.18s ease,
    transform 0.18s ease;
}

.theme-card:hover {
  transform: translateY(-1px);
  border-color: #cdd9ea;
  box-shadow: 0 14px 28px rgba(36, 54, 76, 0.06);
}

.theme-card--active {
  border-color: #4c83f3;
  box-shadow: 0 16px 32px rgba(76, 131, 243, 0.14);
}

.theme-card__input {
  position: absolute;
  opacity: 0;
  pointer-events: none;
}

.theme-card__label {
  font-size: 15px;
  font-weight: 800;
  color: #27384f;
}

.theme-card__desc {
  margin-top: 8px;
  font-size: 12px;
  line-height: 1.7;
  color: #8190a3;
}

.account-list {
  margin-top: 20px;
  border: 1px solid #edf1f6;
  border-radius: 18px;
  overflow: hidden;
  background: #ffffff;
}

.account-row {
  display: flex;
  justify-content: space-between;
  gap: 20px;
  padding: 16px 18px;
  background: #ffffff;
}

.account-row + .account-row {
  border-top: 1px solid #edf1f6;
}

.account-row__label {
  font-size: 13px;
  color: #8694a6;
}

.account-row__actions {
  display: flex;
  align-items: center;
  gap: 14px;
}

.account-row__value {
  font-size: 14px;
  font-weight: 700;
  color: #2b3c52;
}

.account-row__value--muted {
  color: #9aa6b7;
  font-weight: 600;
}

.account-row__hint {
  color: #8b97a8;
  font-size: 12px;
  font-weight: 600;
}

.danger-zone {
  display: flex;
  gap: 20px;
  margin-top: 24px;
}

.danger-zone__link {
  padding: 0;
  border: none;
  background: transparent;
  color: #d75e5e;
  font-size: 14px;
  font-weight: 700;
  cursor: pointer;
}

.danger-zone__link--strong {
  color: #d93030;
}

.data-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 18px 20px;
  margin-top: 16px;
  border: 1px solid #e9eef5;
  border-radius: 18px;
  background: linear-gradient(180deg, #ffffff, #fbfcfe);
}

.data-card__main {
  min-width: 0;
}

.data-card__title {
  font-size: 15px;
  font-weight: 800;
  color: #283950;
}

.data-card__desc {
  margin-top: 8px;
  font-size: 12px;
  line-height: 1.75;
  color: #8a97a8;
}

.binding-dialog__title {
  color: #24364c;
  font-size: 18px;
  font-weight: 800;
}

.binding-dialog__footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@media (max-width: 900px) {
  .settings-layout {
    display: block;
  }

  .settings-nav {
    width: 100%;
    padding: 12px 0 0;
    border-right: none;
    border-bottom: 1px solid #edf1f6;
  }

  .settings-content {
    padding: 18px 0 0;
  }

  .theme-grid {
    grid-template-columns: 1fr;
  }

  .data-card {
    display: block;
  }

  .data-card :deep(.el-button) {
    margin-top: 14px;
  }
}
</style>
