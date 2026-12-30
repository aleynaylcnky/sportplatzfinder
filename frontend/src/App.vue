<script setup>
import { ref, computed } from 'vue';
import keycloak from './keycloak';
import SportFacilityMap from './components/SportFacilityMap.vue';
import ProfileView from './components/ProfileView.vue';

// Reaktiver Authentifizierungsstatus und Benutzerdaten aus dem Keycloak-Token
const isAuthenticated = ref(keycloak.authenticated);
const username = ref(keycloak.tokenParsed?.name || keycloak.tokenParsed?.preferred_username || '');
const roles = ref(keycloak.realmAccess?.roles || []);

// Initialen für den runden Lime-Avatar
const userInitials = computed(() => {
  if (!username.value) return 'AY';
  const parts = username.value.trim().split(/\s+/);
  if (parts.length >= 2) return (parts[0][0] + parts[1][0]).toUpperCase();
  return username.value.slice(0, 2).toUpperCase();
});

// Dynamischer Standort im Header
const currentLocation = ref('Standort wählen');
const updateLocation = (newLocation) => {
  if (newLocation) currentLocation.value = newLocation;
};

const activeTab = ref('discover');

const headerTitle = computed(() => {
  if (activeTab.value === 'profile') return 'Mein Profil';
  if (activeTab.value === 'favorites') return 'Merkliste';
  return currentLocation.value;
});

// Leitet zur Keycloak-Login-Seite weiter
const login = () => keycloak.login();

// Meldet den Benutzer ab und kehrt zur Startseite zurück
const logout = () => keycloak.logout({ redirectUri: 'http://localhost:5173/' });
</script>

<template>
  <div class="app-shell">
    <!-- Heller App-Header im Mockup-Stil -->
    <header class="app-header">
      <div class="header-left">
        <span class="kicker">RAUS. SPIELEN.</span>
        <h1 class="location-title">{{ headerTitle }}</h1>
      </div>

      <div class="auth-controls" v-if="activeTab !== 'profile'">
        <template v-if="isAuthenticated">
          <div
            class="avatar-badge"
            :title="`${username}${roles.includes('ADMIN') ? ' (Admin)' : ''}`"
            @click="activeTab = 'profile'"
          >
            {{ userInitials }}
          </div>
          <button @click="logout" class="btn-ghost">Logout</button>
        </template>
        <template v-else>
          <button @click="login" class="btn-login">Login</button>
        </template>
      </div>
    </header>

    <!-- Hauptbereich -->
    <main class="content">
      <SportFacilityMap
        v-show="activeTab === 'discover'"
        @location-changed="updateLocation"
      />

      <ProfileView
        v-if="activeTab === 'profile'"
        :username="username"
        :initials="userInitials"
        :location="currentLocation"
        :roles="roles"
        @logout="logout"
      />

      <div v-if="activeTab === 'favorites'" class="placeholder-tab">
        <p>Deine gespeicherten Sportplätze erscheinen hier.</p>
      </div>
    </main>

    <!-- Feste Bottom-Navigation -->
    <nav class="bottom-nav" aria-label="Hauptnavigation">
      <button
        class="nav-item"
        :class="{ active: activeTab === 'discover' }"
        @click="activeTab = 'discover'"
      >
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
          <polygon points="3 6 9 3 15 6 21 3 21 18 15 21 9 18 3 21" />
          <line x1="9" y1="3" x2="9" y2="18" />
          <line x1="15" y1="6" x2="15" y2="21" />
        </svg>
        <span>Entdecken</span>
      </button>

      <button
        class="nav-item"
        :class="{ active: activeTab === 'favorites' }"
        @click="activeTab = 'favorites'"
      >
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
          <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z" />
        </svg>
        <span>Merkliste</span>
      </button>

      <button
        class="nav-item"
        :class="{ active: activeTab === 'profile' }"
        @click="isAuthenticated ? (activeTab = 'profile') : login()"
      >
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
          <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2" />
          <circle cx="12" cy="7" r="4" />
        </svg>
        <span>Profil</span>
      </button>
    </nav>
  </div>
</template>

<style>
/* Globale Design-Tokens für die gesamte App */
:root {
  --brand-green: #0e6f4e;
  --brand-green-dark: #095239;
  --brand-dark: #14241e;
  --accent-lime: #ddf27a;
  --surface-mint: #eef5f1;
  --surface-white: #ffffff;
  --border-soft: #e2ebe6;
  --text-dark: #18221e;
  --text-muted: #5f6f68;
  --shadow-card: 0 8px 24px rgba(20, 36, 30, 0.08);
  --shadow-pill: 0 4px 12px rgba(20, 36, 30, 0.08);
}

* {
  box-sizing: border-box;
}

body {
  margin: 0;
  background-color: var(--surface-white);
  color: var(--text-dark);
  font-family: system-ui, -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
}
</style>

<style scoped>
.app-shell {
  height: 100dvh;
  display: flex;
  flex-direction: column;
  background-color: var(--surface-white);
}

/* Header */
.app-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0.9rem 1.15rem 0.5rem;
  background-color: var(--surface-white);
  z-index: 20;
}

.header-left {
  display: flex;
  flex-direction: column;
  gap: 0.1rem;
}

.kicker {
  font-size: 0.68rem;
  font-weight: 800;
  letter-spacing: 0.08em;
  color: var(--brand-green);
  text-transform: uppercase;
}

.location-title {
  margin: 0;
  font-size: 1.45rem;
  font-weight: 800;
  letter-spacing: -0.02em;
  color: var(--text-dark);
}

.auth-controls {
  display: flex;
  align-items: center;
  gap: 0.6rem;
}

.avatar-badge {
  width: 38px;
  height: 38px;
  border-radius: 999px;
  background-color: var(--accent-lime);
  color: var(--brand-dark);
  font-size: 0.85rem;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2px 6px rgba(20, 36, 30, 0.06);
  cursor: pointer;
}

.btn-login {
  padding: 0.45rem 1rem;
  border: none;
  border-radius: 999px;
  background-color: var(--brand-green);
  color: #ffffff;
  font-weight: 700;
  font-size: 0.85rem;
  cursor: pointer;
}

.btn-ghost {
  padding: 0.35rem 0.7rem;
  border: 1px solid var(--border-soft);
  border-radius: 999px;
  background-color: var(--surface-white);
  color: var(--text-muted);
  font-weight: 600;
  font-size: 0.78rem;
  cursor: pointer;
}

/* Hauptbereich */
.content {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.placeholder-tab {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--text-muted);
  font-size: 0.95rem;
  padding: 2rem;
}

/* Bottom-Navigation */
.bottom-nav {
  display: flex;
  justify-content: space-around;
  align-items: center;
  padding: 0.5rem 0.5rem calc(0.55rem + env(safe-area-inset-bottom));
  background-color: var(--surface-white);
  border-top: 1px solid var(--border-soft);
  z-index: 30;
}

.nav-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.22rem;
  background: none;
  border: none;
  color: var(--text-muted);
  font-size: 0.72rem;
  font-weight: 600;
  cursor: pointer;
  padding: 0.2rem 1rem;
  transition: color 0.15s ease;
}

.nav-item svg {
  width: 22px;
  height: 22px;
}

.nav-item.active {
  color: var(--brand-green);
  font-weight: 700;
}
</style>
