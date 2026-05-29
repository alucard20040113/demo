<template>
  <div class="kg-page">
    <el-card shadow="never" class="kg-card">
      <template #header>
        <div class="kg-card__header">
          <div>
            <div class="kg-card__title">图谱知识管理</div>
            <div class="kg-card__subtitle">维护核心节点与关系结构，持续扩展诊断知识图谱。</div>
          </div>

          <el-button type="primary" @click="dialogVisible = true">新增节点</el-button>
        </div>
      </template>

      <div class="kg-toolbar">
        <el-input
          v-model="keyword"
          clearable
          placeholder="搜索节点名称"
          class="kg-toolbar__input"
        />
        <el-select v-model="selectedLabel" clearable placeholder="筛选节点类型" class="kg-toolbar__select">
          <el-option v-for="item in labelOptions" :key="item" :label="item" :value="item" />
        </el-select>
      </div>

      <el-table v-loading="loading" :data="filteredNodes" border class="kg-table">
        <el-table-column prop="name" label="节点名称" min-width="220" />
        <el-table-column prop="label" label="节点类型" min-width="140" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button type="danger" text @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="kg-pagination">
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

    <el-dialog v-model="dialogVisible" title="新增图谱节点" width="560px" destroy-on-close>
      <el-form label-position="top">
        <el-form-item label="节点名称">
          <el-input v-model="nodeForm.name" placeholder="请输入节点名称，例如：过热故障" />
        </el-form-item>

        <el-form-item label="节点标签">
          <el-select v-model="nodeForm.label" placeholder="请选择图谱标签" style="width: 100%">
            <el-option
              v-for="item in labelOptions"
              :key="item"
              :label="item"
              :value="item"
            />
          </el-select>
        </el-form-item>

        <el-divider>关联现有知识（可选）</el-divider>

        <el-form-item label="目标节点">
          <el-select
            v-model="nodeForm.targetNodeName"
            filterable
            remote
            reserve-keyword
            clearable
            placeholder="搜索并选择已存在节点"
            :remote-method="queryTargetNodes"
            :loading="remoteSearching"
            style="width: 100%"
          >
            <el-option
              v-for="item in targetNodeOptions"
              :key="item.name"
              :label="`${item.name} (${item.label})`"
              :value="item.name"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="关系类型">
          <el-select v-model="nodeForm.relationType" clearable placeholder="请选择关系类型" style="width: 100%">
            <el-option
              v-for="item in relationTypeOptions"
              :key="item"
              :label="item"
              :value="item"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="关系方向">
          <el-radio-group v-model="nodeForm.direction">
            <el-radio label="OUT" value="OUT">OUT（当前节点指向目标节点）</el-radio>
            <el-radio label="IN" value="IN">IN（目标节点指向当前节点）</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="handleCloseDialog">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleCreateNode">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { request, requestJson } from '../../utils/request'

const loading = ref(false)
const submitting = ref(false)
const dialogVisible = ref(false)
const remoteSearching = ref(false)
const nodes = ref([])
const page = ref(1)
const size = ref(10)
const total = ref(0)
const keyword = ref('')
const selectedLabel = ref('')
const targetNodeOptions = ref([])

const nodeForm = reactive({
  name: '',
  label: '',
  targetNodeName: '',
  relationType: '',
  direction: 'OUT',
})

const labelOptions = ['Transformer', 'Component', 'Fault', 'Phenomenon', 'Monitor', 'TestMethod', 'Maintenance']
const relationTypeOptions = ['INDICATES', 'CONTAINS', 'MANIFESTS_AS', 'RECOMMENDS', 'POSSIBLE_FAULT']

const filteredNodes = computed(() =>
  nodes.value.filter((item) => {
    const matchesKeyword = !keyword.value || item.name.includes(keyword.value.trim())
    const matchesLabel = !selectedLabel.value || item.label === selectedLabel.value
    return matchesKeyword && matchesLabel
  }),
)

async function fetchNodes() {
  loading.value = true
  try {
    const payload = await requestJson(`/api/admin/kg/nodes?page=${page.value}&size=${size.value}`, {
      method: 'GET',
    })
    nodes.value = payload.data.records || []
    total.value = payload.data.total || 0
  } catch (error) {
    ElMessage.error(error.message || '图谱节点加载失败')
  } finally {
    loading.value = false
  }
}

