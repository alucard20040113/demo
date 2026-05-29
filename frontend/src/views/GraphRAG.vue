<template>
  <div class="app-shell">
    <header class="topbar">
      <div class="topbar__title">基于知识图谱的变压器状态诊断系统</div>
      <nav class="topbar__nav" aria-label="页面模式">
        <button
          v-for="item in navItems"
          :key="item.key"
          type="button"
          class="topbar__nav-button"
          :class="{ 'topbar__nav-button--active': item.kind === 'mode' && currentMode === item.key }"
          @click="handleNavClick(item)"
        >
          {{ item.label }}
        </button>
      </nav>
    </header>

    <main class="workspace" :class="{ 'workspace--global': currentMode === 'global' }">
      <aside
        v-if="currentMode !== 'global'"
        class="session-sidebar"
        :class="{ 'session-sidebar--collapsed': sessionSidebarCollapsed }"
      >
        <div class="session-sidebar__header">
          <button type="button" class="session-sidebar__new" @click="startNewSession">
            <el-icon><Plus /></el-icon>
            <span v-if="!sessionSidebarCollapsed">开启新对话</span>
          </button>
          <button
            type="button"
            class="session-sidebar__toggle"
            :title="sessionSidebarCollapsed ? '展开历史会话' : '收起历史会话'"
            @click="sessionSidebarCollapsed = !sessionSidebarCollapsed"
          >
            {{ sessionSidebarCollapsed ? '›' : '‹' }}
          </button>
        </div>

        <div v-if="!sessionSidebarCollapsed" class="session-sidebar__body">
          <div v-if="sessionLoading && !sessionList.length" class="session-sidebar__placeholder">
            正在加载历史会话...
          </div>

          <template v-else-if="sessionGroups.length">
            <section
              v-for="group in sessionGroups"
              :key="group.tag"
              class="session-group"
            >
              <div class="session-group__title">{{ group.tag }}</div>

              <button
                v-for="session in group.items"
                :key="session.id"
                type="button"
                class="session-item"
                :class="{ 'session-item--active': currentSessionId === session.id }"
                @click="loadSessionDetail(session.id)"
              >
                <div class="session-item__title">{{ session.title }}</div>
                <div class="session-item__meta">{{ formatSessionMeta(session.updateTime) }}</div>
              </button>
            </section>
          </template>

          <div v-else class="session-sidebar__placeholder">
            暂无历史会话，开始一次新的诊断对话吧。
          </div>
        </div>
      </aside>

      <section v-if="currentMode !== 'global'" class="content-shell">
        <section class="chat-panel">
          <div class="chat-panel__header">
            <div>
              <div class="chat-panel__title">{{ currentSessionTitle }}</div>
              <div class="chat-panel__subtitle">
                描述异常现象后，系统将结合图谱检索与大模型生成诊断回答。
              </div>
            </div>
          </div>

          <div ref="chatScrollRef" class="chat-panel__scroll">
            <div class="message-list">
              <div
                v-for="(msg, index) in activeMessages"
                :key="msg.id ?? index"
                class="message-row"
                :class="`message-row--${msg.role}`"
              >
                <div v-if="msg.kind === 'loading'" class="message-bubble message-bubble--loading">
                  <el-icon class="is-loading"><Loading /></el-icon>
                  <span>{{ msg.content }}</span>
                </div>

                <div v-else-if="msg.kind === 'error'" class="message-bubble message-bubble--error">
                  {{ msg.content }}
                </div>

                <div
                  v-else-if="msg.role === 'assistant'"
                  class="message-bubble message-bubble--assistant markdown-body"
                  v-html="renderMarkdown(msg.content)"
                ></div>

                <div v-else class="message-bubble message-bubble--user">
                  {{ msg.content }}
                </div>
              </div>
            </div>
          </div>

          <footer class="composer">
            <div class="composer__row">
              <el-input
                v-model="prompt"
                :disabled="isLoading"
                size="large"
                clearable
                placeholder="请输入您的变压器诊断问题，例如：主变压器出现油温升高时应关注哪些问题"
                @keyup.enter="sendMessage"
              />
              <el-button type="primary" size="large" :loading="isLoading" @click="sendMessage">
                发送
              </el-button>
            </div>
          </footer>
        </section>

        <section class="graph-panel graph-panel--qa">
          <div class="graph-panel__surface">
            <div class="graph-panel__header">
              <div>
                <div class="graph-panel__title">关联图谱证据</div>
                <div class="graph-panel__subtitle">仅展示当前实时问答命中的局部知识图谱。</div>
              </div>
            </div>

            <div class="graph-panel__legend">
              <span v-for="legend in legendItems" :key="legend.label" class="graph-panel__legend-item">
                <i class="graph-panel__legend-dot" :style="{ background: legend.color }"></i>
                {{ legend.label }}
              </span>
            </div>

            <div
              v-loading="graphLoading"
              element-loading-text="正在连接知识图谱数据库..."
              class="graph-stage"
            >
              <div v-if="showQaPlaceholder" class="graph-empty-state">
                <div class="graph-empty-state__title">{{ graphPlaceholderText }}</div>
              </div>

              <div v-else-if="graphErrorMessage" class="graph-error-state">
                <div class="graph-error-card">
                  <div class="graph-error-card__badge">图谱服务异常</div>
                  <div class="graph-error-card__title">当前未能展示关联图谱</div>
                  <div class="graph-error-card__message">{{ graphErrorMessage }}</div>
                </div>
              </div>

              <div ref="graphRef" class="graph-canvas"></div>

              <div class="graph-toolbar">
                <button type="button" class="graph-toolbar__button" @click="zoomChart(1.15)">+</button>
                <button type="button" class="graph-toolbar__button" @click="zoomChart(0.87)">-</button>
                <button type="button" class="graph-toolbar__button" @click="resetChart">○</button>
              </div>
            </div>
          </div>
        </section>
      </section>

      <section v-else class="graph-panel graph-panel--full">
        <div class="graph-panel__surface graph-panel__surface--full">
          <div class="graph-panel__header graph-panel__header--floating">
            <div>
              <div class="graph-panel__title">全局知识图谱</div>
              <div class="graph-panel__subtitle">展示知识库中的整体领域本体与故障关联网络。</div>
            </div>
          </div>

          <div class="graph-panel__legend graph-panel__legend--floating">
            <span v-for="legend in legendItems" :key="legend.label" class="graph-panel__legend-item">
              <i class="graph-panel__legend-dot" :style="{ background: legend.color }"></i>
              {{ legend.label }}
            </span>
          </div>

          <div
            v-loading="graphLoading"
            element-loading-text="正在连接知识图谱数据库..."
            class="graph-stage"
          >
            <div v-if="graphErrorMessage" class="graph-error-state">
              <div class="graph-error-card">
                <div class="graph-error-card__badge">图谱服务异常</div>
                <div class="graph-error-card__title">当前未能展示全局图谱</div>
                <div class="graph-error-card__message">{{ graphErrorMessage }}</div>
              </div>
            </div>

            <div ref="graphRef" class="graph-canvas"></div>

            <div class="graph-toolbar">
              <button type="button" class="graph-toolbar__button" @click="zoomChart(1.15)">+</button>
              <button type="button" class="graph-toolbar__button" @click="zoomChart(0.87)">-</button>
              <button type="button" class="graph-toolbar__button" @click="resetChart">○</button>
            </div>
          </div>
        </div>
      </section>
    </main>

    <FeedbackDialog
      v-model="feedbackVisible"
      @submitted="handleFeedbackSubmitted"
    />

    <SettingsModal
      v-model="settingsVisible"
      @clear-chat-stream="handleClearChatStream"
      @delete-account="handleDeleteAccount"
    />
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import DOMPurify from 'dompurify'
import { marked } from 'marked'
import { ElMessage } from 'element-plus'
import { Loading, Plus } from '@element-plus/icons-vue'
import SettingsModal from '../components/SettingsModal.vue'
import FeedbackDialog from '../components/FeedbackDialog.vue'
import { createSseRequest, normalizeClientError, request, requestJson } from '../utils/request'
import { hasRenderableGraphData, resolveActiveGraphData, shouldRenderGraph } from '../utils/graphState'

