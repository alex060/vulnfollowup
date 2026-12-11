import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  // En desarrollo, las peticiones /api van al backend local
  server: {
    proxy: {
      // El backend usa HTTPS con certificado autofirmado: secure:false para aceptarlo en desarrollo
      '/api': { target: process.env.VITE_API_TARGET ?? 'https://localhost:8443', secure: false },
    },
  },
})
