import { createApp } from 'vue';
import './style.css';
import App from './App.vue';
import keycloak from './keycloak';

// Keycloak vor dem Start der Vue-App initialisieren, damit der Login-Status beim ersten Rendern feststeht
keycloak
  .init({
    // Prüft leise im Hintergrund per SSO-Cookie, ob schon eine Sitzung besteht (ohne sofortigen Redirect zum Login)
    onLoad: 'check-sso',
    // Deaktiviert den versteckten Session-Check-Iframe (verhindert unnötige Fehlermeldungen und Wartezeiten)
    checkLoginIframe: false,
  })
  .then(() => {
    // Vue-Anwendung erst nach abgeschlossener Auth-Prüfung in das HTML-Element <div id="app"> einhängen
    createApp(App).mount('#app');
  })
  .catch((error) => {
    // Sicherheitsnetz: Selbst wenn Keycloak-Server abstürzt, wird die App trotzdem angezeigt statt weiße Fehlerseite
    console.error('Keycloak-Initialisierung fehlgeschlagen:', error);
    createApp(App).mount('#app');
  });