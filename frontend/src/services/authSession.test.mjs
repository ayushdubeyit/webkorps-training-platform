import test from 'node:test'
import assert from 'node:assert/strict'
import { shouldInvalidateSession } from './authSession.mjs'

test('clears the matching session after a genuine non-authentication 401', () => {
  const token = 'opaque-test-token'
  assert.equal(shouldInvalidateSession(401, false, `Bearer ${token}`, token), true)
})

test('does not clear the session for forbidden or validation responses', () => {
  const token = 'opaque-test-token'
  assert.equal(shouldInvalidateSession(403, false, `Bearer ${token}`, token), false)
  assert.equal(shouldInvalidateSession(400, false, `Bearer ${token}`, token), false)
  assert.equal(shouldInvalidateSession(413, false, `Bearer ${token}`, token), false)
})

test('does not clear a newer session for a stale request token or login response', () => {
  assert.equal(shouldInvalidateSession(401, false, 'Bearer stale-token', 'current-token'), false)
  assert.equal(shouldInvalidateSession(401, true, 'Bearer current-token', 'current-token'), false)
})
