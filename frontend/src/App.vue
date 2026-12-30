<script setup>
import { ref, computed, watch } from 'vue';
import keycloak from './keycloak';
import SportFacilityMap from './components/SportFacilityMap.vue';
import ProfileView from './components/ProfileView.vue';

const FAVORITES_STORAGE_KEY = 'sportplatzfinder_favorites_v1';

// Reaktiver Authentifizierungsstatus und Benutzerdaten aus dem Keycloak-Token
const isAuthenticated = ref(Boolean(keycloak.authenticated));
const username = ref(keycloak.tokenParsed?.name || keycloak.tokenParsed?.preferred_username || '');
const roles = ref(keycloak.realmAccess?.roles || []);
const profileAvatar = ref('');

// Gespeicherte Favoriten (Objekte mit id, name, sportTypes, latitude, longitude, ...)
const favorites = ref([]);

try {
  const raw = localStorage.getItem(FAVORITES_STORAGE_KEY);
  if (raw) {
    const parsed = JSON.parse(raw);
    if (Array.isArray(parsed)) favorites.value = parsed;
  }
} catch (err) {
  console.error('Merkliste konnte nicht geladen werden:', err);
}

watch(
  favorites,
  (val) => {
    try {
      localStorage.setItem(FAVORITES_STORAGE_KEY, JSON.stringify(val));
    } catch (err) {
      console.error('Merkliste konnte nicht gespeichert werden:', err);
    }
  },
  { deep: true }
);

const favoriteIds = computed(() => favorites.value.map((f) => f.id));

const toggleFavorite = (facility) => {
  if (!facility?.id) return;
  const exists = favorites.value.some((f) => f.id === facility.id);
  if (exists) {
    favorites.value = favorites.value.filter((f) => f.id !== facility.id);
  } else {
    favorites.value = [facility, ...favorites.value];
  }
};

// Initialen für den runden Lime-Avatar
const userInitials = computed(() => {
  if (!username.value) return 'AY';
  const parts = username.value.trim().split(/\s+/);
  if (parts.length >= 2) return (parts[0][0] + parts[1][0]).toUpperCase();
  return username.value.slice(0, 2).toUpperCase();
});

// Übernimmt Änderungen aus dem Profil-Edit-Modal direkt für den Header-Avatar
const handleProfileUpdated = ({ displayName, initials, avatarDataUrl }) => {
  if (displayName) username.value = displayName;
  profileAvatar.value = avatarDataUrl || '';
  if (initials && !displayName) {
    username.value = initials;
  }
};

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
            <img v-if="profileAvatar" :src="profileAvatar" alt="Avatar" class="avatar-img" />
            <span v-else>{{ userInitials }}</span>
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
        :is-authenticated="isAuthenticated"
        :favorite-ids="favoriteIds"
        @location-changed="updateLocation"
        @toggle-favorite="toggleFavorite"
      />

      <ProfileView
        v-if="activeTab === 'profile'"
        :username="username"
        :initials="userInitials"
        :location="currentLocation"
        :roles="roles"
        @logout="logout"
        @profile-updated="handleProfileUpdated"
      />

      <section v-if="activeTab === 'favorites'" class="favorites-view">
        <div v-if="favorites.length === 0" class="placeholder-tab">
          <p>Noch keine Sportplätze gemerkt. Öffne einen Platz und tippe auf das Herz.</p>
        </div>

        <ul v-else class="favorites-list">
          <li v-for="item in favorites" :key="item.id" class="favorite-card">
            <div class="favorite-info">
              <span class="favorite-sport">{{ item.sportTypes?.join(' · ') || 'Sportplatz' }}</span>
              <strong class="favorite-name">{{ item.name }}</strong>
              <span class="favorite-coords">
                {{ Number(item.latitude).toFixed(4) }}, {{ Number(item.longitude).toFixed(4) }}
              </span>
            </div>
            <button
              type="button"
              class="remove-fav-btn"
              @click="toggleFavorite(item)"
              aria-label="Aus Merkliste entfernen"
            >
              ♥
            </button>
          </li>
        </ul>
      </section>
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
  overflow: hidden;
}

.avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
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

.content {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.favorites-view {
  flex: 1;
  overflow-y: auto;
  padding: 0.75rem 1.15rem 1.5rem;
}

.favorites-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 0.65rem;
}

.favorite-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
  padding: 0.9rem 1rem;
  border-radius: 18px;
  background: var(--surface-mint);
  border: 1px solid var(--border-soft);
}

.favorite-info {
  display: flex;
  flex-direction: column;
  gap: 0.15rem;
  min-width: 0;
}

.favorite-sport {
  font-size: 0.7rem;
  font-weight: 800;
  text-transform: uppercase;
  color: var(--brand-green);
}

.favorite-name {
  font-size: 1rem;
  color: var(--text-dark);
}

.favorite-coords {
  font-size: 0.78rem;
  color: var(--text-muted);
}

.remove-fav-btn {
  width: 38px;
  height: 38px;
  border-radius: 999px;
  border: none;
  background: var(--accent-lime);
  color: var(--brand-dark);
  font-size: 1rem;
  font-weight: 800;
  cursor: pointer;
  flex-shrink: 0;
}

.placeholder-tab {
  flex: 1;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  text-align: center;
  color: var(--text-muted);
  font-size: 0.95rem;
  padding: 2rem;
}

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
