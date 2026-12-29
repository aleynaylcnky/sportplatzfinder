<script setup>
import { ref, watch } from 'vue';
import keycloak from '../keycloak';
import { createSportFacility } from '../services/sportFacilityApi';

const props = defineProps({
  sportTypes: { type: Array, required: true },
  latitude: { type: Number, required: true },
  longitude: { type: Number, required: true },
});

const emit = defineEmits(['submitted', 'error', 'coordinatesChanged', 'close']);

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

// Schaltet eine Sportart per Chip an oder aus
const toggleSportType = (id) => {
  const idx = form.value.sportTypeIds.indexOf(id);
  if (idx === -1) {
    form.value.sportTypeIds.push(id);
  } else {
    form.value.sportTypeIds.splice(idx, 1);
  }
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
  <aside class="sheet-panel">
    <div class="sheet-header">
      <div>
        <span class="kicker">NEUER EINTRAG</span>
        <h2>Sportplatz eintragen</h2>
      </div>
      <button
        type="button"
        class="close-btn"
        aria-label="Formular schließen"
        @click="emit('close')"
      >
        ×
      </button>
    </div>

    <div class="hint-box">
      Tipp: Klicke auf die Karte, um den Standort zu setzen.
    </div>

    <form @submit.prevent="submit" class="form-grid">
      <label class="field">
        <span>Name *</span>
        <input
          v-model="form.name"
          type="text"
          required
          maxlength="150"
          placeholder="z. B. Streetball Weil"
          class="input"
        />
      </label>

      <label class="field">
        <span>Beschreibung</span>
        <textarea
          v-model="form.description"
          rows="2"
          placeholder="Kurzer Eindruck, Zugang, Besonderheiten..."
          class="input"
        ></textarea>
      </label>

      <div class="coord-row">
        <label class="field">
          <span>Breitengrad *</span>
          <input
            v-model.number="form.latitude"
            type="number"
            step="any"
            required
            class="input"
            @input="updateCoordinates"
          />
        </label>
        <label class="field">
          <span>Längengrad *</span>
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

      <div class="field">
        <span>Sportarten *</span>
        <p v-if="sportTypes.length === 0" class="warn-small">
          Hinweis: In der Datenbank sind noch keine Sportarten hinterlegt.
        </p>
        <div v-else class="chip-grid">
          <button
            v-for="s in sportTypes"
            :key="s.id"
            type="button"
            class="sport-chip"
            :class="{ active: form.sportTypeIds.includes(s.id) }"
            @click="toggleSportType(s.id)"
          >
            {{ s.name }}
          </button>
        </div>
      </div>

      <div class="coord-row">
        <label class="field">
          <span>Untergrund</span>
          <input
            v-model="form.surface"
            type="text"
            placeholder="z. B. Tartan, Rasen"
            maxlength="100"
            class="input"
          />
        </label>

        <label class="field">
          <span>Körbe (optional)</span>
          <input
            v-model="form.numberOfHoops"
            type="number"
            min="0"
            placeholder="z. B. 2"
            class="input"
          />
        </label>
      </div>

      <div class="toggle-cards">
        <label class="toggle-card" :class="{ active: form.lighting }">
          <input type="checkbox" v-model="form.lighting" hidden />
          <span class="toggle-title">Beleuchtung</span>
          <span class="toggle-state">{{ form.lighting ? 'Vorhanden' : 'Keine' }}</span>
        </label>

        <label class="toggle-card" :class="{ active: form.freeOfCharge }">
          <input type="checkbox" v-model="form.freeOfCharge" hidden />
          <span class="toggle-title">Kostenlos</span>
          <span class="toggle-state">{{ form.freeOfCharge ? 'Frei nutzbar' : 'Gebührenpflichtig' }}</span>
        </label>
      </div>

      <button type="submit" :disabled="sending" class="submit-btn">
        {{ sending ? 'Wird gespeichert...' : 'Sportplatz einreichen' }}
      </button>
    </form>
  </aside>
</template>

<style scoped>
.sheet-panel {
  width: 390px;
  max-width: 100%;
  height: 100%;
  background-color: var(--surface-white, #ffffff);
  border-left: 1px solid var(--border-soft, #e2ebe6);
  padding: 1.15rem 1.2rem 1.5rem;
  overflow-y: auto;
  z-index: 600;
  box-shadow: -8px 0 24px rgba(20, 36, 30, 0.08);
}

.sheet-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 0.75rem;
  margin-bottom: 0.75rem;
}

.kicker {
  font-size: 0.68rem;
  font-weight: 800;
  letter-spacing: 0.08em;
  color: var(--brand-green, #0e6f4e);
}

.sheet-header h2 {
  margin: 0.1rem 0 0;
  font-size: 1.25rem;
  font-weight: 800;
  color: var(--text-dark, #18221e);
}

.close-btn {
  width: 34px;
  height: 34px;
  border-radius: 999px;
  border: 1px solid var(--border-soft, #e2ebe6);
  background-color: var(--surface-mint, #eef5f1);
  color: var(--text-dark, #18221e);
  font-size: 1.25rem;
  line-height: 1;
  cursor: pointer;
  flex-shrink: 0;
}

.hint-box {
  background-color: var(--surface-mint, #eef5f1);
  color: var(--brand-green, #0e6f4e);
  border-radius: 12px;
  padding: 0.6rem 0.8rem;
  font-size: 0.82rem;
  font-weight: 600;
  margin-bottom: 1rem;
}

.form-grid {
  display: flex;
  flex-direction: column;
  gap: 0.85rem;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
  font-size: 0.82rem;
  font-weight: 700;
  color: var(--text-dark, #18221e);
}

.input {
  padding: 0.62rem 0.8rem;
  border: 1px solid transparent;
  border-radius: 12px;
  background-color: var(--surface-mint, #eef5f1);
  font-size: 0.9rem;
  color: var(--text-dark, #18221e);
  width: 100%;
  outline: none;
}

.input:focus {
  border-color: var(--brand-green, #0e6f4e);
  background-color: #ffffff;
}

.coord-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.6rem;
}

.chip-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 0.45rem;
}

.sport-chip {
  padding: 0.45rem 0.85rem;
  border-radius: 999px;
  border: 1px solid var(--border-soft, #e2ebe6);
  background-color: var(--surface-white, #ffffff);
  color: var(--text-dark, #18221e);
  font-size: 0.82rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.15s ease;
}

.sport-chip.active {
  background-color: var(--brand-green, #0e6f4e);
  border-color: var(--brand-green, #0e6f4e);
  color: #ffffff;
}

.warn-small {
  margin: 0;
  font-size: 0.8rem;
  color: #92400e;
  background-color: #fef3c7;
  padding: 0.55rem 0.7rem;
  border-radius: 10px;
}

.toggle-cards {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.6rem;
}

.toggle-card {
  display: flex;
  flex-direction: column;
  gap: 0.15rem;
  padding: 0.65rem 0.8rem;
  border-radius: 14px;
  border: 1px solid var(--border-soft, #e2ebe6);
  background-color: #f8fbf9;
  cursor: pointer;
  transition: all 0.15s ease;
}

.toggle-card.active {
  background-color: var(--surface-mint, #eef5f1);
  border-color: var(--brand-green, #0e6f4e);
}

.toggle-title {
  font-size: 0.84rem;
  font-weight: 700;
  color: var(--text-dark, #18221e);
}

.toggle-state {
  font-size: 0.75rem;
  color: var(--brand-green, #0e6f4e);
  font-weight: 600;
}

.submit-btn {
  margin-top: 0.35rem;
  padding: 0.85rem 1.1rem;
  border: none;
  border-radius: 14px;
  background-color: var(--brand-green, #0e6f4e);
  color: #ffffff;
  font-size: 0.92rem;
  font-weight: 700;
  cursor: pointer;
}

.submit-btn:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

@media (max-width: 768px) {
  .sheet-panel {
    position: absolute;
    inset: 0;
    width: 100%;
    border-left: none;
    border-radius: 20px 20px 0 0;
  }
}
</style>
