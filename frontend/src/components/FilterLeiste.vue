<script setup>
import { ref } from 'vue';

defineProps({
  sportarten: { type: Array, required: true },
  isAuthenticated: { type: Boolean, required: true },
  formOffen: { type: Boolean, required: true },
});

const emit = defineEmits(['suchen', 'formularUmschalten']);

// Lokale Filterzustände
const name = ref('');
const sportart = ref('');
const umkreisAktiv = ref(false);
const radiusKm = ref(5);

// Sendet die aktuellen Filterwerte an die Elternkomponente
const sucheAusloesen = () => {
  emit('suchen', {
    name: name.value.trim(),
    sportart: sportart.value,
    umkreisAktiv: umkreisAktiv.value,
    radiusKm: Number(radiusKm.value),
  });
};

// Setzt alle Filter zurück und lädt alle Plätze neu
const zuruecksetzen = () => {
  name.value = '';
  sportart.value = '';
  umkreisAktiv.value = false;
  radiusKm.value = 5;
  sucheAusloesen();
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
        @keyup.enter="sucheAusloesen"
      />

      <select v-model="sportart" class="input" @change="sucheAusloesen">
        <option value="">Alle Sportarten</option>
        <option
          v-for="s in sportarten"
          :key="s.id"
          :value="s.bezeichnung || s.name"
        >
          {{ s.bezeichnung || s.name }}
        </option>
      </select>

      <label class="checkbox-label">
        <input type="checkbox" v-model="umkreisAktiv" @change="sucheAusloesen" />
        Umkreis (Kartenmitte):
      </label>
      <input
        v-if="umkreisAktiv"
        v-model.number="radiusKm"
        type="number"
        min="1"
        max="100"
        class="input radius-input"
        @change="sucheAusloesen"
      />
      <span v-if="umkreisAktiv" class="unit">km</span>

      <button @click="sucheAusloesen" class="btn btn-primary">Suchen</button>
      <button @click="zuruecksetzen" class="btn btn-light">Zurücksetzen</button>
    </div>

    <!-- Button zum Ein- und Ausblenden des Eingabeformulars -->
    <button v-if="isAuthenticated" @click="$emit('formularUmschalten')" class="btn btn-success">
      {{ formOffen ? 'Abbrechen' : '+ Sportplatz eintragen' }}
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