<template>
  <div class="user-page">
    <el-card shadow="never" class="user-card">
      <template #header>
        <div class="user-card__header">
          <div>
            <div class="user-card__title">用户管理</div>
            <div class="user-card__subtitle">查看系统账号状态，并直接在数据库中维护用户角色与启用状态。</div>
          </div>
          <el-button type="primary" class="create-user-button" @click="openCreateDialog">
            新建用户
          </el-button>
        </div>
      </template>

      <el-table v-loading="loadingUsers" :data="users" border class="user-table">
        <el-table-column prop="username" label="账号" min-width="160" />
        <el-table-column label="角色" min-width="160">
          <template #default="{ row }">
            <el-select
              :model-value="row.role"
              size="small"
              class="user-role-select"
              @change="(value) => handleRoleChange(row, value)"
            >
              <el-option label="管理员" value="ADMIN" />
              <el-option label="普通用户" value="USER" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column prop="email" label="邮箱" min-width="180">
          <template #default="{ row }">
            {{ row.email || '未绑定' }}
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" min-width="160">
          <template #default="{ row }">
            {{ row.phone || '未绑定' }}
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="注册时间" min-width="200" />
        <el-table-column label="状态" width="160">
          <template #default="{ row }">
            <el-switch
              :model-value="row.status === 1"
              active-text="启用"
              inactive-text="禁用"
              @change="(value) => handleStatusChange(row, value)"
            />
          </template>
        </el-table-column>
      </el-table>

      <div class="user-pagination">
        <el-pagination
          background
          layout="total, prev, pager, next"
          :current-page="userPage"
          :page-size="userSize"
          :total="userTotal"
          @current-change="handleUserPageChange"
        />
      </div>
    </el-card>

    <el-dialog
      v-model="createDialogVisible"
      title="新建用户"
      width="520px"
      destroy-on-close
      class="create-user-dialog"
    >
      <el-form
        ref="createUserFormRef"
        :model="createUserForm"
        :rules="createUserRules"
        label-width="96px"
      >
        <el-form-item label="用户名" prop="username">
          <el-input v-model="createUserForm.username" placeholder="请输入登录用户名" />
        </el-form-item>
        <el-form-item label="初始密码" prop="password">
          <el-input
            v-model="createUserForm.password"
            type="password"
            show-password
            placeholder="请输入初始密码"
          />
        </el-form-item>
        <el-form-item label="角色" prop="role">
          <el-select v-model="createUserForm.role" class="full-width">
            <el-option label="普通用户" value="USER" />
            <el-option label="管理员" value="ADMIN" />
          </el-select>
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="createUserForm.email" placeholder="可选，用于后续绑定" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="createUserForm.phone" placeholder="可选，用于后续绑定" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="createUserForm.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>

      <template #footer>
        <div class="dialog-footer">
          <el-button @click="closeCreateDialog">取消</el-button>
          <el-button type="primary" :loading="creatingUser" @click="submitCreateUser">
            创建用户
          </el-button>
        </div>
      </template>
    </el-dialog>

    <el-card shadow="never" class="audit-card">
      <template #header>
        <div class="audit-card__header">
          <div>
            <div class="audit-card__title">问答审计</div>
            <div class="audit-card__subtitle">记录所有用户问答行为，支撑安全审计与问题追溯。</div>
          </div>
        </div>
      </template>

      <el-table v-loading="loadingAudit" :data="auditLogs" border class="audit-table">
        <el-table-column prop="username" label="用户" min-width="120">
          <template #default="{ row }">
            {{ row.username || `用户#${row.userId}` }}
          </template>
        </el-table-column>
        <el-table-column prop="question" label="问题" min-width="260" show-overflow-tooltip />
        <el-table-column prop="answer" label="回答摘要" min-width="320" show-overflow-tooltip />
        <el-table-column prop="createTime" label="时间" min-width="200" />
      </el-table>

      <div class="user-pagination">
        <el-pagination
          background
          layout="total, prev, pager, next"
          :current-page="auditPage"
          :page-size="auditSize"
          :total="auditTotal"
          @current-change="handleAuditPageChange"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { requestJson } from '../../utils/request'

const loadingUsers = ref(false)
const loadingAudit = ref(false)
const creatingUser = ref(false)
const users = ref([])
const auditLogs = ref([])
const createDialogVisible = ref(false)
const createUserFormRef = ref()

const userPage = ref(1)
const userSize = ref(10)
const userTotal = ref(0)

const auditPage = ref(1)
const auditSize = ref(10)
const auditTotal = ref(0)

const createUserForm = reactive({
  username: '',
  password: '',
  role: 'USER',
  email: '',
  phone: '',
  status: 1,
})

const createUserRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 2, max: 32, message: '用户名长度需在 2 到 32 位之间', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入初始密码', trigger: 'blur' },
    { min: 6, max: 64, message: '密码长度需在 6 到 64 位之间', trigger: 'blur' },
  ],
  role: [
    { required: true, message: '请选择角色', trigger: 'change' },
  ],
  status: [
    { required: true, message: '请选择状态', trigger: 'change' },
  ],
}

async function loadUsers() {
  loadingUsers.value = true
  try {
    const payload = await requestJson(`/api/admin/users?page=${userPage.value}&size=${userSize.value}`, {
      method: 'GET',
    })
    users.value = payload.data.records || []
    userTotal.value = payload.data.total || 0
  } catch (error) {
    ElMessage.error(error.message || '用户列表加载失败')
  } finally {
    loadingUsers.value = false
  }
}

async function loadAuditLogs() {
  loadingAudit.value = true
  try {
    const payload = await requestJson(`/api/admin/audit-logs?page=${auditPage.value}&size=${auditSize.value}`, {
      method: 'GET',
    })
    auditLogs.value = payload.data.records || []
    auditTotal.value = payload.data.total || 0
  } catch (error) {
    ElMessage.error(error.message || '审计日志加载失败')
  } finally {
    loadingAudit.value = false
  }
}

async function handleStatusChange(row, enabled) {
  const nextStatus = enabled ? 1 : 0
  try {
    await requestJson(`/api/admin/users/${row.id}/status`, {
      method: 'PUT',
      body: JSON.stringify({
        status: nextStatus,
      }),
    })
    row.status = nextStatus
    ElMessage.success(`用户 ${row.username} 已${enabled ? '启用' : '禁用'}`)
  } catch (error) {
    ElMessage.error(error.message || '用户状态更新失败')
    await loadUsers()
  }
}

async function handleRoleChange(row, role) {
  try {
    await requestJson(`/api/admin/users/${row.id}/role`, {
      method: 'PUT',
      body: JSON.stringify({
        role,
      }),
    })
    row.role = role
    ElMessage.success(`用户 ${row.username} 角色已更新为${role === 'ADMIN' ? '管理员' : '普通用户'}`)
  } catch (error) {
    ElMessage.error(error.message || '用户角色更新失败')
    await loadUsers()
  }
}

async function handleUserPageChange(nextPage) {
  userPage.value = nextPage
  await loadUsers()
}

async function handleAuditPageChange(nextPage) {
  auditPage.value = nextPage
  await loadAuditLogs()
}

function resetCreateUserForm() {
  createUserForm.username = ''
  createUserForm.password = ''
  createUserForm.role = 'USER'
  createUserForm.email = ''
  createUserForm.phone = ''
  createUserForm.status = 1
}

function openCreateDialog() {
  createDialogVisible.value = true
}

function closeCreateDialog() {
  createDialogVisible.value = false
  createUserFormRef.value?.resetFields()
  resetCreateUserForm()
}

async function submitCreateUser() {
  if (!createUserFormRef.value) {
    return
  }

  await createUserFormRef.value.validate()

  creatingUser.value = true
  try {
    await requestJson('/api/admin/users', {
      method: 'POST',
      body: JSON.stringify({
        username: createUserForm.username.trim(),
        password: createUserForm.password,
        role: createUserForm.role,
        email: createUserForm.email.trim(),
        phone: createUserForm.phone.trim(),
        status: createUserForm.status,
      }),
    })
    ElMessage.success('用户创建成功')
    closeCreateDialog()
    userPage.value = 1
    await loadUsers()
  } catch (error) {
    ElMessage.error(error.message || '用户创建失败')
  } finally {
    creatingUser.value = false
  }
}

onMounted(async () => {
  await Promise.all([loadUsers(), loadAuditLogs()])
})
</script>

<style scoped>
.user-page {
  display: grid;
  gap: 20px;
}

.user-card__header,
.audit-card__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.user-card,
.audit-card {
  border: 1px solid #e7edf6;
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.96);
  box-shadow: 0 18px 40px rgba(27, 40, 60, 0.05);
}

.user-card :deep(.el-card__header),
.audit-card :deep(.el-card__header) {
  border-bottom: 1px solid #edf2f7;
  padding: 18px 22px;
}

.user-card__title,
.audit-card__title {
  color: #22324a;
  font-size: 18px;
  font-weight: 800;
}

.user-card__subtitle,
.audit-card__subtitle {
  margin-top: 8px;
  color: #7d8ba0;
  font-size: 13px;
}

.user-pagination {
  display: flex;
  justify-content: flex-end;
  padding-top: 18px;
}

.create-user-button {
  border-radius: 14px;
  padding: 10px 18px;
  box-shadow: 0 10px 24px rgba(64, 158, 255, 0.18);
}

.user-role-select {
  width: 120px;
}

.full-width {
  width: 100%;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
