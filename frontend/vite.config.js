import { defineConfig } from 'vite';
import vue from '@vitejs/plugin-vue';

/**
 * Vite-Konfiguration für das Vue-Frontend.
 * Leitet API-Anfragen an /api während der lokalen Entwicklung an das
 * Spring-Boot-Backend (Port 8080) weiter, um CORS-Probleme zu vermeiden.
 */
export default defineConfig({
  plugins: [vue()],
  server: {
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
});