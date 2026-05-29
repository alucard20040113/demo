import test from 'node:test'
import assert from 'node:assert/strict'

import { normalizeClientError, sanitizeErrorMessage } from './request.js'

test('sanitizeErrorMessage returns generic fallback for html payload', () => {
  const html = '<html><body><h1>Whitelabel Error Page</h1></body></html>'

  assert.equal(
    sanitizeErrorMessage(html, '服务暂时不可用，请稍后重试'),
    '服务暂时不可用，请稍后重试',
  )
})

test('sanitizeErrorMessage preserves readable plain text message', () => {
  assert.equal(
    sanitizeErrorMessage('系统内部错误: 图数据库连接失败', '服务暂时不可用，请稍后重试'),
    '系统内部错误: 图数据库连接失败',
  )
})

test('normalizeClientError falls back when error is empty', () => {
  assert.equal(
    normalizeClientError(new Error(''), '知识图谱服务暂时不可用，请稍后重试'),
    '知识图谱服务暂时不可用，请稍后重试',
  )
})
