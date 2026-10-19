import { defineConfig } from 'vite';

// Dev/preview proxy is local convenience, not the deferred API Gateway.
export default defineConfig({
  server: { proxy: { '/api': 'http://127.0.0.1:8080' } },
  preview: { proxy: { '/api': 'http://127.0.0.1:8080' } },
});
