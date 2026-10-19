import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createClient, ApiError } from '../src/lib/client.js';

const response = (status, body) => new Response(status === 204 ? null : JSON.stringify(body), { status });
const tokens = (accessToken = 'access-old', refreshToken = 'refresh-old') => ({ accessToken, refreshToken, user: { username: 'staff' } });

test('parallel 401 responses rotate refresh token exactly once and retry with new bearer', async () => {
  let refreshes = 0; let reads = 0;
  const client = createClient(async (url, options) => {
    if (url.endsWith('/auth/login')) return response(200, tokens());
    if (url.endsWith('/auth/refresh')) {
      refreshes++;
      assert.equal(JSON.parse(options.body).refreshToken, 'refresh-old');
      await new Promise(resolve => setTimeout(resolve, 15));
      return response(200, tokens('access-new', 'refresh-new'));
    }
    reads++;
    assert.equal(options.credentials, 'omit');
    return options.headers.Authorization === 'Bearer access-new' ? response(200, { ok: true }) : response(401, {});
  });
  await client.login('staff', 'fake-only');
  const result = await Promise.all([client.request('/equipments'), client.request('/repair-requests')]);
  assert.equal(refreshes, 1); assert.equal(reads, 4); assert.deepEqual(result, [{ ok: true }, { ok: true }]);
});

test('failed refresh clears session and requests login without an infinite retry', async () => {
  let expired = 0; let refreshes = 0;
  const client = createClient(async url => {
    if (url.endsWith('/auth/login')) return response(200, tokens());
    if (url.endsWith('/auth/refresh')) refreshes++;
    return response(401, {});
  }, () => expired++);
  await client.login('staff', 'fake-only');
  await assert.rejects(client.request('/equipments'), e => e instanceof ApiError && e.status === 401);
  await assert.rejects(client.request('/equipments'));
  assert.equal(expired, 1); assert.equal(refreshes, 1);
});

test('403 and validation errors are returned without refreshing or repeating a mutation', async () => {
  let writes = 0; let refreshes = 0;
  const client = createClient(async url => {
    if (url.endsWith('/auth/login')) return response(200, tokens());
    if (url.endsWith('/auth/refresh')) refreshes++;
    writes++; return response(403, { message: 'Không đủ quyền.', fieldErrors: { code: 'Lỗi' } });
  });
  await client.login('staff', 'fake-only');
  await assert.rejects(client.request('/equipments', { method: 'POST', body: {} }), e => e.status === 403 && e.fields.code === 'Lỗi');
  assert.equal(writes, 1); assert.equal(refreshes, 0);
});

test('logout clears local session even when the server is unavailable', async () => {
  let calls = 0;
  const client = createClient(async url => {
    calls++;
    if (url.endsWith('/auth/login')) return response(200, tokens());
    throw new Error('network down');
  });
  await client.login('staff', 'fake-only'); await assert.rejects(client.logout());
  await assert.rejects(client.request('/equipments'), e => e.status === 401); assert.equal(calls, 2);
});

test('late refresh cannot restore a session after logout', async () => {
  let resolveRefresh; let expired = 0;
  const client = createClient(async url => {
    if (url.endsWith('/auth/login')) return response(200, tokens());
    if (url.endsWith('/auth/logout')) return response(204);
    if (url.endsWith('/auth/refresh')) return new Promise(resolve => { resolveRefresh = () => resolve(response(200, tokens('late-access'))); });
    return response(401, {});
  }, () => expired++);
  await client.login('staff', 'fake-only');
  const pending = client.request('/equipments');
  while (!resolveRefresh) await new Promise(resolve => setTimeout(resolve, 1));
  await client.logout(); resolveRefresh(); await assert.rejects(pending);
  await assert.rejects(client.request('/equipments')); assert.equal(expired, 0);
});
