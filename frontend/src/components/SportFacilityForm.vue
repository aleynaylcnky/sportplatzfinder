<script setup>
import { ref, watch } from 'vue';
import keycloak from '../keycloak';
import { createSportFacility } from '../services/sportFacilityApi';

const props = defineProps({
  sportTypes: { type: Array, required: true },
  latitude: { type: Number, required: true },
  longitude: { type: Number, required: true },
});

const emit = defineEmits(['submitted', 'error', 'coordinatesChanged']);

const sending = ref(false);
const form = ref({
  name: '',
  description: '',
  latitude: props.latitude,
  longitude: props.longitude,
  surface: '',
  lighting: false,
  numberOfHoops: '',
  freeOfCharge: true,
  sportTypeIds: [],
});

// Übernimmt neue Koordinaten, wenn der Nutzer auf die Karte klickt
watch(
  () => [props.latitude, props.longitude],
  ([newLat, newLng]) => {
    form.value.latitude = newLat;
    form.value.longitude = newLng;
  }
);

// Meldet manuelle Änderungen in den Koordinatenfeldern an die Karte zurück
const updateCoordinates = () => {
  emit('coordinatesChanged', {
    latitude: Number(form.value.latitude),
    longitude: Number(form.value.longitude),
  });
};

// Validiert das Formular und sendet den neuen Sportplatz ans Backend
const submit = async () => {
  if (!keycloak.authenticated) {
    emit('error', 'Bitte logge dich zuerst ein, um einen Sportplatz einzureichen.');
    return;
  }

  if (form.value.sportTypeIds.length === 0) {
    emit('error', 'Bitte wähle mindestens eine Sportart aus.');
    return;
  }

  sending.value = true;
  try {
    const payload = {
      name: form.value.name.trim(),
      description: form.value.description.trim() || null,
      latitude: Number(form.value.latitude),
      longitude: Number(form.value.longitude),
      surface: form.value.surface.trim() || null,
      lighting: form.value.lighting,
      numberOfHoops:
        form.value.numberOfHoops !== '' && form.value.numberOfHoops !== null
          ? Number(form.value.numberOfHoops)
          : null,
      freeOfCharge: form.value.freeOfCharge,
      sportTypeIds: form.value.sportTypeIds,
    };

    await createSportFacility(payload);

    // Formular zurücksetzen und Erfolg an Elternkomponente melden
    form.value.name = '';
    form.value.description = '';
    form.value.surface = '';
    form.value.numberOfHoops = '';
    form.value.sportTypeIds = [];

    emit(
      'submitted',
      'Sportplatz eingereicht! Er hat den Status PENDING und erscheint auf der Karte, sobald ein Admin ihn freigibt.'
    );
  } catch (err) {
    emit('error', `Speichern fehlgeschlagen: ${err.message}`);
  } finally {
    sending.value = false;
  }
};
</script>

<template>
  <aside class="side-panel">
    <h2>Neuen Sportplatz eintragen</h2>
    <p class="hint">Tipp: Klicke einfach auf die Karte, um den Standort zu setzen.</p>

    <form @submit.prevent="submit" class="form-grid">
      <label>
        Name *
        <input v-model="form.name" type="text" required maxlength="150" class="input" />
      </label>

      <label>
        Beschreibung
        <textarea v-model="form.description" rows="2" class="input"></textarea>
      </label>

      <div class="coord-row">
        <label>
          Breitengrad *
          <input
            v-model.number="form.latitude"
            type="number"
            step="any"
            required
            class="input"
            @input="updateCoordinates"
          />
        </label>
        <label>
          Längengrad *
          <input
            v-model.number="form.longitude"
            type="number"
            step="any"
            required
            class="input"
            @input="updateCoordinates"
          />
        </label>
      </div>

      <div class="sport-types-box">
        <span class="field-title">Sportarten *</span>
        <p v-if="sportTypes.length === 0" class="warn-small">
          Hinweis: In der Datenbank sind noch keine Sportarten hinterlegt.
        </p>
        <div v-else class="sport-types-list">
          <label v-for="s in sportTypes" :key="s.id" class="checkbox-label">
            <input type="checkbox" :value="s.id" v-model="form.sportTypeIds" />
            {{ s.name }}
          </label>
        </div>
      </div>

      <label>
        Untergrund
        <input
          v-model="form.surface"
          type="text"
          placeholder="z. B. Tartan, Rasen, Asphalt"
          maxlength="100"
          class="input"
        />
      </label>

      <label>
        Anzahl Körbe (optional)
        <input v-model="form.numberOfHoops" type="number" min="0" class="input" />
      </label>

      <div class="toggle-row">
        <label class="checkbox-label">
          <input type="checkbox" v-model="form.lighting" />
          Beleuchtung vorhanden
        </label>
        <label class="checkbox-label">
          <input type="checkbox" v-model="form.freeOfCharge" />
          Kostenlos nutzbar
        </label>
      </div>

      <button type="submit" :disabled="sending" class="btn btn-success submit-btn">
        {{ sending ? 'Wird gespeichert...' : 'Sportplatz einreichen' }}
      </button>
    </form>
  </aside>
</template>

<style scoped>
.side-panel {
  width: 360px;
  max-width: 100%;
  background-color: #ffffff;
  border-left: 1px solid #cbd5e1;
  padding: 1.25rem;
  overflow-y: auto;
}

.side-panel h2 {
  margin: 0 0 0.25rem 0;
  font-size: 1.15rem;
  color: #0f172a;
}

.hint {
  margin: 0 0 1rem 0;
  font-size: 0.82rem;
  color: #475569;
}

.form-grid {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}

.form-grid label {
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
  font-size: 0.85rem;
  font-weight: 600;
  color: #334155;
}

.input {
  padding: 0.4rem 0.65rem;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  font-size: 0.9rem;
  width: 100%;
}

.coord-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.5rem;
}

.sport-types-box {
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
}

.field-title {
  font-size: 0.85rem;
  font-weight: 600;
  color: #334155;
}

.sport-types-list {
  display: flex;
  flex-wrap: wrap;
  gap: 0.65rem;
  padding: 0.5rem;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
}

.checkbox-label {
  display: flex;
  flex-direction: row !important;
  align-items: center;
  gap: 0.35rem;
  font-size: 0.9rem;
  font-weight: 400 !important;
  color: #1e293b;
  cursor: pointer;
}

.warn-small {
  margin: 0;
  font-size: 0.8rem;
  color: #b45309;
  background-color: #fef3c7;
  padding: 0.45rem;
  border-radius: 5px;
}

.toggle-row {
  display: flex;
  flex-direction: column;
  gap: 0.4rem;
}

.btn-success {
  padding: 0.6rem;
  margin-top: 0.4rem;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-weight: 600;
  font-size: 0.88rem;
  background-color: #10b981;
  color: white;
}
</style>