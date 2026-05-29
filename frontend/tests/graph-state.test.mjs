import test from 'node:test'
import assert from 'node:assert/strict'

import {
  hasRenderableGraphData,
  resolveActiveGraphData,
  shouldRenderGraph,
} from '../src/utils/graphState.js'

test('qa mode uses qa graph instead of global graph', () => {
  const qaGraphData = {
    nodes: [{ name: '油温升高' }],
    links: [{ source: '油温升高', target: '过热故障' }],
  }
  const globalGraphData = {
    nodes: [{ name: '全局节点A' }, { name: '全局节点B' }],
    links: [{ source: '全局节点A', target: '全局节点B' }],
  }

  const active = resolveActiveGraphData({
    currentMode: 'qa',
    qaGraphData,
    globalGraphData,
  })

  assert.deepEqual(active, qaGraphData)
})

test('switching back to qa hides graph when qa graph is not ready', () => {
  const active = resolveActiveGraphData({
    currentMode: 'qa',
    qaGraphData: { nodes: [], links: [] },
    globalGraphData: {
      nodes: [{ name: '全局节点A' }],
      links: [{ source: '全局节点A', target: '全局节点B' }],
    },
  })

  assert.equal(
    shouldRenderGraph({
      currentMode: 'qa',
      qaGraphReady: false,
      activeGraphData: active,
    }),
    false,
  )
})

test('global mode can still render global graph', () => {
  const active = resolveActiveGraphData({
    currentMode: 'global',
    qaGraphData: { nodes: [], links: [] },
    globalGraphData: {
      nodes: [{ name: '全局节点A' }],
      links: [{ source: '全局节点A', target: '全局节点B' }],
    },
  })

  assert.equal(hasRenderableGraphData(active), true)
  assert.equal(
    shouldRenderGraph({
      currentMode: 'global',
      qaGraphReady: false,
      activeGraphData: active,
    }),
    true,
  )
})
