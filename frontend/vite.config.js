import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// O build vai direto para dentro do cliente Java (resources/web), que serve a
// interface pela ponte HTTP local. Em desenvolvimento (npm run dev), as chamadas
// /api sao repassadas para a ponte do cliente Java rodando na porta 8090.
export default defineConfig({
  plugins: [react()],
  base: '/',
  build: {
    outDir: '../vetcore-cliente/src/main/resources/web',
    emptyOutDir: true,
    chunkSizeWarningLimit: 900,
  },
  server: {
    port: 5173,
    proxy: {
      '/api': { target: 'http://127.0.0.1:8090', changeOrigin: true },
    },
  },
})