marked.setOptions({
  breaks: true,
  gfm: true,
})

const currentMode = ref('qa')
const prompt = ref('')
const isLoading = ref(false)
const sessionLoading = ref(false)
const diagnosisGraphReady = ref(false)
const graphRef = ref(null)
const chatScrollRef = ref(null)
const qaGraphData = ref({ nodes: [], links: [] })
const globalGraphData = ref({ nodes: [], links: [] })
const globalGraphLoaded = ref(false)
const settingsVisible = ref(false)
const feedbackVisible = ref(false)
const graphLoading = ref(false)
const currentAssistantMessageId = ref(null)
const graphErrorMessage = ref('')
const graphPlaceholderText = ref('请在对话区输入异常现象，系统将为您生成推理关联图谱...')
const currentSessionId = ref('')
const sessionList = ref([])
const sessionSidebarCollapsed = ref(false)

let chartInstance = null
let chartHost = null
let resizeObserver = null
let messageSeed = 0
let currentAbortController = null
let emptyGraphWarningShown = false
let streamRequestId = 0
const activeMessages = ref(createWelcomeMessages())

const palette = {
  equipment: '#4e7cf0',
  component: '#47bf62',
  fault: '#ff744d',
  phenomenon: '#856cff',
  monitor: '#2eb8cc',
  action: '#8f98a7',
}

const categoryNameToIndex = {
  Transformer: 0,
  Equipment: 0,
  Component: 1,
  Fault: 2,
  Phenomenon: 3,
  Symptom: 3,
  Monitor: 4,
  Indicator: 4,
  Action: 5,
  Maintenance: 5,
  TestMethod: 5,
}

const legendItems = [
  { label: '设备', color: palette.equipment },
  { label: '部件', color: palette.component },
  { label: '故障', color: palette.fault },
  { label: '现象', color: palette.phenomenon },
  { label: '监测量', color: palette.monitor },
  { label: '措施', color: palette.action },
]

const navItems = [
  { key: 'qa', label: '问答', kind: 'mode' },
  { key: 'global', label: '图谱', kind: 'mode' },
  { key: 'feedback', label: '反馈', kind: 'ghost' },
  { key: 'settings', label: '设置', kind: 'ghost' },
]

const welcomeMessage =
  '系统已就绪。我是基于知识图谱的变压器状态诊断助手。请在下方输入框描述变压器的异常现象（如：油温升高、介损异常等），我将为您进行图谱关联推理与诊断。'

const currentSessionTitle = computed(() => {
  if (!currentSessionId.value) {
    return '新对话'
  }

  return sessionList.value.find((item) => item.id === currentSessionId.value)?.title || '历史会话'
})

const sessionGroups = computed(() => {
  const grouped = new Map()
  for (const session of sessionList.value) {
    const tag = session.dateTag || '更早'
    if (!grouped.has(tag)) {
      grouped.set(tag, [])
    }
    grouped.get(tag).push(session)
  }

  return Array.from(grouped.entries()).map(([tag, items]) => ({ tag, items }))
})

