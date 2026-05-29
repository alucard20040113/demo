import test from 'node:test'
import assert from 'node:assert/strict'

import { canEnterAdmin, normalizeRole, resolveEntryRoute, resolveHomeRoute } from './auth.js'

test('resolveHomeRoute sends admin to admin dashboard', () => {
  assert.equal(resolveHomeRoute('ADMIN'), '/admin/dashboard')
})

test('resolveHomeRoute sends non-admin to graphrag page', () => {
  assert.equal(resolveHomeRoute('USER'), '/graphrag')
  assert.equal(resolveHomeRoute(''), '/graphrag')
  assert.equal(resolveHomeRoute(undefined), '/graphrag')
})

test('normalizeRole coerces unknown role to USER', () => {
  assert.equal(normalizeRole('ADMIN'), 'ADMIN')
  assert.equal(normalizeRole('USER'), 'USER')
  assert.equal(normalizeRole('guest'), 'USER')
  assert.equal(normalizeRole(undefined), 'USER')
})

test('canEnterAdmin enforces admin entry permission', () => {
  assert.equal(canEnterAdmin('ADMIN', 'admin'), true)
  assert.equal(canEnterAdmin('USER', 'admin'), false)
  assert.equal(canEnterAdmin('USER', 'user'), true)
  assert.equal(canEnterAdmin('ADMIN', 'user'), true)
})

test('resolveEntryRoute honors the selected entry type', () => {
  assert.equal(resolveEntryRoute('ADMIN', 'admin'), '/admin/dashboard')
  assert.equal(resolveEntryRoute('ADMIN', 'user'), '/graphrag')
  assert.equal(resolveEntryRoute('USER', 'user'), '/graphrag')
  assert.equal(resolveEntryRoute('USER', 'admin'), '/graphrag')
})
