import { defineConfig } from 'vite';

// Vite remains a development server. API calls go through the actual Gateway.
const apiTarget=process.env.VITE_API_TARGET||'http://127.0.0.1:8081';
export default defineConfig({
  server: { proxy: { '/api': apiTarget } },
  preview: { proxy: { '/api': apiTarget } },
});
