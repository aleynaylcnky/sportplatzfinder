<script setup>
import { onMounted, ref } from 'vue';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import markerIcon2x from 'leaflet/dist/images/marker-icon-2x.png';
import markerIcon from 'leaflet/dist/images/marker-icon.png';
import markerShadow from 'leaflet/dist/images/marker-shadow.png';
import keycloak from '../keycloak';
import { loadSportTypes, loadSportFacilities } from '../services/sportFacilityApi';
import FilterBar from './FilterBar.vue';
import SportFacilityForm from './SportFacilityForm.vue';

// Standard-Marker-Icons von Leaflet für den Vite-Bundler registrieren
delete L.Icon.Default.prototype._getIconUrl;
L.Icon.Default.mergeOptions({
  iconRetinaUrl: markerIcon2x,
  iconUrl: markerIcon,
  shadowUrl: markerShadow,
});

// UI- und Anwendungszustände
const mapContainer = ref(null);
const availableSportTypes = ref([]);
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
    updateMarkers(data);

    statusMessage.value =
      data.length === 0
        ? 'Keine freigegebenen (APPROVED) Sportplätze gefunden.'
        : `${data.length} Sportplatz/Sportplätze gefunden.`;
  } catch (err) {
    statusMessage.value = '';
    errorMessage.value = err.message;
  }
};

/**
 * Zeichnet oder aktualisiert den blauen Suchradius auf der Karte.
 */
const drawRadius = (center, radiusMeters) => {
  if (radiusCircle) radiusCircle.remove();
  radiusCircle = L.circle(center, {
    radius: radiusMeters,
    color: '#2563eb',
    fillColor: '#3b82f6',
    fillOpacity: 0.1,
    weight: 2,
  }).addTo(map);
};

/**
 * Erneuert alle Sportplatz-Marker samt Info-Popup auf der Karte.
 */
const updateMarkers = (list) => {
  if (!markerLayer) return;
  markerLayer.clearLayers();

  list.forEach((facility) => {
    const sportTypesText = facility.sportTypes?.length ? facility.sportTypes.join(', ') : 'Keine Angabe';
    const popupHtml = `
      <div style="min-width: 190px;">
        <h3 style="margin: 0 0 6px 0; font-size: 1rem;">${facility.name}</h3>
        <p style="margin: 0 0 6px 0; color: #334155;"><strong>Sportarten:</strong> ${sportTypesText}</p>
        ${facility.description ? `<p style="margin: 0 0 6px 0;">${facility.description}</p>` : ''}
        <ul style="margin: 0; padding-left: 16px; font-size: 0.85rem; color: #475569;">
          ${facility.surface ? `<li>Untergrund: ${facility.surface}</li>` : ''}
          ${facility.lighting !== null ? `<li>Beleuchtung: ${facility.lighting ? 'Ja' : 'Nein'}</li>` : ''}
          ${facility.numberOfHoops !== null ? `<li>Körbe: ${facility.numberOfHoops}</li>` : ''}
          ${facility.freeOfCharge !== null ? `<li>Kostenlos: ${facility.freeOfCharge ? 'Ja' : 'Nein'}</li>` : ''}
        </ul>
      </div>
    `;

    L.marker([facility.latitude, facility.longitude])
      .bindPopup(popupHtml)
      .addTo(markerLayer);
  });
};

/**
 * Öffnet oder schließt das Eingabeformular und verwaltet den grünen Vorschau-Marker.
 */
const toggleForm = () => {
  formOpen.value = !formOpen.value;
  errorMessage.value = '';
  successMessage.value = '';

  if (formOpen.value && map) {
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
      color: '#059669',
      fillColor: '#10b981',
      fillOpacity: 0.85,
      weight: 2,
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

// Reagiert auf erfolgreiches Einreichen im Kind-Formular
const handleFormSubmitted = (message) => {
  errorMessage.value = '';
  successMessage.value = message;
  formOpen.value = false;
  removePreviewMarker();
};

/**
 * Initialisiert die Leaflet-Karte in Esslingen und lädt Initialdaten.
 */
onMounted(async () => {
  map = L.map(mapContainer.value).setView([48.7426, 9.3201], 13);

  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution: '&copy; OpenStreetMap-Mitwirkende',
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

    <div class="status-bar">
      <span v-if="errorMessage" class="error-text">{{ errorMessage }}</span>
      <span v-else-if="successMessage" class="success-text">{{ successMessage }}</span>
      <span v-else class="info-text">{{ statusMessage }}</span>
    </div>

    <div class="main-area">
      <div ref="mapContainer" class="map-container"></div>

      <SportFacilityForm
        v-if="formOpen"
        :sport-types="availableSportTypes"
        :latitude="selectedCoordinates.latitude"
        :longitude="selectedCoordinates.longitude"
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
  display: flex;
  flex-direction: column;
  height: 100%;
}

.status-bar {
  padding: 0.4rem 1.5rem;
  background-color: #f1f5f9;
  border-bottom: 1px solid #cbd5e1;
  font-size: 0.88rem;
}

.info-text {
  color: #334155;
}

.error-text {
  color: #dc2626;
  font-weight: 600;
}

.success-text {
  color: #059669;
  font-weight: 600;
}

.main-area {
  flex: 1;
  display: flex;
  position: relative;
  overflow: hidden;
}

.map-container {
  flex: 1;
  min-height: 450px;
}
</style>