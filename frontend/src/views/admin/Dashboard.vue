<template>
  <div class="dashboard-page">
    <el-row :gutter="18" class="dashboard-metrics" v-loading="loading">
      <el-col v-for="item in metricCards" :key="item.key" :xs="24" :sm="12" :lg="6">
        <el-card shadow="never" class="metric-card">
          <div class="metric-card__icon" :style="{ background: item.iconBg, color: item.iconColor }">
            <el-icon><component :is="item.icon" /></el-icon>
          </div>
          <div class="metric-card__content">
            <div class="metric-card__label">{{ item.label }}</div>
            <div class="metric-card__value">{{ item.value }}</div>
            <div class="metric-card__hint">{{ item.hint }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="trend-card">
      <template #header>
        <div class="trend-card__header">
          <div>
            <div class="trend-card__title">近 7 天系统诊断调用峰值趋势</div>
            <div class="trend-card__subtitle">基于真实 chat_history 数据生成，反映系统近期使用热度</div>
          </div>
        </div>
      </template>

      <div ref="chartRef" class="trend-chart"></div>
    </el-card>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import { Connection, DataAnalysis, Histogram, UserFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { requestJson } from '../../utils/request'

const chartRef = ref(null)
const loading = ref(false)
const dashboardStats = ref({
  totalUsers: 0,
  totalChats: 0,
  totalNodes: 0,
  totalRelations: 0,
  chatTrend: [],
})

let chartInstance = null

const metricCards = computed(() => [
  {
    key: 'users',
    label: '注册用户总数',
    value: dashboardStats.value.totalUsers,
    hint: '系统内已激活的账号规模',
    icon: UserFilled,
    iconBg: 'rgba(58, 118, 246, 0.12)',
    iconColor: '#3a76f6',
  },
  {
    key: 'chats',
    label: '历史诊断总次数',
    value: dashboardStats.value.totalChats,
    hint: '累计沉淀的问答调用记录',
    icon: Histogram,
    iconBg: 'rgba(82, 196, 136, 0.14)',
    iconColor: '#31a96e',
  },
  {
    key: 'nodes',
    label: '图谱节点总数',
    value: dashboardStats.value.totalNodes,
    hint: 'Neo4j 图谱资产规模',
    icon: DataAnalysis,
    iconBg: 'rgba(255, 160, 72, 0.15)',
    iconColor: '#f08a24',
  },
  {
    key: 'relations',
    label: '图谱关系总数',
    value: dashboardStats.value.totalRelations,
    hint: '领域关联链路覆盖情况',
    icon: Connection,
    iconBg: 'rgba(133, 108, 255, 0.14)',
    iconColor: '#6c56ff',
  },
])

async function loadDashboardStats() {
  loading.value = true
  try {
    const payload = await requestJson('/api/admin/dashboard/stats', {
      method: 'GET',
    })
    dashboardStats.value = payload.data
    await nextTick()
    renderChart()
  } catch (error) {
    ElMessage.error(error.message || '数据大盘加载失败')
  } finally {
    loading.value = false
  }
}

function ensureChart() {
  if (!chartRef.value) {
    return
  }

  if (!chartInstance) {
    chartInstance = echarts.init(chartRef.value)
  }
}

function renderChart() {
  ensureChart()
  if (!chartInstance) {
    return
  }

  const dates = dashboardStats.value.chatTrend.map((item) => item.date)
  const values = dashboardStats.value.chatTrend.map((item) => item.count)

  chartInstance.setOption({
    color: ['#3a76f6'],
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(255, 255, 255, 0.98)',
      borderColor: '#dfe6ef',
      borderWidth: 1,
      textStyle: {
        color: '#324054',
      },
    },
    grid: {
      top: 26,
      left: 18,
      right: 18,
      bottom: 18,
      containLabel: true,
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: dates,
      axisLine: {
        lineStyle: {
          color: '#d4dce7',
        },
      },
      axisLabel: {
        color: '#76879d',
      },
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: {
        lineStyle: {
          color: '#edf2f7',
        },
      },
      axisLabel: {
        color: '#76879d',
      },
    },
    series: [
      {
        name: '调用次数',
        type: 'line',
        smooth: true,
        data: values,
        symbol: 'circle',
        symbolSize: 8,
        lineStyle: {
          width: 4,
        },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(58, 118, 246, 0.28)' },
              { offset: 1, color: 'rgba(58, 118, 246, 0.03)' },
            ],
          },
        },
      },
    ],
  })
}

function handleResize() {
  if (chartInstance) {
    chartInstance.resize()
  }
}

onMounted(async () => {
  await nextTick()
  await loadDashboardStats()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  if (chartInstance) {
    chartInstance.dispose()
    chartInstance = null
  }
})
</script>

<style scoped>
.dashboard-page {
  display: grid;
  gap: 20px;
}

.dashboard-metrics {
  margin-bottom: 2px;
}

.metric-card {
  position: relative;
  overflow: hidden;
  border: 1px solid #e7edf6;
  border-radius: 22px;
  background:
    radial-gradient(circle at top right, rgba(58, 118, 246, 0.06), transparent 28%),
    linear-gradient(180deg, #ffffff, #fbfcfe);
  box-shadow: 0 16px 34px rgba(27, 40, 60, 0.05);
}

.metric-card :deep(.el-card__body) {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 22px 20px;
}

.metric-card__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 52px;
  height: 52px;
  border-radius: 16px;
  font-size: 24px;
}

.metric-card__content {
  min-width: 0;
}

.metric-card__label {
  color: #7e8da2;
  font-size: 13px;
  font-weight: 700;
}

.metric-card__value {
  margin-top: 10px;
  color: #22324a;
  font-size: 32px;
  line-height: 1;
  font-weight: 800;
  letter-spacing: -0.04em;
}

.metric-card__hint {
  margin-top: 12px;
  color: #93a0b2;
  font-size: 12px;
}

.trend-card {
  border: 1px solid #e7edf6;
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.96);
  box-shadow: 0 18px 40px rgba(27, 40, 60, 0.05);
}

.trend-card :deep(.el-card__header) {
  border-bottom: 1px solid #edf2f7;
  padding: 18px 22px;
}

.trend-card :deep(.el-card__body) {
  padding: 8px 14px 16px;
}

.trend-card__title {
  color: #22324a;
  font-size: 18px;
  font-weight: 800;
}

.trend-card__subtitle {
  margin-top: 8px;
  color: #7d8ba0;
  font-size: 13px;
}

.trend-chart {
  height: 380px;
}
</style>