const showQaPlaceholder = computed(
  () => currentMode.value === 'qa' && !diagnosisGraphReady.value && !graphErrorMessage.value,
)

const activeGraphData = computed(() =>
  resolveActiveGraphData({
    currentMode: currentMode.value,
    qaGraphData: qaGraphData.value,
    globalGraphData: globalGraphData.value,
  }),
)

const graphShouldRender = computed(() =>
  shouldRenderGraph({
    currentMode: currentMode.value,
    qaGraphReady: diagnosisGraphReady.value,
    activeGraphData: activeGraphData.value,
  }),
)

function createWelcomeMessages() {
  return [
    {
      id: nextMessageId(),
      role: 'assistant',
      kind: 'text',
      content: welcomeMessage,
    },
  ]
}

function nextMessageId() {
  messageSeed += 1
  return `msg-${messageSeed}`
}

function renderMarkdown(content = '') {
  const safeText = (content || '')
    .replace(/(?<!\n)### /g, '\n\n### ')
    .replace(/([^\n])### /g, '$1\n\n### ')
    .replace(/([。\u3002；;：:\)])\s*-\s*(?=[\u4e00-\u9fa5])/g, '$1\n- ')
    .replace(/(?<!\n)(-\s*[^\n-]{2,24})(?=-\s*[\u4e00-\u9fa5])/g, '$1\n')
    .replace(/([。\u3002；;：:\)])\s*(\d+\.\s)/g, '$1\n$2')
    .replace(/\n{3,}/g, '\n\n')

  return DOMPurify.sanitize(marked.parse(safeText))
}

function formatSessionMeta(value) {
  if (!value) {
    return ''
  }

  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return ''
  }

  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  return `${date.getMonth() + 1}/${date.getDate()} ${hours}:${minutes}`
}

function scrollToBottom() {
  nextTick(() => {
    if (!chatScrollRef.value) {
      return
    }
    chatScrollRef.value.scrollTop = chatScrollRef.value.scrollHeight
  })
}

function resetEmptyGraphWarning() {
  emptyGraphWarningShown = false
}

function clearGraphError() {
  graphErrorMessage.value = ''
}

function setGraphError(message, { toast = false } = {}) {
  const normalized = normalizeClientError(
    { message },
    '知识图谱服务暂时不可用，请稍后重试',
  )
  graphErrorMessage.value = normalized
  if (toast) {
    ElMessage.error(normalized)
  }
}

function warnEmptyGraph() {
  if (!emptyGraphWarningShown) {
    ElMessage.warning('当前图谱库为空')
    emptyGraphWarningShown = true
  }
}

function resetQaGraph(reason = 'default') {
  diagnosisGraphReady.value = false
  qaGraphData.value = { nodes: [], links: [] }

  if (reason === 'graph_miss') {
    graphPlaceholderText.value = '当前问题未命中知识图谱链路，本次回答不会展示关联图谱。'
  } else if (reason === 'general_chat') {
    graphPlaceholderText.value = '当前为普通对话场景，本次回答未调用知识图谱。'
  } else if (reason === 'small_talk') {
    graphPlaceholderText.value = '当前为闲聊或系统说明场景，本次回答未调用知识图谱。'
  } else if (reason === 'history') {
    graphPlaceholderText.value = '当前展示的是历史会话内容。继续追问后，系统将重新生成对应的图谱证据。'
  } else {
    graphPlaceholderText.value = '请在对话区输入异常现象，系统将为您生成推理关联图谱...'
  }
}

function cancelStreaming() {
  streamRequestId += 1
  if (currentAbortController) {
    currentAbortController.abort()
    currentAbortController = null
  }
  isLoading.value = false
  currentAssistantMessageId.value = null
}

function resetConversationView() {
  activeMessages.value = createWelcomeMessages()
  currentAssistantMessageId.value = null
  scrollToBottom()
}

function startNewSession() {
  cancelStreaming()
  currentMode.value = 'qa'
  currentSessionId.value = ''
  prompt.value = ''
  clearGraphError()
  resetQaGraph('default')
  resetConversationView()
}

async function loadSessionList({ silent = false } = {}) {
  if (sessionLoading.value) {
    return
  }

  sessionLoading.value = true
  try {
    const payload = await requestJson('/api/user/sessions', {
      method: 'GET',
    })
    sessionList.value = payload?.data?.sessions || []

    if (currentSessionId.value && !sessionList.value.some((item) => item.id === currentSessionId.value)) {
      currentSessionId.value = ''
    }
  } catch (error) {
    if (!silent) {
      ElMessage.error(normalizeClientError(error, '历史会话加载失败'))
    }
    sessionList.value = []
  } finally {
    sessionLoading.value = false
  }
}

async function loadSessionDetail(sessionId) {
  if (!sessionId) {
    return
  }

  cancelStreaming()
  currentMode.value = 'qa'
  currentSessionId.value = sessionId
  clearGraphError()
  resetQaGraph('history')
  activeMessages.value = [
    {
      id: nextMessageId(),
      role: 'assistant',
      kind: 'loading',
      content: '正在加载历史会话...',
    },
  ]
  scrollToBottom()

  try {
    const payload = await requestJson(`/api/user/sessions/${sessionId}`, {
      method: 'GET',
    })
    const messages = payload?.data?.messages || []
    activeMessages.value = messages.length
      ? messages.map((item) => ({
        id: item.id || nextMessageId(),
        role: item.role,
        kind: 'text',
        content: item.content || '',
      }))
      : createWelcomeMessages()
  } catch (error) {
    activeMessages.value = [
      {
        id: nextMessageId(),
        role: 'assistant',
        kind: 'error',
        content: normalizeClientError(error, '历史会话加载失败，请稍后重试'),
      },
    ]
  } finally {
    scrollToBottom()
    await nextTick()
    renderGraph()
  }
}

