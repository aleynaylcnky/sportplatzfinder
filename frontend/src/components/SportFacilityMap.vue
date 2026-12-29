<script setup>
import { onMounted, ref } from 'vue';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import keycloak from '../keycloak';
import { loadSportTypes, loadSportFacilities } from '../services/sportFacilityApi';
import FilterBar from './FilterBar.vue';
import SportFacilityForm from './SportFacilityForm.vue';

// UI- und Anwendungszustände
const mapContainer = ref(null);
const availableSportTypes = ref([]);
const facilities = ref([]);
const selectedFacility = ref(null);
const viewMode = ref('map'); // 'map' | 'list'
const statusMessage = ref('Lade Sportplätze...');
const errorMessage = ref('');
const successMessage = ref('');
const formOpen = ref(false);
const selectedCoordinates = ref({ latitude: 48.7426, longitude: 9.3201 });

// Nicht-reaktive Leaflet-Instanzen
let map = null;
let markerLayer = null;
let radiusCircle = null;
let previewMarker = null;

/**
 * Erstellt ein modernes, rundes Marker-Icon im Mockup-Stil.
 */
const createFacilityIcon = (facility, isSelected = false) => {
  const sport = (facility.sportTypes?.[0] || '').toLowerCase();
  let symbol = '●';
  if (sport.includes('basket')) symbol = '🏀';
  else if (sport.includes('fuß') || sport.includes('fuss') || sport.includes('soccer')) symbol = '⚽';
  else if (sport.includes('fit') || sport.includes('calisthenics')) symbol = '💪';
  else if (sport.includes('tischtennis') || sport.includes('ping')) symbol = '🏓';

  return L.divIcon({
    className: 'custom-facility-marker-wrapper',
    html: `
      <div class="marker-wrap ${isSelected ? 'is-selected' : ''}">
        ${isSelected ? `<div class="marker-label">${facility.name}</div>` : ''}
        <div class="marker-pin">
          <span class="marker-symbol">${symbol}</span>
        </div>
      </div>
    `,
    iconSize: [42, 42],
    iconAnchor: [21, 38],
  });
};

/**
 * Lädt Sportplätze über den API-Service und aktualisiert Marker sowie Suchkreis.
 */
const refreshSportFacilities = async (filter = {}) => {
  errorMessage.value = '';
  statusMessage.value = 'Lade Sportplätze...';

  try {
    const requestParams = {
      name: filter.name || '',
      sportType: filter.sportType || '',
    };

    // Umkreissuche nutzt die aktuelle Kartenmitte (Umrechnung km -> Meter)
    if (filter.radiusActive && map) {
      const center = map.getCenter();
      const radiusMeters = filter.radiusKm * 1000;
      requestParams.latitude = center.lat;
      requestParams.longitude = center.lng;
      requestParams.radius = radiusMeters;
      drawRadius(center, radiusMeters);
    } else if (radiusCircle) {
      radiusCircle.remove();
      radiusCircle = null;
    }

    const data = await loadSportFacilities(requestParams);
    facilities.value = data;

    // Ersten Platz als Vorschau auswählen, wenn aktuell keiner gewählt ist
    if (data.length > 0 && !selectedFacility.value) {
      selectedFacility.value = data[0];
    } else if (data.length === 0) {
      selectedFacility.value = null;
    }

    updateMarkers(data);

    statusMessage.value =
      data.length === 0
        ? 'Keine Plätze gefunden'
        : `${data.length} ${data.length === 1 ? 'Platz' : 'Plätze'} gefunden`;
  } catch (err) {
    statusMessage.value = '';
    errorMessage.value = err.message;
  }
};

/**
 * Zeichnet oder aktualisiert den Suchradius auf der Karte.
 */
