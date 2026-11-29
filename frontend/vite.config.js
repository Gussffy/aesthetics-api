import { defineConfig, loadEnv } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const proxy = {
    '/api': {
      target: env.API_PROXY_TARGET || 'http://localhost:8080',
      // Preserve the browser's host so Spring sees the same origin as the page.
      changeOrigin: false,
      rewrite: (path) => path.replace(/^\/api(?=\/|$)/, ''),
    },
  }

  return {
    plugins: [react()],
    server: { port: 3000, strictPort: true, proxy },
    preview: { port: 3000, strictPort: true, proxy },
  }
})