function handleNavClick(item) {
  if (item.key === 'settings') {
    settingsVisible.value = true
    return
  }

  if (item.key === 'feedback') {
    feedbackVisible.value = true
    return
  }

  if (item.kind !== 'mode') {
    return
  }

  currentMode.value = item.key
}

function createNode(name, category, size = 42) {
  return {
    name,
    category,
    symbolSize: size,
  }
}

function createLink(source, target, relation, curveness = 0) {
  return {
    source,
    target,
    relation,
    lineStyle: {
      width: 1.4,
      curveness,
      opacity: 0.68,
      color: '#b8c1d2',
    },
  }
}

function getCategories() {
  return [
    { name: '设备', itemStyle: { color: palette.equipment } },
    { name: '部件', itemStyle: { color: palette.component } },
    { name: '故障类型', itemStyle: { color: palette.fault } },
    { name: '现象', itemStyle: { color: palette.phenomenon } },
    { name: '监测量', itemStyle: { color: palette.monitor } },
    { name: '措施', itemStyle: { color: palette.action } },
  ]
}

function getTooltipSource(categoryName) {
  if (categoryName === '监测量' || categoryName === '现象') {
    return 'IEEE Std C57.104-2019 / 国家电网设备状态评价导则'
  }

  if (categoryName === '措施' || categoryName === '检测方法') {
    return 'XX变电站历史检修规程与专家经验库'
  }

  if (categoryName === '部件' || categoryName === '故障类型' || categoryName === '设备') {
    return '变压器出厂技术手册与故障机理模型'
  }

  return '变压器状态诊断领域知识库'
}

function normalizeCategory(type) {
  return categoryNameToIndex[type] ?? 1
}

function buildGraphDataFromBackend(graph) {
  const nodes = (graph?.nodes || []).map((node, index) => {
    const size = index === 0 ? 38 : 28
    return createNode(node.name, normalizeCategory(node.category), size)
  })

  const links = (graph?.links || []).map((edge, index) =>
    createLink(edge.source, edge.target, edge.relation, index % 2 === 0 ? 0.06 : -0.06),
  )

  return { nodes, links }
}

function getGraphData() {
  return activeGraphData.value
}

function getGraphOption(currentGraphData) {
  const isGlobal = currentMode.value === 'global'

  return {
    animationDuration: 900,
    animationEasingUpdate: 'cubicOut',
    backgroundColor: 'transparent',
    tooltip: {
      trigger: 'item',
      backgroundColor: 'rgba(255, 255, 255, 0.98)',
      borderColor: '#dfe6ef',
      borderWidth: 1,
      extraCssText: 'box-shadow: 0 14px 30px rgba(25, 42, 70, 0.12); border-radius: 12px;',
      textStyle: {
        color: '#324054',
      },
      formatter(params) {
        if (params.dataType === 'node') {
          const categoryName = getCategories()[params.data.category]?.name || '节点'
          const source = getTooltipSource(categoryName)
          return `
            <div style="min-width: 260px; padding: 2px 2px 1px;">
              <div style="font-size: 14px; font-weight: 700; color: #23344d; margin-bottom: 8px;">
                ${params.data.name}
              </div>
              <div style="font-size: 12px; color: #5f6f84; margin-bottom: 6px;">
                <span style="display:inline-block; min-width: 64px; color:#8c98aa;">节点名称</span>
                <span>${params.data.name}</span>
              </div>
              <div style="font-size: 12px; color: #5f6f84; margin-bottom: 6px;">
                <span style="display:inline-block; min-width: 64px; color:#8c98aa;">实体类别</span>
                <span>${categoryName}</span>
              </div>
              <div style="font-size: 12px; color: #5f6f84; line-height: 1.7;">
                <span style="display:inline-block; min-width: 64px; color:#8c98aa; vertical-align: top;">数据来源</span>
                <span style="display:inline-block; max-width: 170px;">${source}</span>
              </div>
            </div>
          `
        }

        return `
          <div style="min-width: 180px; padding: 2px 2px 1px;">
            <div style="font-size: 13px; font-weight: 700; color: #23344d; margin-bottom: 8px;">关系说明</div>
            <div style="font-size: 12px; color: #5f6f84; margin-bottom: 6px;">
              <span style="display:inline-block; min-width: 48px; color:#8c98aa;">关系</span>
              <span>${params.data.relation || '关联'}</span>
            </div>
            <div style="font-size: 12px; color: #5f6f84; line-height: 1.7;">
              <span style="display:inline-block; min-width: 48px; color:#8c98aa;">来源</span>
              <span>变压器出厂技术手册与故障机理模型</span>
            </div>
          </div>
        `
      },
    },
    series: [
      {
        type: 'graph',
        layout: 'force',
        roam: true,
        draggable: true,
        focusNodeAdjacency: true,
        force: {
          repulsion: isGlobal ? 420 : 320,
          edgeLength: isGlobal ? 160 : 130,
          gravity: 0.06,
          friction: 0.12,
        },
        edgeSymbol: ['none', 'arrow'],
        edgeSymbolSize: [4, 8],
        categories: getCategories(),
        data: currentGraphData.nodes.map((node) => ({
          ...node,
          itemStyle: {
            color: getCategories()[node.category].itemStyle.color,
            borderColor: '#ffffff',
            borderWidth: 2,
            shadowBlur: 16,
            shadowColor: 'rgba(47, 63, 91, 0.12)',
          },
          label: {
            show: true,
            position: 'bottom',
            distance: 8,
            color: '#38485f',
            fontSize: isGlobal ? 11 : 12,
            fontWeight: 600,
          },
        })),
        links: currentGraphData.links,
        lineStyle: {
          color: '#c4ccd9',
          width: 1.3,
          opacity: 0.7,
          curveness: 0,
        },
        edgeLabel: {
          show: true,
          color: '#9aa4b5',
          fontSize: isGlobal ? 10 : 11,
          formatter(params) {
            return params.data.relation || ''
          },
        },
        emphasis: {
          focus: 'adjacency',
          scale: true,
          lineStyle: {
            width: 2,
            opacity: 1,
          },
        },
      },
    ],
  }
}

