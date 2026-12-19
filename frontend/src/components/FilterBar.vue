<script setup>
import { ref } from 'vue';

defineProps({
  sports: { type: Array, required: true },
  isAuthenticated: { type: Boolean, required: true },
  isFormOpen: { type: Boolean, required: true },
  isLocating: { type: Boolean, default: false },
});

const emit = defineEmits(['search', 'toggle-form', 'locate']);

// Local filter state
const name = ref('');
const sport = ref('');
const isRadiusActive = ref(false);
const radiusKm = ref(5);

// Emits the current filter values to the parent component
const triggerSearch = () => {
  emit('search', {
    name: name.value.trim(),
    sport: sport.value,
    isRadiusActive: isRadiusActive.value,
    radiusKm: Number(radiusKm.value),
  });
};

// Resets all filters and reloads all facilities
const resetFilters = () => {
  name.value = '';
  sport.value = '';
  isRadiusActive.value = false;
  radiusKm.value = 5;
  triggerSearch();
};
</script>

<template>
  <div class="toolbar">
    <div class="filters">
      <input
        v-model="name"
        type="text"
        placeholder="Nach Name suchen..."
        class="input"
        @keyup.enter="triggerSearch"
      />

      <select v-model="sport" class="input" @change="triggerSearch">
        <option value="">Alle Sportarten</option>
        <option v-for="s in sports" :key="s.id" :value="s.name">
          {{ s.name }}
        </option>
      </select>

      <label class="checkbox-label">
        <input type="checkbox" v-model="isRadiusActive" @change="triggerSearch" />
        Umkreis (Kartenmitte):
      </label>
      <input
        v-if="isRadiusActive"
        v-model.number="radiusKm"
        type="number"
        min="1"
        max="100"
        class="input radius-input"
        @change="triggerSearch"
      />
      <span v-if="isRadiusActive" class="unit">km</span>

      <button @click="triggerSearch" class="btn btn-primary">Suchen</button>
      <button @click="resetFilters" class="btn btn-light">Zurücksetzen</button>
      <button
        type="button"
        @click="emit('locate')"
        :disabled="isLocating"
        class="btn btn-light"
        title="Auf meinen aktuellen GPS-Standort zentrieren"
      >
        {{ isLocating ? 'Suche Standort...' : '📍 Mein Standort' }}
      </button>
    </div>

    <!-- Button to toggle the submission form -->
    <button v-if="isAuthenticated" @click="emit('toggle-form')" class="btn btn-success">
      {{ isFormOpen ? 'Abbrechen' : '+ Sportplatz eintragen' }}
    </button>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 0.75rem;
  padding: 0.65rem 1.5rem;
  background-color: #f8fafc;
  border-bottom: 1px solid #cbd5e1;
}

.filters {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.5rem;
}

.input {
  padding: 0.4rem 0.65rem;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  font-size: 0.9rem;
}

.radius-input {
  width: 65px;
}

.unit {
  font-size: 0.85rem;
  color: #475569;
}

.checkbox-label {
  display: flex;
  align-items: center;
  gap: 0.35rem;
  font-size: 0.9rem;
  color: #1e293b;
  cursor: pointer;
}

.btn {
  padding: 0.42rem 0.85rem;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-weight: 600;
  font-size: 0.88rem;
}

.btn:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

.btn-primary {
  background-color: #2563eb;
  color: white;
}

.btn-light {
  background-color: #e2e8f0;
  color: #1e293b;
}

.btn-success {
  background-color: #10b981;
  color: white;
}
</style>
