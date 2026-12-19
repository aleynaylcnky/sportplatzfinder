<script setup>
import { ref, watch } from 'vue';
import keycloak from '../keycloak';
import { createSportsFacility, uploadPhoto } from '../services/sportsFacilityApi';

const MAX_PHOTO_SIZE_BYTES = 5 * 1024 * 1024; // 5 MB
const ALLOWED_PHOTO_TYPES = ['image/jpeg', 'image/png', 'image/webp'];

const props = defineProps({
  sports: { type: Array, required: true },
  latitude: { type: Number, required: true },
  longitude: { type: Number, required: true },
});

const emit = defineEmits(['submitted', 'error', 'coordinates-changed']);

const isSubmitting = ref(false);
const selectedFiles = ref([]);
const fileInput = ref(null);
const localError = ref('');

const form = ref({
  name: '',
  description: '',
  latitude: props.latitude,
  longitude: props.longitude,
  surface: '',
  lighting: false,
  hoopCount: '',
  goalCount: '',
  pitchCount: '',
  isFree: true,
  sportIds: [],
});

// Updates coordinates when the user clicks on the map
watch(
  () => [props.latitude, props.longitude],
  ([newLat, newLng]) => {
    form.value.latitude = newLat;
    form.value.longitude = newLng;
  }
);

// Reports manual edits in the coordinate inputs back to the map
const updateCoordinates = () => {
  emit('coordinates-changed', {
    latitude: Number(form.value.latitude),
    longitude: Number(form.value.longitude),
  });
};

const toOptionalNumber = (value) =>
  value !== '' && value !== null && value !== undefined ? Number(value) : null;

// Validates selected photos client-side before upload
const handleFileChange = (event) => {
  localError.value = '';
  const files = Array.from(event.target.files || []);
  const validFiles = [];
  const rejected = [];

  for (const file of files) {
    if (!ALLOWED_PHOTO_TYPES.includes(file.type)) {
      rejected.push(`${file.name} (nur JPG, PNG oder WebP)`);
    } else if (file.size > MAX_PHOTO_SIZE_BYTES) {
      rejected.push(`${file.name} (max. 5 MB)`);
    } else {
      validFiles.push(file);
    }
  }

  selectedFiles.value = validFiles;
  if (rejected.length > 0) {
    localError.value = `Übersprungene Dateien: ${rejected.join(', ')}`;
  }
};

const removeFile = (index) => {
  selectedFiles.value.splice(index, 1);
  if (selectedFiles.value.length === 0 && fileInput.value) {
    fileInput.value.value = '';
  }
};

const resetForm = () => {
  form.value.name = '';
  form.value.description = '';
  form.value.surface = '';
  form.value.lighting = false;
  form.value.hoopCount = '';
  form.value.goalCount = '';
  form.value.pitchCount = '';
  form.value.isFree = true;
  form.value.sportIds = [];
  selectedFiles.value = [];
  localError.value = '';
  if (fileInput.value) {
    fileInput.value.value = '';
  }
};

// Validates the form, creates the facility, and uploads optional photos
const submitForm = async () => {
  localError.value = '';
  if (!keycloak.authenticated) {
    emit('error', 'Bitte logge dich zuerst ein, um einen Sportplatz einzureichen.');
    return;
  }

  if (form.value.sportIds.length === 0) {
    emit('error', 'Bitte wähle mindestens eine Sportart aus.');
    return;
  }

  isSubmitting.value = true;
  try {
    const payload = {
      name: form.value.name.trim(),
      description: form.value.description.trim() || null,
      latitude: Number(form.value.latitude),
      longitude: Number(form.value.longitude),
      surface: form.value.surface.trim() || null,
      lighting: form.value.lighting,
      hoopCount: toOptionalNumber(form.value.hoopCount),
      goalCount: toOptionalNumber(form.value.goalCount),
      pitchCount: toOptionalNumber(form.value.pitchCount),
      isFree: form.value.isFree,
      sportIds: form.value.sportIds,
    };

    const created = await createSportsFacility(payload);

    // Upload selected photos sequentially while the facility is still PENDING (owner is permitted)
    let uploadedCount = 0;
    const failedUploads = [];
    if (created?.id && selectedFiles.value.length > 0) {
      for (const file of selectedFiles.value) {
        try {
          await uploadPhoto(created.id, file);
          uploadedCount++;
        } catch (uploadErr) {
          failedUploads.push(`${file.name}: ${uploadErr.message}`);
        }
      }
    }

    resetForm();

    let message =
      'Sportplatz eingereicht! Er hat den Status PENDING und erscheint auf der Karte, sobald ein Admin ihn freigibt.';
    if (uploadedCount > 0) {
      message += ` (${uploadedCount} Foto(s) hochgeladen.)`;
    }
    if (failedUploads.length > 0) {
      message += ` Hinweis – fehlgeschlagene Uploads: ${failedUploads.join('; ')}`;
    }

    emit('submitted', message);
  } catch (err) {
    emit('error', `Speichern fehlgeschlagen: ${err.message}`);
  } finally {
    isSubmitting.value = false;
  }
};
</script>

