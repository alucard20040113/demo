<template>
  <div class="feedback-page">
    <el-card shadow="never" class="feedback-card">
      <template #header>
        <div class="feedback-card__header">
          <div>
            <div class="feedback-card__title">反馈管理</div>
            <div class="feedback-card__subtitle">查看用户对系统的意见、问题反馈与功能建议</div>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" :data="records" border class="feedback-table">
        <el-table-column prop="username" label="用户" min-width="120" />
        <el-table-column prop="feedbackType" label="反馈类型" min-width="120" />
        <el-table-column prop="content" label="反馈内容" min-width="340" show-overflow-tooltip />
        <el-table-column prop="contact" label="联系方式" min-width="180">
          <template #default="{ row }">
            {{ row.contact || '未填写' }}
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="提交时间" min-width="200" />
      </el-table>

      <div class="feedback-pagination">
        <el-pagination
          background
          layout="total, prev, pager, next"
          :current-page="page"
          :page-size="size"
          :total="total"
          @current-change="handlePageChange"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { requestJson } from '../../utils/request'

const loading = ref(false)
const records = ref([])
const page = ref(1)
const size = ref(10)
const total = ref(0)

async function loadFeedback() {
  loading.value = true
  try {
    const payload = await requestJson(`/api/admin/feedback?page=${page.value}&size=${size.value}`, {
      method: 'GET',
    })
    records.value = payload.data.records || []
    total.value = payload.data.total || 0
  } catch (error) {
    ElMessage.error(error.message || '反馈列表加载失败')
  } finally {
    loading.value = false
  }
}

async function handlePageChange(nextPage) {
  page.value = nextPage
  await loadFeedback()
}

onMounted(loadFeedback)
</script>

<style scoped>
.feedback-card {
  border: 1px solid #e7edf6;
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.96);
  box-shadow: 0 18px 40px rgba(27, 40, 60, 0.05);
}

.feedback-card :deep(.el-card__header) {
  border-bottom: 1px solid #edf2f7;
  padding: 18px 22px;
}

.feedback-card__title {
  color: #22324a;
  font-size: 18px;
  font-weight: 800;
}

.feedback-card__subtitle {
  margin-top: 8px;
  color: #7d8ba0;
  font-size: 13px;
}

.feedback-pagination {
  display: flex;
  justify-content: flex-end;
  padding-top: 18px;
}
</style>