function ensureChart() {
  if (!graphRef.value) {
    return
  }

  if (chartInstance && chartHost !== graphRef.value) {
    chartInstance.dispose()
    chartInstance = null
    chartHost = null
  }

  if (!chartInstance) {
    chartInstance = echarts.init(graphRef.value)
    chartHost = graphRef.value
  }
}

function renderGraph() {
  if (!graphShouldRender.value) {
    if (chartInstance) {
      chartInstance.clear()
      chartInstance.resize()
    }
    return
  }

  ensureChart()
  if (!chartInstance) {
    return
  }

  const currentGraphData = getGraphData()
  if (!hasRenderableGraphData(currentGraphData)) {
    chartInstance.clear()
    chartInstance.resize()
    if (!graphLoading.value) {
      warnEmptyGraph()
    }
    return
  }

  resetEmptyGraphWarning()
  clearGraphError()
  chartInstance.setOption(getGraphOption(currentGraphData), true)
  chartInstance.resize()
}

function handleResize() {
  if (chartInstance) {
    chartInstance.resize()
  }
}

function zoomChart(factor) {
  if (!chartInstance) {
    return
  }

  const option = chartInstance.getOption()
  const series = option.series?.[0]
  const currentZoom = series?.zoom ?? 1
  chartInstance.setOption({
    series: [{ zoom: currentZoom * factor }],
  })
}

function resetChart() {
  renderGraph()
}

function updateAssistantMessage(content) {
  const message = activeMessages.value.find((item) => item.id === currentAssistantMessageId.value)
  if (message) {
    message.content = content
  }
  scrollToBottom()
}

async function sendMessage() {
  const question = prompt.value.trim()
  if (!question || isLoading.value) {
    return
  }

  cancelStreaming()
  currentMode.value = 'qa'
  clearGraphError()
  resetQaGraph('default')
  graphLoading.value = true
  resetEmptyGraphWarning()

  activeMessages.value.push({
    id: nextMessageId(),
    role: 'user',
    kind: 'text',
    content: question,
  })

  prompt.value = ''
  isLoading.value = true

  const loadingMessageId = nextMessageId()
  activeMessages.value.push({
    id: loadingMessageId,
    role: 'assistant',
    kind: 'loading',
    content: '正在分析问题并生成回答...',
  })
  scrollToBottom()

  const requestId = ++streamRequestId
  currentAbortController = new AbortController()

  try {
    const response = await createSseRequest(
      '/api/chat',
      {
        message: question,
        sessionId: currentSessionId.value,
      },
      { signal: currentAbortController.signal },
    )

    if (requestId !== streamRequestId) {
      return
    }

    if (!response.body) {
      throw new Error('未收到流式响应体')
    }

    activeMessages.value = activeMessages.value.filter((item) => item.id !== loadingMessageId)

    const assistantMessageId = nextMessageId()
    currentAssistantMessageId.value = assistantMessageId
    activeMessages.value.push({
      id: assistantMessageId,
      role: 'assistant',
      kind: 'text',
      content: '',
    })
    scrollToBottom()

    const reader = response.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''
    let eventName = ''
    let accumulatedAnswer = ''

    while (true) {
      const { value, done } = await reader.read()
      if (done || requestId !== streamRequestId) {
        break
      }

      buffer += decoder.decode(value, { stream: true })
      const chunks = buffer.split('\n\n')
      buffer = chunks.pop() || ''

      for (const chunk of chunks) {
        const lines = chunk.split('\n')
        let dataLine = ''

        for (const line of lines) {
          if (line.startsWith('event:')) {
            eventName = line.slice(6).trim()
          }
          if (line.startsWith('data:')) {
            dataLine += line.slice(5).trim()
          }
        }

        if (!dataLine || requestId !== streamRequestId) {
          continue
        }

        const payload = JSON.parse(dataLine)

        if (eventName === 'status') {
          const step = payload.data?.step || 'idle'
          if (step === 'graph_miss') {
            resetQaGraph('graph_miss')
            graphLoading.value = false
          } else if (step === 'general_chat') {
            resetQaGraph('general_chat')
            graphLoading.value = false
          } else if (step === 'small_talk') {
            resetQaGraph('small_talk')
            graphLoading.value = false
          }
        }

        if (eventName === 'session') {
          const nextSessionId = payload.data?.sessionId
          if (nextSessionId) {
            currentSessionId.value = nextSessionId
            await loadSessionList({ silent: true })
          }
        }

        if (eventName === 'graph') {
          const nextGraphData = buildGraphDataFromBackend(payload.data)
          qaGraphData.value = nextGraphData
          graphLoading.value = false

          if (!hasRenderableGraphData(nextGraphData)) {
            diagnosisGraphReady.value = false
            await nextTick()
            renderGraph()
            continue
          }

          diagnosisGraphReady.value = true
          graphPlaceholderText.value = '已命中知识图谱，右侧展示当前问答相关的推理子图。'
          clearGraphError()
          await nextTick()
          renderGraph()
        }

        if (eventName === 'token') {
          graphLoading.value = false
          accumulatedAnswer += payload.data
          updateAssistantMessage(accumulatedAnswer)
        }

        if (eventName === 'error') {
          throw new Error(payload.data?.message || '后端流式返回异常')
        }
      }
    }

    if (requestId === streamRequestId) {
      await loadSessionList({ silent: true })
    }
  } catch (error) {
    if (requestId !== streamRequestId) {
      return
    }

    const message = error?.name === 'AbortError'
      ? ''
      : normalizeClientError(error, '诊断服务暂时不可用，请稍后重试')

    activeMessages.value = activeMessages.value.filter((item) => item.id !== loadingMessageId)

    if (currentAssistantMessageId.value) {
      const currentAssistant = activeMessages.value.find((item) => item.id === currentAssistantMessageId.value)
      if (currentAssistant && !currentAssistant.content) {
        activeMessages.value = activeMessages.value.filter((item) => item.id !== currentAssistantMessageId.value)
      }
    }

    if (message) {
      activeMessages.value.push({
        id: nextMessageId(),
        role: 'assistant',
        kind: 'error',
        content: message,
      })
      setGraphError(message)
      resetQaGraph('default')
      await nextTick()
      renderGraph()
    }
  } finally {
    if (requestId === streamRequestId) {
      isLoading.value = false
      graphLoading.value = false
      currentAbortController = null
      currentAssistantMessageId.value = null
      scrollToBottom()
    }
  }
}