const drawRadius = (center, radiusMeters) => {
  if (radiusCircle) radiusCircle.remove();
  radiusCircle = L.circle(center, {
    radius: radiusMeters,
    color: '#0e6f4e',
    fillColor: '#0e6f4e',
    fillOpacity: 0.1,
    weight: 2,
  }).addTo(map);
};

/**
 * Erneuert alle Sportplatz-Marker auf der Karte.
 */
const updateMarkers = (list) => {
  if (!markerLayer) return;
  markerLayer.clearLayers();

  list.forEach((facility) => {
    const isSelected = selectedFacility.value?.id === facility.id;
    const marker = L.marker([facility.latitude, facility.longitude], {
      icon: createFacilityIcon(facility, isSelected),
    });

    marker.on('click', () => {
      selectedFacility.value = facility;
      updateMarkers(facilities.value);
      map?.panTo([facility.latitude, facility.longitude], { animate: true });
    });

    marker.addTo(markerLayer);
  });
};

const selectFacilityFromList = (facility) => {
  selectedFacility.value = facility;
  viewMode.value = 'map';
  updateMarkers(facilities.value);
  setTimeout(() => {
    map?.invalidateSize();
    map?.setView([facility.latitude, facility.longitude], 15, { animate: true });
  }, 50);
};

const locateUser = () => {
  if (!navigator.geolocation || !map) return;
  navigator.geolocation.getCurrentPosition(
    (pos) => {
      map.setView([pos.coords.latitude, pos.coords.longitude], 14, { animate: true });
    },
    () => {
      errorMessage.value = 'Standort konnte nicht ermittelt werden.';
    }
  );
};

/**
 * Öffnet oder schließt das Eingabeformular und verwaltet den Vorschau-Marker.
 */
const toggleForm = () => {
  formOpen.value = !formOpen.value;
  errorMessage.value = '';
  successMessage.value = '';

  if (formOpen.value && map) {
    viewMode.value = 'map';
    const center = map.getCenter();
    setPreviewMarker(Number(center.lat.toFixed(6)), Number(center.lng.toFixed(6)));
  } else {
    removePreviewMarker();
  }
};

const setPreviewMarker = (lat, lng) => {
  if (!map || Number.isNaN(lat) || Number.isNaN(lng)) return;
  selectedCoordinates.value = { latitude: lat, longitude: lng };

  if (previewMarker) {
    previewMarker.setLatLng([lat, lng]);
  } else {
    previewMarker = L.circleMarker([lat, lng], {
      radius: 9,
      color: '#0e6f4e',
      fillColor: '#ddf27a',
      fillOpacity: 0.95,
      weight: 3,
    })
      .bindTooltip('Neuer Standort (Klick auf Karte zum Verschieben)', { permanent: false })
      .addTo(map);
  }
};

const removePreviewMarker = () => {
  if (previewMarker) {
    previewMarker.remove();
    previewMarker = null;
  }
};

const handleFormSubmitted = (message) => {
  errorMessage.value = '';
  successMessage.value = message;
  formOpen.value = false;
  removePreviewMarker();
  refreshSportFacilities();
};

const toggleViewMode = () => {
  viewMode.value = viewMode.value === 'map' ? 'list' : 'map';
  if (viewMode.value === 'map') {
    setTimeout(() => map?.invalidateSize(), 50);
  }
};

onMounted(async () => {
  map = L.map(mapContainer.value, { zoomControl: false }).setView([48.7426, 9.3201], 13);

  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution: '&copy; OpenStreetMap',
  }).addTo(map);

  markerLayer = L.layerGroup().addTo(map);

  map.on('click', (e) => {
    if (formOpen.value) {
      setPreviewMarker(Number(e.latlng.lat.toFixed(6)), Number(e.latlng.lng.toFixed(6)));
    }
  });

  try {
    availableSportTypes.value = await loadSportTypes();
  } catch (err) {
    console.error(err);
  }

  refreshSportFacilities();
});
</script>

