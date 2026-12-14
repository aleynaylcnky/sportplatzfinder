<script setup>
import { ref, watch } from 'vue';
import keycloak from '../keycloak';
import { erstelleSportplatz } from '../services/sportplatzApi';

const props = defineProps({
  sportarten: { type: Array, required: true },
  breitengrad: { type: Number, required: true },
  laengengrad: { type: Number, required: true },
});

const emit = defineEmits(['eingereicht', 'fehler', 'koordinatenGeaendert']);

const sendet = ref(false);
const formular = ref({
  name: '',
  beschreibung: '',
  breitengrad: props.breitengrad,
  laengengrad: props.laengengrad,
  untergrund: '',
  beleuchtung: false,
  anzahlKoerbe: '',
  kostenlos: true,
  sportartIds: [],
});

// Übernimmt neue Koordinaten, wenn der Nutzer auf die Karte klickt
watch(
  () => [props.breitengrad, props.laengengrad],
  ([neuLat, neuLng]) => {
    formular.value.breitengrad = neuLat;
    formular.value.laengengrad = neuLng;
  }
);

// Meldet manuelle Änderungen in den Koordinatenfeldern an die Karte zurück
const koordinatenAktualisieren = () => {
  emit('koordinatenGeaendert', {
    breitengrad: Number(formular.value.breitengrad),
    laengengrad: Number(formular.value.laengengrad),
  });
};

// Validiert das Formular und sendet den neuen Sportplatz ans Backend
const absenden = async () => {
  if (!keycloak.authenticated) {
    emit('fehler', 'Bitte logge dich zuerst ein, um einen Sportplatz einzureichen.');
    return;
  }

  if (formular.value.sportartIds.length === 0) {
    emit('fehler', 'Bitte wähle mindestens eine Sportart aus.');
    return;
  }

  sendet.value = true;
  try {
    const payload = {
      name: formular.value.name.trim(),
      beschreibung: formular.value.beschreibung.trim() || null,
      breitengrad: Number(formular.value.breitengrad),
      laengengrad: Number(formular.value.laengengrad),
      untergrund: formular.value.untergrund.trim() || null,
      beleuchtung: formular.value.beleuchtung,
      anzahlKoerbe:
        formular.value.anzahlKoerbe !== '' && formular.value.anzahlKoerbe !== null
          ? Number(formular.value.anzahlKoerbe)
          : null,
      kostenlos: formular.value.kostenlos,
      sportartIds: formular.value.sportartIds,
    };

    await erstelleSportplatz(payload);

    // Formular zurücksetzen und Erfolg an Elternkomponente melden
    formular.value.name = '';
    formular.value.beschreibung = '';
    formular.value.untergrund = '';
    formular.value.anzahlKoerbe = '';
    formular.value.sportartIds = [];

    emit(
      'eingereicht',
      'Sportplatz eingereicht! Er hat den Status PENDING und erscheint auf der Karte, sobald ein Admin ihn freigibt.'
    );
  } catch (err) {
    emit('fehler', `Speichern fehlgeschlagen: ${err.message}`);
  } finally {
    sendet.value = false;
  }
};
</script>

<template>
  <aside class="side-panel">
    <h2>Neuen Sportplatz eintragen</h2>
    <p class="hint">Tipp: Klicke einfach auf die Karte, um den Standort zu setzen.</p>

    <form @submit.prevent="absenden" class="form-grid">
      <label>
        Name *
        <input v-model="formular.name" type="text" required maxlength="150" class="input" />
      </label>

      <label>
        Beschreibung
        <textarea v-model="formular.beschreibung" rows="2" class="input"></textarea>
      </label>

      <div class="coord-row">
        <label>
          Breitengrad *
          <input
            v-model.number="formular.breitengrad"
            type="number"
            step="any"
            required
            class="input"
            @input="koordinatenAktualisieren"
          />
        </label>
        <label>
          Längengrad *
          <input
            v-model.number="formular.laengengrad"
            type="number"
            step="any"
            required
            class="input"
            @input="koordinatenAktualisieren"
          />
        </label>
      </div>

      <div class="sportarten-box">
        <span class="field-title">Sportarten *</span>
        <p v-if="sportarten.length === 0" class="warn-small">
          Hinweis: In der Datenbank sind noch keine Sportarten hinterlegt.
        </p>
        <div v-else class="sportarten-list">
          <label v-for="s in sportarten" :key="s.id" class="checkbox-label">
            <input type="checkbox" :value="s.id" v-model="formular.sportartIds" />
            {{ s.bezeichnung || s.name }}
          </label>
        </div>
      </div>

      <label>
        Untergrund
        <input
          v-model="formular.untergrund"
          type="text"
          placeholder="z. B. Tartan, Rasen, Asphalt"
          maxlength="100"
          class="input"
        />
      </label>

      <label>
        Anzahl Körbe (optional)
        <input v-model="formular.anzahlKoerbe" type="number" min="0" class="input" />
      </label>

      <div class="toggle-row">
        <label class="checkbox-label">
          <input type="checkbox" v-model="formular.beleuchtung" />
          Beleuchtung vorhanden
        </label>
        <label class="checkbox-label">
          <input type="checkbox" v-model="formular.kostenlos" />
          Kostenlos nutzbar
        </label>
      </div>

      <button type="submit" :disabled="sendet" class="btn btn-success submit-btn">
        {{ sendet ? 'Wird gespeichert...' : 'Sportplatz einreichen' }}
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

.sportarten-box {
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
}

.field-title {
  font-size: 0.85rem;
  font-weight: 600;
  color: #334155;
}

.sportarten-list {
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