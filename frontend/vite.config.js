import { defineConfig } from 'vite';
import vue from '@vitejs/plugin-vue';

/**
 * Vite configuration for the Vue frontend.
 */
export default defineConfig({
  // Enables support for Vue Single File Components (.vue files)
  plugins: [vue()],
  server: {
    // Development proxy: intercepts all requests to /api/... and forwards them to the backend
    proxy: {
      '/api': {
        // Target address of the Spring Boot backend (Docker container)
        target: 'http://localhost:8080',
        // Adjusts the Host header to match the target; prevents CORS issues between port 5173 and port 8080
        changeOrigin: true,
      },
    },
  },
});