<template>
  <div class="map-wrapper">
    <FilterBar
      :sport-types="availableSportTypes"
      :is-authenticated="Boolean(keycloak.authenticated)"
      :form-open="formOpen"
      @search="refreshSportFacilities"
      @toggle-form="toggleForm"
    />

    <!-- Fehler- oder Erfolgs-Toast -->
    <div v-if="errorMessage || successMessage" class="feedback-banner" :class="errorMessage ? 'is-error' : 'is-success'">
      {{ errorMessage || successMessage }}
    </div>

    <div class="main-area">
      <!-- KARTENANSICHT -->
      <div v-show="viewMode === 'map'" class="map-stage">
        <div ref="mapContainer" class="map-container"></div>

        <!-- Schwebende Zähler-Pill oben links -->
        <div class="floating-count-pill">
          <strong>{{ facilities.length }}</strong>
          {{ facilities.length === 1 ? 'Platz' : 'Plätze' }} in der Umgebung
        </div>

        <!-- GPS-Standort-Button rechts -->
        <button
          type="button"
          class="floating-gps-btn"
          @click="locateUser"
          aria-label="Auf meinen Standort zentrieren"
          title="Mein Standort"
        >
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <circle cx="12" cy="12" r="4" />
            <line x1="12" y1="2" x2="12" y2="6" />
            <line x1="12" y1="18" x2="12" y2="22" />
            <line x1="2" y1="12" x2="6" y2="12" />
            <line x1="18" y1="12" x2="22" y2="12" />
          </svg>
        </button>

        <!-- Untere Overlays: Liste-Toggle + Vorschau-Card -->
        <div class="map-bottom-overlay" v-if="!formOpen">
          <button type="button" class="toggle-view-pill" @click="toggleViewMode">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <line x1="8" y1="6" x2="21" y2="6" />
              <line x1="8" y1="12" x2="21" y2="12" />
              <line x1="8" y1="18" x2="21" y2="18" />
              <line x1="3" y1="6" x2="3.01" y2="6" />
              <line x1="3" y1="12" x2="3.01" y2="12" />
              <line x1="3" y1="18" x2="3.01" y2="18" />
            </svg>
            Liste anzeigen
          </button>

          <div v-if="selectedFacility" class="preview-card">
            <div class="preview-thumb">
              <img
                v-if="selectedFacility.photoUrl"
                :src="selectedFacility.photoUrl"
                :alt="selectedFacility.name"
              />
              <div v-else class="thumb-placeholder">🏟️</div>
            </div>

            <div class="preview-body">
              <span class="sport-kicker">
                {{ selectedFacility.sportTypes?.join(' · ') || 'SPORTPLATZ' }}
              </span>
              <h3 class="preview-title">{{ selectedFacility.name }}</h3>
              <p class="preview-meta">
                {{ selectedFacility.description || 'Öffentlicher Sportplatz' }}
              </p>
              <div class="preview-status">
                <span v-if="selectedFacility.freeOfCharge !== false" class="status-ok">
                  ✓ Kostenlos &amp; frei zugänglich
                </span>
                <span v-if="selectedFacility.surface" class="status-dot">
                  · {{ selectedFacility.surface }}
                </span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- LISTENANSICHT -->
      <div v-show="viewMode === 'list'" class="list-stage">
        <div class="list-header">
          <h2>{{ statusMessage }}</h2>
          <button type="button" class="link-to-map" @click="toggleViewMode">
            Zur Karte
          </button>
        </div>

        <div v-if="facilities.length === 0" class="empty-state">
          Keine Sportplätze für diesen Filter gefunden.
        </div>

        <div class="facility-list">
          <article
            v-for="facility in facilities"
            :key="facility.id"
            class="list-card"
            @click="selectFacilityFromList(facility)"
          >
            <div class="list-thumb">
              <img
                v-if="facility.photoUrl"
                :src="facility.photoUrl"
                :alt="facility.name"
              />
              <div v-else class="thumb-placeholder">🏟️</div>
            </div>

            <div class="list-card-body">
              <span class="sport-kicker">
                {{ facility.sportTypes?.join(' · ') || 'SPORTPLATZ' }}
              </span>
              <h3 class="list-card-title">{{ facility.name }}</h3>
              <p class="list-card-desc">
                {{ facility.description || 'Öffentlicher Platz in der Umgebung' }}
              </p>

              <div class="tag-row">
                <span v-if="facility.surface" class="tag-chip">{{ facility.surface }}</span>
                <span v-if="facility.numberOfHoops" class="tag-chip">{{ facility.numberOfHoops }} Körbe</span>
                <span v-if="facility.freeOfCharge !== false" class="tag-chip">Kostenlos</span>
                <span v-if="facility.lighting" class="tag-chip">Beleuchtung</span>
              </div>
            </div>
          </article>
        </div>
      </div>

      <!-- EINGABEFORMULAR -->
      <SportFacilityForm
        v-if="formOpen"
        :sport-types="availableSportTypes"
        :latitude="selectedCoordinates.latitude"
        :longitude="selectedCoordinates.longitude"
        @close="toggleForm"
        @coordinates-changed="({ latitude, longitude }) => setPreviewMarker(latitude, longitude)"
        @submitted="handleFormSubmitted"
        @error="(msg) => (errorMessage = msg)"
      />
    </div>
  </div>
