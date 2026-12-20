import { defineConfig, loadEnv } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, '..', '') // the project's root .env
  return {
    plugins: [react(), tailwindcss()],
    // Only the public Google client id is put into the frontend. Never add secrets here.
    define: {
      'import.meta.env.GOOGLE_CLIENT_ID': JSON.stringify(env.GOOGLE_CLIENT_ID || process.env.GOOGLE_CLIENT_ID || ''),
    },
    server: { port: 5174, proxy: { '/api': 'http://localhost:8090' } },
  }
})
