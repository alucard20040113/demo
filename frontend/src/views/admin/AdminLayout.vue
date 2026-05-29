<template>
  <div class="admin-shell">
    <el-container class="admin-container">
      <el-aside width="236px" class="admin-aside">
        <div class="admin-brand">
          <div class="admin-brand__badge">Admin</div>
          <div>
            <div class="admin-brand__title">GraphRAG 后台</div>
            <div class="admin-brand__subtitle">系统运营与知识管理</div>
          </div>
        </div>

        <el-menu
          :default-active="activeMenu"
          class="admin-menu"
          background-color="#0f1726"
          text-color="#94a3b8"
          active-text-color="#f8fafc"
          @select="handleSelect"
        >
          <el-menu-item index="/admin/dashboard">
            <el-icon><DataBoard /></el-icon>
            <span>数据大盘</span>
          </el-menu-item>

          <el-menu-item index="/admin/kg-manager">
            <el-icon><Share /></el-icon>
            <span>图谱管理</span>
          </el-menu-item>

          <el-menu-item index="/admin/users">
            <el-icon><User /></el-icon>
            <span>用户管理</span>
          </el-menu-item>

          <el-menu-item index="/admin/feedback">
            <el-icon><ChatDotRound /></el-icon>
            <span>反馈管理</span>
          </el-menu-item>
        </el-menu>
      </el-aside>

      <el-container>
        <el-header class="admin-header">
          <div>
            <div class="admin-header__title">变压器 GraphRAG 后台管理系统</div>
            <div class="admin-header__subtitle">监控双库数据、维护图谱资产与审计用户行为</div>
          </div>

          <div class="admin-header__actions">
            <el-button text @click="router.push('/graphrag')">返回诊断页</el-button>
            <el-button type="danger" plain @click="logout">退出登录</el-button>
          </div>
        </el-header>

        <el-main class="admin-main">
          <router-view />
        </el-main>
      </el-container>
    </el-container>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ChatDotRound, DataBoard, Share, User } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()

const activeMenu = computed(() => route.path)

function handleSelect(index) {
  if (index !== route.path) {
    router.push(index)
  }
}

function logout() {
  localStorage.removeItem('token')
  localStorage.removeItem('role')
  localStorage.removeItem('username')
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
:global(body) {
  margin: 0;
}

.admin-shell {
  min-height: 100vh;
  background:
    radial-gradient(circle at top left, rgba(58, 118, 246, 0.08), transparent 18%),
    linear-gradient(180deg, #f3f7fb 0%, #edf2f7 100%);
  font-family:
    'MiSans',
    'HarmonyOS Sans SC',
    'PingFang SC',
    'Noto Sans SC',
    sans-serif;
}

.admin-container {
  min-height: 100vh;
}

.admin-aside {
  display: flex;
  flex-direction: column;
  background:
    linear-gradient(180deg, rgba(15, 23, 38, 0.98), rgba(10, 16, 30, 1)),
    #0f1726;
  border-right: 1px solid rgba(148, 163, 184, 0.08);
  box-shadow: 12px 0 30px rgba(15, 23, 38, 0.18);
}

.admin-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 22px 18px 18px;
}

.admin-brand__badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 46px;
  height: 46px;
  border-radius: 14px;
  background: linear-gradient(135deg, #3a76f6, #50b5ff);
  color: #ffffff;
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0.08em;
  box-shadow: 0 14px 28px rgba(58, 118, 246, 0.28);
}

.admin-brand__title {
  color: #f8fafc;
  font-size: 16px;
  font-weight: 800;
}

.admin-brand__subtitle {
  margin-top: 4px;
  color: #7f8da2;
  font-size: 12px;
}

.admin-menu {
  border-right: none;
  flex: 1;
}

.admin-menu :deep(.el-menu-item) {
  margin: 6px 12px;
  border-radius: 12px;
  font-weight: 700;
}

.admin-menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(135deg, rgba(58, 118, 246, 0.94), rgba(82, 164, 255, 0.88));
  box-shadow: 0 12px 24px rgba(58, 118, 246, 0.22);
}

.admin-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 78px;
  padding: 0 24px;
  border-bottom: 1px solid #e6edf5;
  background: rgba(255, 255, 255, 0.88);
  backdrop-filter: blur(16px);
}

.admin-header__title {
  color: #22324a;
  font-size: 19px;
  font-weight: 800;
}

.admin-header__subtitle {
  margin-top: 6px;
  color: #7c8ba0;
  font-size: 13px;
}

.admin-header__actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.admin-main {
  padding: 22px;
}

@media (max-width: 960px) {
  .admin-header {
    height: auto;
    padding: 16px;
    align-items: flex-start;
    gap: 12px;
    flex-direction: column;
  }
}
</style>
