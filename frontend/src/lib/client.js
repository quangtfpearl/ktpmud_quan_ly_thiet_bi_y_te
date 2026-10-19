export class ApiError extends Error {
  constructor(status, data) {
    super(data.message || (status === 401 ? 'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.' : 'Không thực hiện được yêu cầu.'));
    this.status = status;
    this.fields = data.fieldErrors || {};
  }
}

// One client per tab. Tokens never enter localStorage, sessionStorage, URL or logs.
export function createClient(fetcher = (...args) => fetch(...args), onExpired = () => {}) {
  let session = null;
  let generation = 0;
  let refreshing = null;
  const clear = () => { generation++; session = null; refreshing = null; };
  async function send(path, options, token) {
    let response;
    try {
      response = await fetcher(`/api/v1${path}`, {
        ...options, credentials: 'omit', cache: 'no-store',
        headers: { Accept: 'application/json', ...(options.body ? { 'Content-Type': 'application/json' } : {}),
          ...(token ? { Authorization: `Bearer ${token}` } : {}) },
        body: options.body ? JSON.stringify(options.body) : undefined,
      });
    } catch {
      throw new Error('Không kết nối được máy chủ. Kiểm tra backend đang chạy rồi thử lại.');
    }
    const data = response.status === 204 ? null : await response.json().catch(() => ({}));
    if (!response.ok) throw new ApiError(response.status, data || {});
    return data;
  }
  async function renew(expectedGeneration) {
    if (!session || expectedGeneration !== generation) throw new ApiError(401, {});
    if (!refreshing) {
      const pending = send('/auth/refresh', { method: 'POST', body: { refreshToken: session.refreshToken } })
        .then(next => {
          if (generation !== expectedGeneration) throw new ApiError(401, {});
          session = next;
        })
        .catch(error => {
          if (generation === expectedGeneration) { clear(); onExpired(); }
          throw error;
        })
        .finally(() => { if (refreshing === pending) refreshing = null; });
      refreshing = pending;
    }
    await refreshing;
  }
  return {
    async login(username, password) {
      clear(); const expected = generation;
      const next = await send('/auth/login', { method: 'POST', body: { username, password, deviceName: 'MedEquip Web' } });
      if (generation !== expected) throw new ApiError(401, {});
      session = next; return next.user;
    },
    async request(path, options = {}) {
      const expected = generation;
      const usedToken = session?.accessToken;
      if (!usedToken) throw new ApiError(401, {});
      try {
        const data = await send(path, options, usedToken);
        if (generation !== expected) throw new ApiError(401, {});
        return data;
      } catch (error) {
        if (!(error instanceof ApiError) || error.status !== 401 || generation !== expected) throw error;
        // A different concurrent request may have already rotated the token.
        if (session?.accessToken === usedToken) await renew(expected);
        if (!session || generation !== expected) throw new ApiError(401, {});
        try {
          const data = await send(path, options, session.accessToken);
          if (generation !== expected) throw new ApiError(401, {});
          return data;
        }
        catch (retryError) {
          if (retryError instanceof ApiError && retryError.status === 401 && generation === expected) { clear(); onExpired(); }
          throw retryError;
        }
      }
    },
    async logout() {
      try { if (session) await this.request('/auth/logout', { method: 'POST' }); }
      finally { clear(); }
    },
  };
}
