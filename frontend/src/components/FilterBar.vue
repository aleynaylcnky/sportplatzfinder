<script setup>
import { ref } from 'vue';

defineProps({
  sportTypes: { type: Array, required: true },
  isAuthenticated: { type: Boolean, required: true },
  formOpen: { type: Boolean, required: true },
});

const emit = defineEmits(['search', 'toggleForm']);

// Lokale Filterzustände
const name = ref('');
const sportType = ref('');
const radiusActive = ref(false);
const radiusKm = ref(5);

// Sendet die aktuellen Filterwerte an die Elternkomponente
const triggerSearch = () => {
  emit('search', {
    name: name.value.trim(),
    sportType: sportType.value,
    radiusActive: radiusActive.value,
    radiusKm: Number(radiusKm.value),
  });
};

// Sportart per Pill auswählen
const selectSportType = (selected) => {
  sportType.value = selected;
  triggerSearch();
};

// Setzt alle Filter zurück und lädt alle Plätze neu
const reset = () => {
  name.value = '';
  sportType.value = '';
  radiusActive.value = false;
  radiusKm.value = 5;
  triggerSearch();
};
</script>

<template>
  <div class="filter-bar">
    <!-- Suchfeld im Mint-Stil -->
    <div class="search-row">
      <div class="search-box">
        <svg class="search-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
          <circle cx="11" cy="11" r="8" />
          <line x1="21" y1="21" x2="16.65" y2="16.65" />
        </svg>
        <input
          v-model="name"
          type="text"
          placeholder="Sportplatz oder Adresse suchen"
          class="search-input"
          @keyup.enter="triggerSearch"
        />
        <button
          v-if="name"
          type="button"
          class="clear-btn"
          @click="reset"
          aria-label="Suche zurücksetzen"
        >
          ×
        </button>
      </div>

      <!-- Button zum Eintragen eines neuen Sportplatzes -->
      <button
        v-if="isAuthenticated"
        @click="$emit('toggleForm')"
        class="btn-add"
        :class="{ 'is-cancel': formOpen }"
      >
        {{ formOpen ? 'Abbrechen' : '+ Platz' }}
      </button>
    </div>

    <!-- Horizontal scrollbare Filter-Pills -->
    <div class="pills-row">
      <button
        type="button"
        class="pill"
        :class="{ active: sportType === '' }"
        @click="selectSportType('')"
      >
        Alle
      </button>

      <button
        v-for="s in sportTypes"
        :key="s.id"
        type="button"
        class="pill"
        :class="{ active: sportType === s.name }"
        @click="selectSportType(s.name)"
      >
        {{ s.name }}
      </button>

      <!-- Kompaktes Umkreis-Toggle -->
      <label class="pill radius-pill" :class="{ active: radiusActive }">
        <input
          type="checkbox"
          v-model="radiusActive"
          @change="triggerSearch"
          hidden
        />
        <span>Umkreis</span>
        <span v-if="radiusActive" class="radius-controls" @click.stop>
          <input
            v-model.number="radiusKm"
            type="number"
            min="1"
            max="100"
            class="radius-number"
            @change="triggerSearch"
          />
          km
        </span>
      </label>
    </div>
  </div>
</template>

<style scoped>
.filter-bar {
  display: flex;
  flex-direction: column;
  gap: 0.7rem;
  padding: 0.4rem 1.15rem 0.75rem;
  background-color: var(--surface-white, #ffffff);
  border-bottom: 1px solid var(--border-soft, #e2ebe6);
}

.search-row {
  display: flex;
  align-items: center;
  gap: 0.55rem;
}

.search-box {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 0.55rem;
  background-color: var(--surface-mint, #eef5f1);
  border-radius: 14px;
  padding: 0.65rem 0.9rem;
}

.search-icon {
  width: 18px;
  height: 18px;
  color: var(--brand-green, #0e6f4e);
  flex-shrink: 0;
}

.search-input {
  flex: 1;
  border: none;
  background: transparent;
  font-size: 0.95rem;
  color: var(--text-dark, #18221e);
  outline: none;
}

.search-input::placeholder {
  color: var(--text-muted, #5f6f68);
}

.clear-btn {
  border: none;
  background: none;
  color: var(--text-muted, #5f6f68);
  font-size: 1.2rem;
  line-height: 1;
  cursor: pointer;
  padding: 0 0.2rem;
}

.btn-add {
  padding: 0.62rem 0.95rem;
  border: none;
  border-radius: 14px;
  background-color: var(--brand-green, #0e6f4e);
  color: #ffffff;
  font-size: 0.85rem;
  font-weight: 700;
  cursor: pointer;
  white-space: nowrap;
}

.btn-add.is-cancel {
  background-color: var(--brand-dark, #14241e);
}

/* Filter-Pills */
.pills-row {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  overflow-x: auto;
  scrollbar-width: none;
  padding-bottom: 0.1rem;
}

.pills-row::-webkit-scrollbar {
  display: none;
}

.pill {
  display: inline-flex;
  align-items: center;
  gap: 0.35rem;
  padding: 0.48rem 0.95rem;
  border-radius: 999px;
  border: 1px solid var(--border-soft, #e2ebe6);
  background-color: var(--surface-white, #ffffff);
  color: var(--text-dark, #18221e);
  font-size: 0.84rem;
  font-weight: 600;
  white-space: nowrap;
  cursor: pointer;
  transition: all 0.15s ease;
}

.pill.active {
  background-color: var(--brand-green, #0e6f4e);
  border-color: var(--brand-green, #0e6f4e);
  color: #ffffff;
}

.radius-pill {
  user-select: none;
}

.radius-controls {
  display: inline-flex;
  align-items: center;
  gap: 0.2rem;
  margin-left: 0.2rem;
}

.radius-number {
  width: 42px;
  border: none;
  border-radius: 999px;
  padding: 0.1rem 0.3rem;
  font-size: 0.78rem;
  font-weight: 700;
  text-align: center;
  color: var(--brand-dark, #14241e);
  background-color: #ffffff;
}
</style>