async function loadGlobalGraph() {
  if (globalGraphLoaded.value && hasRenderableGraphData(globalGraphData.value)) {
    clearGraphError()
    await nextTick()
    renderGraph()
    return
  }

  graphLoading.value = true
  resetEmptyGraphWarning()
  clearGraphError()

  try {
    const response = await request('/api/graph/global', {
      method: 'GET',
      headers: {
        Accept: 'application/json',
      },
    })

    const payload = await response.json()
    const nextGraphData = buildGraphDataFromBackend(payload)

    if (!hasRenderableGraphData(nextGraphData)) {
      globalGraphData.value = { nodes: [], links: [] }
      globalGraphLoaded.value = false
      warnEmptyGraph()
      await nextTick()
      renderGraph()
      return
    }

    globalGraphData.value = nextGraphData
    globalGraphLoaded.value = true
    clearGraphError()
    await nextTick()
    renderGraph()
  } catch (error) {
    globalGraphData.value = { nodes: [], links: [] }
    globalGraphLoaded.value = false
    setGraphError(normalizeClientError(error, '图谱数据加载失败，请检查数据库连接'), { toast: true })
    if (chartInstance) {
      chartInstance.clear()
      chartInstance.resize()
    }
  } finally {
    graphLoading.value = false
  }
}

async function handleClearChatStream() {
  settingsVisible.value = false
  startNewSession()
  sessionList.value = []
  await loadSessionList({ silent: true })
}

function handleDeleteAccount() {
  ElMessage.warning('注销账号逻辑待接入后端真实接口。')
}

function handleFeedbackSubmitted() {
  ElMessage.success('管理员后台已可查看你的反馈记录')
}

watch(currentMode, async () => {
  if (currentMode.value === 'global') {
    await loadGlobalGraph()
  } else {
    clearGraphError()
  }
  await nextTick()
  renderGraph()
})

watch(activeMessages, () => {
  scrollToBottom()
}, { deep: true })

onMounted(async () => {
  await loadSessionList({ silent: true })
  await nextTick()
  renderGraph()

  window.addEventListener('resize', handleResize)

  if (graphRef.value && typeof ResizeObserver !== 'undefined') {
    resizeObserver = new ResizeObserver(() => {
      handleResize()
    })
    resizeObserver.observe(graphRef.value)
  }
})

onBeforeUnmount(() => {
  cancelStreaming()

  if (resizeObserver) {
    resizeObserver.disconnect()
  }

  window.removeEventListener('resize', handleResize)

  if (chartInstance) {
    chartInstance.dispose()
    chartInstance = null
    chartHost = null
  }
})
</script>

<style scoped>
:global(body) {
  margin: 0;
  background: #eef2f7;
}

:global(#app) {
  width: 100%;
  min-height: 100vh;
}