<template>
  <aside class="side-panel">
    <h2>Neuen Sportplatz eintragen</h2>
    <p class="hint">Tipp: Klicke einfach auf die Karte, um den Standort zu setzen.</p>

    <form @submit.prevent="submitForm" class="form-grid">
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

      <div class="sports-box">
        <span class="field-title">Sportarten *</span>
        <p v-if="sports.length === 0" class="warn-small">
          Hinweis: In der Datenbank sind noch keine Sportarten hinterlegt.
        </p>
        <div v-else class="sports-list">
          <label v-for="s in sports" :key="s.id" class="checkbox-label">
            <input type="checkbox" :value="s.id" v-model="form.sportIds" />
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

      <div class="counts-row">
        <label>
          Körbe
          <input v-model="form.hoopCount" type="number" min="0" class="input" placeholder="0" />
        </label>
        <label>
          Tore
          <input v-model="form.goalCount" type="number" min="0" class="input" placeholder="0" />
        </label>
        <label>
          Spielfelder
          <input v-model="form.pitchCount" type="number" min="0" class="input" placeholder="0" />
        </label>
      </div>

      <div class="toggle-row">
        <label class="checkbox-label">
          <input type="checkbox" v-model="form.lighting" />
          Beleuchtung vorhanden
        </label>
        <label class="checkbox-label">
          <input type="checkbox" v-model="form.isFree" />
          Kostenlos nutzbar
        </label>
      </div>

      <label>
        Fotos (optional, JPG/PNG/WebP, max. 5 MB pro Bild)
        <input
          ref="fileInput"
          type="file"
          accept="image/jpeg,image/png,image/webp"
          multiple
          class="input file-input"
          @change="handleFileChange"
        />
      </label>

      <p v-if="localError" class="warn-small">{{ localError }}</p>

      <ul v-if="selectedFiles.length > 0" class="file-list">
        <li v-for="(file, index) in selectedFiles" :key="`${file.name}-${index}`">
          <span class="file-name">{{ file.name }}</span>
          <button type="button" class="remove-file-btn" @click="removeFile(index)">✕</button>
        </li>
      </ul>

      <button type="submit" :disabled="isSubmitting" class="btn btn-success submit-btn">
        {{ isSubmitting ? 'Wird gespeichert...' : 'Sportplatz einreichen' }}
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
  box-sizing: border-box;
}

.file-input {
  padding: 0.3rem;
  font-size: 0.82rem;
}

.coord-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.5rem;
}

.counts-row {
  display: grid;
  grid-template-columns: 1fr 1fr 1fr;
  gap: 0.5rem;
}

.sports-box {
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
}

.field-title {
  font-size: 0.85rem;
  font-weight: 600;
  color: #334155;
}

.sports-list {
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

.file-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 0.3rem;
}

.file-list li {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 0.5rem;
  background-color: #f1f5f9;
  padding: 0.3rem 0.5rem;
  border-radius: 5px;
  font-size: 0.8rem;
}

.file-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.remove-file-btn {
  border: none;
  background: transparent;
  color: #dc2626;
  cursor: pointer;
  font-weight: 700;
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

.btn-success:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}
</style>
