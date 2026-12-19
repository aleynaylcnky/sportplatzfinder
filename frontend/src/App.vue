<script setup>
import { computed, ref } from 'vue';
import keycloak from './keycloak';
import SportsFacilityMap from './components/SportsFacilityMap.vue';

const isAuthenticated = ref(Boolean(keycloak.authenticated));
const username = ref(keycloak.tokenParsed?.preferred_username || '');
const roles = ref(keycloak.realmAccess?.roles || []);
const isAdmin = computed(() => roles.value.includes('ADMIN'));
const isAdminOpen = ref(false);

const login = () => keycloak.login({ redirectUri: window.location.href });
const logout = () => keycloak.logout({ redirectUri: `${window.location.origin}/` });
</script>

<template>
  <div class="app-container">
    <header class="navbar">
      <h1>Sportplatzfinder</h1>
      <div class="auth-controls">
        <button
          v-if="isAuthenticated && isAdmin"
          type="button"
          class="btn btn-admin"
          @click="isAdminOpen = !isAdminOpen"
        >
          {{ isAdminOpen ? 'Admin schließen' : 'Admin' }}
        </button>

        <template v-if="isAuthenticated">
          <span class="user-info">
            Hallo, <strong>{{ username }}</strong>
          </span>
          <button @click="logout" class="btn btn-secondary">Logout</button>
        </template>
        <template v-else>
          <button @click="login" class="btn btn-primary">Login</button>
        </template>
      </div>
    </header>

    <main class="content">
      <SportsFacilityMap
        :is-admin-open="isAdminOpen"
        @close-admin="isAdminOpen = false"
      />
    </main>
  </div>
</template>

<style scoped>
.app-container {
  font-family: system-ui, -apple-system, sans-serif;
  height: 100dvh;
  display: flex;
  flex-direction: column;
}

.navbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0.75rem 1.25rem;
  background-color: #0b6e4f;
  color: white;
}

.navbar h1 {
  margin: 0;
  font-size: 1.2rem;
}

.auth-controls {
  display: flex;
  align-items: center;
  gap: 0.75rem;
}

.btn {
  padding: 0.42rem 0.9rem;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-weight: 600;
  font-size: 0.86rem;
}

.btn-primary {
  background-color: #d9f99d;
  color: #14532d;
}

.btn-secondary {
  background-color: rgba(255, 255, 255, 0.18);
  color: white;
}

.btn-admin {
  background-color: #ffffff;
  color: #0b6e4f;
}

.content {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
}
</style>
