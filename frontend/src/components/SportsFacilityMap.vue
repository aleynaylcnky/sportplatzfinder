<script setup>
import { onMounted, ref } from 'vue';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import markerIcon2x from 'leaflet/dist/images/marker-icon-2x.png';
import markerIcon from 'leaflet/dist/images/marker-icon.png';
import markerShadow from 'leaflet/dist/images/marker-shadow.png';
import keycloak from '../keycloak';
import { fetchSports, fetchSportsFacilities } from '../services/sportsFacilityApi';
import FilterBar from './FilterBar.vue';
import SportsFacilityForm from './SportsFacilityForm.vue';

// Register default Leaflet marker icons for the Vite bundler
delete L.Icon.Default.prototype._getIconUrl;
L.Icon.Default.mergeOptions({
  iconRetinaUrl: markerIcon2x,
  iconUrl: markerIcon,
  shadowUrl: markerShadow,
});

// UI and application state
const mapContainer = ref(null);
const availableSports = ref([]);
const statusMessage = ref('Lade Sportplätze...');
const errorMessage = ref('');
const successMessage = ref('');
const isFormOpen = ref(false);
const isLocating = ref(false);
const selectedCoordinates = ref({ latitude: 48.7426, longitude: 9.3201 });

// Non-reactive Leaflet instances
let map = null;
let markerLayer = null;
let radiusCircle = null;
let previewMarker = null;
let userLocationMarker = null;

/** Escapes dynamic text before embedding it inside Leaflet HTML popups. */
const escapeHtml = (value) =>
  String(value ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;');

/**
 * Loads sports facilities via the API service and updates markers as well as the search radius.
 */
const refreshFacilities = async (filter = {}) => {
  errorMessage.value = '';
  statusMessage.value = 'Lade Sportplätze...';

  try {
    const requestParams = {
      name: filter.name || '',
      sport: filter.sport || '',
    };

    // Radius search uses the current map center (convert km -> meters)
    if (filter.isRadiusActive && map) {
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

    const data = await fetchSportsFacilities(requestParams);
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
 * Centers the map on the user's current GPS position using the browser Geolocation API.
 */
const locateUser = () => {
  errorMessage.value = '';
  if (!navigator.geolocation) {
    errorMessage.value = 'Dein Browser unterstützt keine Standortbestimmung.';
    return;
  }

  isLocating.value = true;
  navigator.geolocation.getCurrentPosition(
    (position) => {
      isLocating.value = false;
      const lat = Number(position.coords.latitude.toFixed(6));
      const lng = Number(position.coords.longitude.toFixed(6));

      if (map) {
        map.setView([lat, lng], 15);
        if (userLocationMarker) {
          userLocationMarker.setLatLng([lat, lng]);
        } else {
          userLocationMarker = L.circleMarker([lat, lng], {
            radius: 8,
            color: '#1d4ed8',
            fillColor: '#3b82f6',
            fillOpacity: 0.9,
            weight: 2,
          })
            .bindTooltip('Mein Standort', { permanent: false })
            .addTo(map);
        }
      }

      if (isFormOpen.value) {
        setPreviewMarker(lat, lng);
      }
      statusMessage.value = 'Karte auf deinen aktuellen Standort zentriert.';
    },
    (geoError) => {
      isLocating.value = false;
      if (geoError.code === geoError.PERMISSION_DENIED) {
        errorMessage.value = 'Standortzugriff wurde verweigert.';
      } else {
        errorMessage.value = 'Standort konnte nicht ermittelt werden.';
      }
    },
    { enableHighAccuracy: true, timeout: 10000 }
  );
};

/**
 * Draws or updates the blue search radius circle on the map.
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
 * Refreshes all sports facility markers and their info popups on the map.
 */
const updateMarkers = (facilities) => {
  if (!markerLayer) return;
  markerLayer.clearLayers();

  facilities.forEach((facility) => {
    const sportsText = facility.sports?.length
      ? facility.sports.map(escapeHtml).join(', ')
      : 'Keine Angabe';
    const popupHtml = `
      <div style="min-width: 190px;">
        <h3 style="margin: 0 0 6px 0; font-size: 1rem;">${escapeHtml(facility.name)}</h3>
        <p style="margin: 0 0 6px 0; color: #334155;"><strong>Sportarten:</strong> ${sportsText}</p>
        ${facility.description ? `<p style="margin: 0 0 6px 0;">${escapeHtml(facility.description)}</p>` : ''}
        <ul style="margin: 0; padding-left: 16px; font-size: 0.85rem; color: #475569;">
          ${facility.surface ? `<li>Untergrund: ${escapeHtml(facility.surface)}</li>` : ''}
          ${facility.lighting !== null ? `<li>Beleuchtung: ${facility.lighting ? 'Ja' : 'Nein'}</li>` : ''}
          ${facility.hoopCount !== null ? `<li>Körbe: ${escapeHtml(facility.hoopCount)}</li>` : ''}
          ${facility.goalCount !== null ? `<li>Tore: ${escapeHtml(facility.goalCount)}</li>` : ''}
          ${facility.pitchCount !== null ? `<li>Spielfelder: ${escapeHtml(facility.pitchCount)}</li>` : ''}
          ${facility.isFree !== null ? `<li>Kostenlos: ${facility.isFree ? 'Ja' : 'Nein'}</li>` : ''}
        </ul>
      </div>
    `;

    L.marker([facility.latitude, facility.longitude])
      .bindPopup(popupHtml)
      .addTo(markerLayer);
  });
};

/**
 * Toggles the submission form and manages the green preview marker.
 */
const toggleForm = () => {
  isFormOpen.value = !isFormOpen.value;
  errorMessage.value = '';
  successMessage.value = '';

  if (isFormOpen.value && map) {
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

// Handles successful submission from the child form
const handleFormSubmitted = (message) => {
  errorMessage.value = '';
  successMessage.value = message;
  isFormOpen.value = false;
  removePreviewMarker();
};

/**
 * Initializes the Leaflet map centered on Esslingen and loads initial data.
 */
onMounted(async () => {
  map = L.map(mapContainer.value).setView([48.7426, 9.3201], 13);

  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution: '&copy; OpenStreetMap-Mitwirkende',
  }).addTo(map);

  markerLayer = L.layerGroup().addTo(map);

  map.on('click', (e) => {
    if (isFormOpen.value) {
      setPreviewMarker(Number(e.latlng.lat.toFixed(6)), Number(e.latlng.lng.toFixed(6)));
    }
  });

  try {
    availableSports.value = await fetchSports();
  } catch (err) {
    console.error(err);
  }

  refreshFacilities();
});
</script>

<template>
  <div class="map-wrapper">
    <FilterBar
      :sports="availableSports"
      :is-authenticated="Boolean(keycloak.authenticated)"
      :is-form-open="isFormOpen"
      :is-locating="isLocating"
      @search="refreshFacilities"
      @toggle-form="toggleForm"
      @locate="locateUser"
    />

    <div class="status-bar">
      <span v-if="errorMessage" class="error-text">{{ errorMessage }}</span>
      <span v-else-if="successMessage" class="success-text">{{ successMessage }}</span>
      <span v-else class="info-text">{{ statusMessage }}</span>
    </div>

    <div class="main-area">
      <div ref="mapContainer" class="map-container"></div>

      <SportsFacilityForm
        v-if="isFormOpen"
        :sports="availableSports"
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
