import { createApp } from 'vue';
import './style.css';
import App from './App.vue';
import keycloak from './keycloak';

// Initialize Keycloak before starting the Vue app so login state is known on initial render
keycloak
  .init({
    // Silently checks in the background via SSO cookie whether a session already exists (no immediate redirect)
    onLoad: 'check-sso',
    // Disables the hidden session-check iframe (prevents unnecessary errors and delays)
    checkLoginIframe: false,
  })
  .then(() => {
    // Mount the Vue application into <div id="app"> only after the auth check has finished
    createApp(App).mount('#app');
  })
  .catch((error) => {
    // Safety net: still render the app instead of a blank page if the Keycloak server is unavailable
    console.error('Keycloak initialization failed:', error);
    createApp(App).mount('#app');
  });

  if ('serviceWorker' in navigator && import.meta.env.PROD) {
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('/sw.js').catch(() => {});
  });
}