.app-shell {
  min-height: 100vh;
  background:
    radial-gradient(circle at top right, rgba(78, 124, 240, 0.07), transparent 22%),
    radial-gradient(circle at left bottom, rgba(71, 191, 98, 0.05), transparent 24%),
    linear-gradient(180deg, #f7f9fc 0%, #eef2f7 100%);
  color: #263547;
  font-family:
    'MiSans',
    'HarmonyOS Sans SC',
    'PingFang SC',
    'Noto Sans SC',
    sans-serif;
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 56px;
  padding: 0 20px 0 18px;
  border-bottom: 1px solid #e7ebf2;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(18px);
}

.topbar__title {
  font-size: 15px;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.topbar__nav {
  display: flex;
  align-items: center;
  gap: 14px;
}

.topbar__nav-button {
  padding: 6px 10px;
  border: none;
  background: transparent;
  color: #647287;
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
  transition: color 0.18s ease;
}

.topbar__nav-button:hover,
.topbar__nav-button--active {
  color: #326ff2;
}

.workspace {
  display: flex;
  gap: 0;
  margin: 14px 12px 12px;
  height: calc(100vh - 82px);
  border: 1px solid #e3e8f0;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.96);
  box-shadow: 0 18px 44px rgba(32, 46, 68, 0.06);
  overflow: hidden;
}

.workspace--global {
  display: block;
}

.session-sidebar {
  display: flex;
  flex-direction: column;
  width: 268px;
  flex-shrink: 0;
  border-right: 1px solid #e7ebf2;
  background: linear-gradient(180deg, #fcfdff 0%, #f7f9fc 100%);
}

.session-sidebar--collapsed {
  width: 82px;
}

.session-sidebar__header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 16px 14px 12px;
  border-bottom: 1px solid #edf1f6;
}

.session-sidebar__new {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  width: 100%;
  height: 42px;
  border: 1px solid #d7e2f0;
  border-radius: 12px;
  background: #ffffff;
  color: #2b3d52;
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
  transition:
    border-color 0.18s ease,
    box-shadow 0.18s ease,
    transform 0.18s ease;
}

.session-sidebar__new:hover {
  transform: translateY(-1px);
  border-color: #bfd1eb;
  box-shadow: 0 12px 22px rgba(42, 59, 87, 0.06);
}

.session-sidebar__toggle {
  width: 34px;
  height: 34px;
  flex-shrink: 0;
  border: 1px solid #d7e2f0;
  border-radius: 10px;
  background: #ffffff;
  color: #627287;
  font-size: 18px;
  line-height: 1;
  cursor: pointer;
  transition:
    border-color 0.18s ease,
    color 0.18s ease,
    box-shadow 0.18s ease;
}

.session-sidebar__toggle:hover {
  border-color: #bfd1eb;
  color: #326ff2;
  box-shadow: 0 10px 18px rgba(42, 59, 87, 0.06);
}

.session-sidebar__body {
  flex: 1;
  overflow-y: auto;
  padding: 14px 12px 18px;
}

.session-sidebar__placeholder {
  padding: 14px 10px;
  color: #95a1b2;
  font-size: 13px;
  line-height: 1.8;
}

.session-group + .session-group {
  margin-top: 18px;
}

.session-group__title {
  margin-bottom: 8px;
  padding: 0 6px;
  color: #8d98a8;
  font-size: 12px;
  font-weight: 700;
}

.session-item {
  width: 100%;
  margin-bottom: 6px;
  padding: 12px 12px 11px 14px;
  border: none;
  border-left: 3px solid transparent;
  border-radius: 12px;
  background: transparent;
  text-align: left;
  cursor: pointer;
  transition:
    background 0.18s ease,
    border-color 0.18s ease;
}

.session-item:hover {
  background: #f3f6fb;
}

.session-item--active {
  border-left-color: #326ff2;
  background: #eef4ff;
}

.session-item__title {
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  color: #324154;
  font-size: 13px;
  font-weight: 700;
  line-height: 1.55;
}

.session-item__meta {
  margin-top: 6px;
  color: #9ba7b7;
  font-size: 12px;
}

.content-shell {
  display: flex;
  flex: 1;
  min-width: 0;
}

.chat-panel {
  display: flex;
  flex: 1;
  min-width: 0;
  flex-direction: column;
  background: #ffffff;
}

.chat-panel__header {
  padding: 18px 22px 14px;
  border-bottom: 1px solid #eef2f6;
}

.chat-panel__title {
  color: #22354a;
  font-size: 18px;
  font-weight: 800;
}

.chat-panel__subtitle {
  margin-top: 6px;
  color: #91a0b2;
  font-size: 12px;
  line-height: 1.7;
}

.chat-panel__scroll {
  flex: 1;
  overflow-y: auto;
  padding: 22px 24px 8px;
  background:
    radial-gradient(circle at top, rgba(248, 250, 253, 0.92), rgba(255, 255, 255, 0.98) 62%);
}

.message-list {
  display: grid;
  gap: 16px;
}

.message-row {
  display: flex;
}

.message-row--assistant {
  justify-content: flex-start;
}

.message-row--user {
  justify-content: flex-end;
}

.message-bubble {
  max-width: min(720px, 86%);
  padding: 14px 16px;
  border-radius: 18px;
  font-size: 14px;
  line-height: 1.82;
  white-space: pre-wrap;
  word-break: break-word;
}

.message-bubble--assistant {
  background: #f5f7fb;
  color: #405166;
  box-shadow: inset 0 0 0 1px #ebeff5;
}

.message-bubble--user {
  background: linear-gradient(135deg, #3f7cff 0%, #5d97ff 100%);
  color: #ffffff;
  box-shadow: 0 14px 28px rgba(63, 124, 255, 0.18);
}

.message-bubble--loading {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  background: #f5f7fb;
  color: #5f6d82;
  box-shadow: inset 0 0 0 1px #ebeff5;
}

.message-bubble--error {
  background: linear-gradient(180deg, #fff6f6, #fffafa);
  border: 1px solid #f1c8c8;
  color: #8a3737;
}

.markdown-body :deep(p) {
  margin: 0 0 10px;
}

.markdown-body :deep(p:last-child) {
  margin-bottom: 0;
}

.markdown-body :deep(h3) {
  margin: 18px 0 10px;
  padding: 6px 12px;
  border-left: 4px solid #409eff;
  border-radius: 4px;
  background: #e8f3ff;
  color: #27496d;
  font-size: 14px;
  font-weight: 800;
  line-height: 1.5;
}

.markdown-body :deep(ul),
.markdown-body :deep(ol) {
  margin: 0 0 10px;
  padding-left: 18px;
}

.markdown-body :deep(li) {
  margin-bottom: 6px;
}

.composer {
  padding: 14px 18px 18px;
  border-top: 1px solid #eef2f6;
  background: rgba(255, 255, 255, 0.98);
}

.composer__row {
  display: flex;
  gap: 10px;
}

.composer__row :deep(.el-input__wrapper) {
  min-height: 46px;
  border-radius: 14px;
  background: #ffffff;
  box-shadow: 0 0 0 1px #dce4ef inset;
}

.composer__row :deep(.el-button) {
  min-height: 46px;
  padding: 0 22px;
  border: none;
  border-radius: 14px;
  background: linear-gradient(135deg, #3a76f6, #5d90ff);
  box-shadow: 0 12px 22px rgba(58, 118, 246, 0.18);
}

.graph-panel {
  min-width: 0;
}

.graph-panel--qa {
  width: 38%;
  min-width: 380px;
  border-left: 1px solid #edf1f6;
  background: #f8f9fb;
}

.graph-panel--full {
  width: 100%;
  height: 100%;
}

.graph-panel__surface {
  position: relative;
  height: 100%;
  background:
    radial-gradient(circle at center, rgba(241, 244, 249, 0.46), transparent 56%),
    linear-gradient(180deg, rgba(255, 255, 255, 0.99), rgba(249, 251, 255, 0.98));
  overflow: hidden;
}

.graph-panel__surface--full {
  background:
    radial-gradient(circle at center, rgba(241, 244, 249, 0.52), transparent 58%),
    linear-gradient(180deg, rgba(255, 255, 255, 1), rgba(249, 251, 255, 0.99));
}

.graph-panel__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 18px 18px 8px;
}

.graph-panel__header--floating {
  position: absolute;
  top: 0;
  left: 0;
  z-index: 4;
}

.graph-panel__title {
  color: #23354a;
  font-size: 16px;
  font-weight: 800;
}

.graph-panel__subtitle {
  margin-top: 6px;
  color: #8b98aa;
  font-size: 12px;
  line-height: 1.7;
}

.graph-panel__legend {
  position: absolute;
  top: 16px;
  right: 16px;
  z-index: 4;
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 11px 12px;
  border: 1px solid #e6ebf2;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.96);
  box-shadow: 0 12px 24px rgba(35, 52, 79, 0.06);
}

.graph-panel__legend--floating {
  top: 16px;
}

.graph-panel__legend-item {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #5d697e;
  font-size: 12px;
  font-weight: 600;
}

.graph-panel__legend-dot {
  width: 10px;
  height: 10px;
  border-radius: 999px;
}

.graph-stage {
  position: relative;
  height: 100%;
}

.graph-canvas {
  height: 100%;
}

.graph-empty-state,
.graph-error-state {
  position: absolute;
  inset: 0;
  z-index: 2;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
}

.graph-empty-state {
  pointer-events: none;
}

.graph-empty-state__title {
  max-width: 420px;
  padding: 0 20px;
  color: #afb9c7;
  font-size: 16px;
  line-height: 1.9;
  text-align: center;
  font-weight: 600;
}

.graph-error-card {
  width: min(480px, calc(100% - 32px));
  padding: 18px 20px;
  border: 1px solid #f0cccc;
  border-radius: 18px;
  background: rgba(255, 248, 248, 0.98);
  box-shadow: 0 18px 34px rgba(180, 74, 74, 0.08);
}

.graph-error-card__badge {
  display: inline-flex;
  margin-bottom: 10px;
  padding: 3px 9px;
  border-radius: 999px;
  background: #fce6e6;
  color: #c14c4c;
  font-size: 11px;
  font-weight: 700;
}

.graph-error-card__title {
  margin-bottom: 8px;
  color: #7f2f2f;
  font-size: 16px;
  font-weight: 800;
}

.graph-error-card__message {
  color: #985050;
  font-size: 13px;
  line-height: 1.8;
}

.graph-toolbar {
  position: absolute;
  right: 18px;
  bottom: 18px;
  z-index: 4;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.graph-toolbar__button {
  width: 32px;
  height: 32px;
  border: 1px solid #e2e8f1;
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.96);
  color: #607084;
  font-size: 15px;
  cursor: pointer;
  box-shadow: 0 10px 20px rgba(35, 52, 79, 0.06);
}

.graph-toolbar__button:hover {
  color: #3976f6;
}

@media (max-width: 1200px) {
  .graph-panel--qa {
    min-width: 320px;
  }
}

@media (max-width: 980px) {
  .workspace {
    display: block;
    height: auto;
  }

  .session-sidebar {
    width: 100%;
    border-right: none;
    border-bottom: 1px solid #e7ebf2;
  }

  .content-shell {
    display: block;
  }

  .graph-panel--qa,
  .graph-panel--full {
    width: 100%;
    min-width: 0;
  }

  .graph-panel--qa {
    border-left: none;
    border-top: 1px solid #edf1f6;
    height: 480px;
  }
}

@media (max-width: 720px) {
  .topbar {
    padding: 0 12px;
  }

  .topbar__nav {
    gap: 8px;
    flex-wrap: wrap;
    justify-content: flex-end;
  }

  .workspace {
    margin: 10px 8px 8px;
  }

  .chat-panel__header,
  .chat-panel__scroll {
    padding-left: 14px;
    padding-right: 14px;
  }

  .composer {
    padding: 12px;
  }

  .composer__row {
    flex-direction: column;
  }

  .message-bubble {
    max-width: 94%;
  }

  .graph-panel__legend {
    top: 12px;
    right: 12px;
    padding: 10px 8px;
  }
}
</style>