function resetNodeForm() {
  nodeForm.name = ''
  nodeForm.label = ''
  nodeForm.targetNodeName = ''
  nodeForm.relationType = ''
  nodeForm.direction = 'OUT'
  targetNodeOptions.value = []
}

function handleCloseDialog() {
  dialogVisible.value = false
  resetNodeForm()
}

let latestQueryToken = 0

async function queryTargetNodes(query) {
  const text = query.trim()
  if (!text) {
    targetNodeOptions.value = []
    remoteSearching.value = false
    return
  }

  const token = ++latestQueryToken
  remoteSearching.value = true

  try {
    const payload = await requestJson(`/api/admin/nodes/search?keyword=${encodeURIComponent(text)}`, {
      method: 'GET',
    })

    if (token !== latestQueryToken) {
      return
    }

    targetNodeOptions.value = payload.data || []
  } catch (error) {
    if (token === latestQueryToken) {
      targetNodeOptions.value = []
    }
    ElMessage.error(error.message || '目标节点搜索失败')
  } finally {
    if (token === latestQueryToken) {
      remoteSearching.value = false
    }
  }
}

async function handleCreateNode() {
  if (!nodeForm.name.trim() || !nodeForm.label) {
    ElMessage.warning('请完整填写节点名称与标签')
    return
  }

  const hasRelationInput = Boolean(
    nodeForm.targetNodeName.trim() || nodeForm.relationType || nodeForm.direction,
  )
  const isRelationComplete = Boolean(
    nodeForm.targetNodeName.trim() && nodeForm.relationType && nodeForm.direction,
  )

  if (hasRelationInput && !isRelationComplete) {
    ElMessage.warning('如果要建立关系，请同时填写目标节点、关系类型和方向')
    return
  }

  submitting.value = true
  try {
    await requestJson('/api/admin/kg/nodes', {
      method: 'POST',
      body: JSON.stringify({
        name: nodeForm.name.trim(),
        label: nodeForm.label,
        targetNodeName: nodeForm.targetNodeName.trim() || null,
        relationType: nodeForm.relationType || null,
        direction: nodeForm.targetNodeName.trim() ? nodeForm.direction : null,
      }),
    })

    ElMessage.success('节点创建成功')
    resetNodeForm()
    dialogVisible.value = false
    await fetchNodes()
  } catch (error) {
    ElMessage.error(error.message || '节点创建失败')
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确认删除节点“${row.name}”吗？该操作会同时删除其关联关系。`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }

  try {
    await request(`/api/admin/kg/nodes/${encodeURIComponent(row.name)}`, {
      method: 'DELETE',
    })
    ElMessage.success('节点已删除')
    await fetchNodes()
  } catch (error) {
    ElMessage.error(error.message || '节点删除失败')
  }
}

async function handlePageChange(nextPage) {
  page.value = nextPage
  await fetchNodes()
}

onMounted(async () => {
  await fetchNodes()
})
</script>

<style scoped>
.kg-page {
  display: grid;
}

.kg-card {
  border: 1px solid #e7edf6;
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.96);
  box-shadow: 0 18px 40px rgba(27, 40, 60, 0.05);
}

.kg-card :deep(.el-card__header) {
  border-bottom: 1px solid #edf2f7;
  padding: 18px 22px;
}

.kg-card__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
}

.kg-card__title {
  color: #22324a;
  font-size: 18px;
  font-weight: 800;
}

.kg-card__subtitle {
  margin-top: 8px;
  color: #7d8ba0;
  font-size: 13px;
}

.kg-toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 18px;
}

.kg-toolbar__input {
  width: 320px;
}

.kg-toolbar__select {
  width: 220px;
}

.kg-pagination {
  display: flex;
  justify-content: flex-end;
  padding-top: 18px;
}

@media (max-width: 900px) {
  .kg-toolbar {
    flex-direction: column;
  }

  .kg-toolbar__input,
  .kg-toolbar__select {
    width: 100%;
  }
}
</style>
