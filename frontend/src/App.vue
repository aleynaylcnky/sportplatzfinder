<script setup>
import { ref } from 'vue';
import keycloak from './keycloak';
import SportFacilityMap from './components/SportFacilityMap.vue';

// Reaktiver Authentifizierungsstatus und Benutzerdaten aus dem Keycloak-Token
const isAuthenticated = ref(keycloak.authenticated);
const username = ref(keycloak.tokenParsed?.preferred_username || '');
const roles = ref(keycloak.realmAccess?.roles || []);

// Leitet zur Keycloak-Login-Seite weiter
const login = () => keycloak.login();

// Meldet den Benutzer ab und kehrt zur Startseite zurück
const logout = () => keycloak.logout({ redirectUri: 'http://localhost:5173/' });
</script>

<template>
  <div class="app-container">
    <!-- Obere Navigationsleiste mit Titel und Login-/Logout-Steuerung -->
    <header class="navbar">
      <h1>Sportplatzfinder</h1>
      <div class="auth-controls">
        <template v-if="isAuthenticated">
          <span class="user-info">
            Hallo, <strong>{{ username }}</strong>
            <small v-if="roles.includes('ADMIN')"> (Admin)</small>
          </span>
          <button @click="logout" class="btn btn-secondary">Logout</button>
        </template>
        <template v-else>
          <button @click="login" class="btn btn-primary">Login</button>
        </template>
      </div>
    </header>

    <!-- Hauptbereich mit interaktiver Sportplatz-Karte -->
    <main class="content">
      <SportFacilityMap />
    </main>
  </div>
</template>

<style scoped>
/* Gesamtlayout über die volle Bildschirmhöhe */
.app-container {
  font-family: system-ui, -apple-system, sans-serif;
  height: 100vh;
  display: flex;
  flex-direction: column;
}

/* Navigationsleiste */
.navbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0.8rem 1.5rem;
  background-color: #1e293b;
  color: white;
}

.navbar h1 {
  margin: 0;
  font-size: 1.25rem;
}

.auth-controls {
  display: flex;
  align-items: center;
  gap: 1rem;
}

/* Schaltflächen */
.btn {
  padding: 0.45rem 1rem;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-weight: 600;
}

.btn-primary {
  background-color: #10b981;
  color: white;
}

.btn-secondary {
  background-color: #475569;
  color: white;
}

/* Karten-Container */
.content {
  flex: 1;
  display: flex;
  flex-direction: column;
}
</style>