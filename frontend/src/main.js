import { createApp } from 'vue';
import './style.css';
import App from './App.vue';
import keycloak from './keycloak';

keycloak
  .init({
    onLoad: 'check-sso',
    checkLoginIframe: false,
  })
  .then(() => {
    createApp(App).mount('#app');
  })
  .catch((error) => {
    console.error('Keycloak-Initialisierung fehlgeschlagen:', error);
    createApp(App).mount('#app');
  });