</template>

<style scoped>
.map-wrapper {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  height: 100%;
}

.feedback-banner {
  padding: 0.45rem 1.15rem;
  font-size: 0.85rem;
  font-weight: 600;
}

.feedback-banner.is-error {
  background-color: #fef2f2;
  color: #b91c1c;
}

.feedback-banner.is-success {
  background-color: #ecfdf5;
  color: #0e6f4e;
}

.main-area {
  flex: 1;
  min-height: 0;
  display: flex;
  position: relative;
  overflow: hidden;
}

/* KARTENBEREICH */
.map-stage {
  flex: 1;
  position: relative;
  display: flex;
}

.map-container {
  flex: 1;
  width: 100%;
  height: 100%;
  z-index: 1;
}

.floating-count-pill {
  position: absolute;
  top: 0.85rem;
  left: 1rem;
  z-index: 500;
  background: var(--surface-white, #ffffff);
  color: var(--text-dark, #18221e);
  padding: 0.48rem 0.9rem;
  border-radius: 999px;
  font-size: 0.82rem;
  box-shadow: var(--shadow-pill, 0 4px 12px rgba(20, 36, 30, 0.1));
}

.floating-gps-btn {
  position: absolute;
  right: 1rem;
  bottom: 9.2rem;
  z-index: 500;
  width: 44px;
  height: 44px;
  border-radius: 999px;
  border: none;
  background: var(--surface-white, #ffffff);
  color: var(--text-dark, #18221e);
  box-shadow: var(--shadow-pill, 0 4px 12px rgba(20, 36, 30, 0.12));
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

.floating-gps-btn svg {
  width: 20px;
  height: 20px;
}

.map-bottom-overlay {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0.85rem;
  z-index: 500;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.65rem;
  padding: 0 1rem;
  pointer-events: none;
}

.toggle-view-pill {
  pointer-events: auto;
  display: inline-flex;
  align-items: center;
  gap: 0.45rem;
  padding: 0.58rem 1.15rem;
  border: none;
  border-radius: 999px;
  background-color: var(--brand-dark, #14241e);
  color: #ffffff;
  font-size: 0.85rem;
  font-weight: 700;
  box-shadow: 0 6px 18px rgba(20, 36, 30, 0.25);
  cursor: pointer;
}

.toggle-view-pill svg {
  width: 16px;
  height: 16px;
}

.preview-card {
  pointer-events: auto;
  width: 100%;
  max-width: 520px;
  display: flex;
  gap: 0.85rem;
  padding: 0.75rem;
  background: var(--surface-white, #ffffff);
  border-radius: 18px;
  box-shadow: var(--shadow-card, 0 8px 24px rgba(20, 36, 30, 0.12));
}

.preview-thumb,
.list-thumb {
  width: 82px;
  height: 82px;
  border-radius: 12px;
  overflow: hidden;
  background-color: var(--surface-mint, #eef5f1);
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}

.preview-thumb img,
.list-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.thumb-placeholder {
  font-size: 1.7rem;
}

.preview-body,
.list-card-body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 0.18rem;
}

.sport-kicker {
  font-size: 0.68rem;
  font-weight: 800;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: var(--brand-green, #0e6f4e);
}

.preview-title,
.list-card-title {
  margin: 0;
  font-size: 1.02rem;
  font-weight: 800;
  color: var(--text-dark, #18221e);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.preview-meta,
.list-card-desc {
  margin: 0;
  font-size: 0.8rem;
  color: var(--text-muted, #5f6f68);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.preview-status {
  margin-top: 0.2rem;
  font-size: 0.76rem;
  color: var(--text-muted, #5f6f68);
}

.status-ok {
  color: var(--brand-green, #0e6f4e);
  font-weight: 700;
}

/* LISTENANSICHT */
.list-stage {
  flex: 1;
  overflow-y: auto;
  padding: 1rem 1.15rem 1.5rem;
  background-color: #f8fbf9;
}

.list-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.9rem;
}

.list-header h2 {
  margin: 0;
  font-size: 1rem;
  font-weight: 800;
  color: var(--text-dark, #18221e);
}

.link-to-map {
  border: none;
  background: none;
  color: var(--brand-green, #0e6f4e);
  font-weight: 700;
  font-size: 0.88rem;
  cursor: pointer;
}

.empty-state {
  padding: 2rem 1rem;
  text-align: center;
  color: var(--text-muted, #5f6f68);
  font-size: 0.92rem;
}

.facility-list {
  display: flex;
  flex-direction: column;
  gap: 0.85rem;
}

.list-card {
  display: flex;
  gap: 0.85rem;
  padding: 0.85rem;
  background-color: var(--surface-white, #ffffff);
  border: 1px solid var(--border-soft, #e2ebe6);
  border-radius: 18px;
  box-shadow: 0 2px 10px rgba(20, 36, 30, 0.04);
  cursor: pointer;
}

.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 0.35rem;
  margin-top: 0.35rem;
}

.tag-chip {
  padding: 0.22rem 0.6rem;
  border-radius: 999px;
  background-color: var(--surface-mint, #eef5f1);
  color: var(--brand-green, #0e6f4e);
  font-size: 0.72rem;
  font-weight: 700;
}
</style>

<style>
/* Globale Styles für die Leaflet divIcon-Marker */
.custom-facility-marker-wrapper {
  background: transparent;
  border: none;
}

.marker-wrap {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.marker-label {
  position: absolute;
  bottom: 44px;
  white-space: nowrap;
  background: #ffffff;
  color: #18221e;
  font-size: 0.74rem;
  font-weight: 800;
  padding: 0.24rem 0.6rem;
  border-radius: 999px;
  box-shadow: 0 4px 12px rgba(20, 36, 30, 0.16);
}

.marker-pin {
  width: 36px;
  height: 36px;
  border-radius: 50% 50% 50% 6px;
  transform: rotate(-45deg);
  background: #ffffff;
  border: 2.5px solid #0e6f4e;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 10px rgba(20, 36, 30, 0.18);
}

.marker-wrap.is-selected .marker-pin {
  background: #0e6f4e;
  border-color: #ffffff;
  transform: rotate(-45deg) scale(1.1);
}

.marker-symbol {
  transform: rotate(45deg);
  font-size: 0.95rem;
  line-height: 1;
}
</style>
