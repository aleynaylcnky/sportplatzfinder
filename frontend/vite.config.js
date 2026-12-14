import { defineConfig } from 'vite';
import vue from '@vitejs/plugin-vue';

/**
 * Vite-Konfiguration für das Vue-Frontend.
 */
export default defineConfig({
  // Aktiviert die Unterstützung für Vue Single File Components (.vue-Dateien)
  plugins: [vue()],
  server: {
    // Entwicklungs-Proxy: Fängt alle Requests an /api/... ab und leitet sie an das Backend weiter
    proxy: {
      '/api': {
        // Zieladresse des Spring-Boot-Backends (Docker-Container)
        target: 'http://localhost:8080',
        // Passt den Host-Header an das Ziel an; verhindert CORS-Fehler zwischen Port 5173 und Port 8080
        changeOrigin: true,
      },
    },
  },
});