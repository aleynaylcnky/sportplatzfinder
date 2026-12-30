<script setup>
import { onMounted, ref } from 'vue';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import { loadSportTypes, loadSportFacilities } from '../services/sportFacilityApi';
import FilterBar from './FilterBar.vue';
import SportFacilityForm from './SportFacilityForm.vue';
import FacilityPreviewCard from './FacilityPreviewCard.vue';
import FacilityListView from './FacilityListView.vue';
import FacilityDetailSheet from './FacilityDetailSheet.vue';

const props = defineProps({
  isAuthenticated: { type: Boolean, default: false },
  favoriteIds: { type: Array, default: () => [] },
});

const emit = defineEmits(['location-changed', 'toggle-favorite']);

const mapContainer = ref(null);
const availableSportTypes = ref([]);
const facilities = ref([]);
const selectedFacility = ref(null);
const detailFacility = ref(null);
const viewMode = ref('map');
const statusMessage = ref('Lade Sportplätze...');
const errorMessage = ref('');
const successMessage = ref('');
const formOpen = ref(false);
const selectedCoordinates = ref({ latitude: 48.7426, longitude: 9.3201 });

let map = null;
let markerLayer = null;
let radiusCircle = null;
let previewMarker = null;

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
        <div class="marker-pin"><span class="marker-symbol">${symbol}</span></div>
      </div>
    `,
    iconSize: [42, 42],
    iconAnchor: [21, 38],
  });
};

const refreshSportFacilities = async (filter = {}) => {
  errorMessage.value = '';
  statusMessage.value = 'Lade Sportplätze...';

  try {
    const requestParams = {
      name: filter.name || '',
      sportType: filter.sportType || '',
    };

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
    selectedFacility.value = data.length > 0 ? (selectedFacility.value || data[0]) : null;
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

const updateMarkers = (list) => {
  if (!markerLayer) return;
  markerLayer.clearLayers();

  list.forEach((facility) => {
    const marker = L.marker([facility.latitude, facility.longitude], {
      icon: createFacilityIcon(facility, selectedFacility.value?.id === facility.id),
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

const isFavorite = (facility) => {
  if (!facility?.id) return false;
  return props.favoriteIds.includes(facility.id);
};

const locateUser = () => {
  if (!navigator.geolocation || !map) return;
  navigator.geolocation.getCurrentPosition(
    async ({ coords: { latitude, longitude } }) => {
      map.setView([latitude, longitude], 14, { animate: true });
      try {
        const res = await fetch(
          `https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${latitude}&lon=${longitude}`
        );
        const addr = (await res.json()).address || {};
        emit(
          'location-changed',
          addr.suburb || addr.quarter || addr.city_district || addr.city || addr.town || addr.village || 'Mein Standort'
        );
      } catch {
        emit('location-changed', 'Mein Standort');
      }
    },
    () => {
      errorMessage.value = 'Standort konnte nicht ermittelt werden.';
    }
  );
};

const toggleForm = () => {
  formOpen.value = !formOpen.value;
  errorMessage.value = '';
  successMessage.value = '';
  if (formOpen.value && map) {
    viewMode.value = 'map';
    const center = map.getCenter();
    setPreviewMarker(Number(center.lat.toFixed(6)), Number(center.lng.toFixed(6)));
  } else if (previewMarker) {
    previewMarker.remove();
    previewMarker = null;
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
      .bindTooltip('Neuer Standort (Klick auf Karte zum Verschieben)')
      .addTo(map);
  }
};

const handleFormSubmitted = (message) => {
  errorMessage.value = '';
  successMessage.value = message;
  formOpen.value = false;
  if (previewMarker) {
    previewMarker.remove();
    previewMarker = null;
  }
  refreshSportFacilities();
};

const toggleViewMode = () => {
  viewMode.value = viewMode.value === 'map' ? 'list' : 'map';
  if (viewMode.value === 'map') setTimeout(() => map?.invalidateSize(), 50);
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
  locateUser();
});
</script>

<template>
  <div class="map-wrapper">
    <FilterBar
      :sport-types="availableSportTypes"
      :is-authenticated="props.isAuthenticated"
      :form-open="formOpen"
      @search="refreshSportFacilities"
      @toggle-form="toggleForm"
    />

    <div v-if="errorMessage || successMessage" class="feedback-banner" :class="errorMessage ? 'is-error' : 'is-success'">
      {{ errorMessage || successMessage }}
    </div>

    <div class="main-area">
      <!-- KARTENANSICHT -->
      <div v-show="viewMode === 'map'" class="map-stage">
        <div ref="mapContainer" class="map-container"></div>

        <div class="floating-count-pill">
          <strong>{{ facilities.length }}</strong>
          {{ facilities.length === 1 ? 'Platz' : 'Plätze' }} in der Umgebung
        </div>

        <button type="button" class="floating-gps-btn" @click="locateUser" title="Mein Standort">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <circle cx="12" cy="12" r="4" />
            <line x1="12" y1="2" x2="12" y2="6" />
            <line x1="12" y1="18" x2="12" y2="22" />
            <line x1="2" y1="12" x2="6" y2="12" />
            <line x1="18" y1="12" x2="22" y2="12" />
          </svg>
        </button>

        <div class="map-bottom-overlay" v-if="!formOpen">
          <button type="button" class="toggle-view-pill" @click="toggleViewMode">
            Liste anzeigen
          </button>

          <div
            v-if="selectedFacility"
            class="preview-click-wrap"
            @click="detailFacility = selectedFacility"
          >
            <FacilityPreviewCard :facility="selectedFacility" />
          </div>
        </div>
      </div>

      <!-- LISTENANSICHT -->
      <FacilityListView
        v-show="viewMode === 'list'"
        :facilities="facilities"
        :status-message="statusMessage"
        @select="selectFacilityFromList"
        @back-to-map="toggleViewMode"
      />

      <!-- FORMULAR -->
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

    <!-- DETAIL-SHEET -->
    <FacilityDetailSheet
      :facility="detailFacility"
      :is-favorite="isFavorite(detailFacility)"
      @close="detailFacility = null"
      @toggle-favorite="(facility) => emit('toggle-favorite', facility)"
    />
  </div>
</template>

<style scoped>
.map-wrapper { flex: 1; min-height: 0; display: flex; flex-direction: column; height: 100%; }
.feedback-banner { padding: 0.45rem 1.15rem; font-size: 0.85rem; font-weight: 600; }
.feedback-banner.is-error { background-color: #fef2f2; color: #b91c1c; }
.feedback-banner.is-success { background-color: #ecfdf5; color: #0e6f4e; }
.main-area { flex: 1; min-height: 0; display: flex; position: relative; overflow: hidden; }
.map-stage { flex: 1; position: relative; display: flex; }
.map-container { flex: 1; width: 100%; height: 100%; z-index: 1; }

.floating-count-pill {
  position: absolute; top: 0.85rem; left: 1rem; z-index: 500;
  background: var(--surface-white, #fff); color: var(--text-dark, #18221e);
  padding: 0.48rem 0.9rem; border-radius: 999px; font-size: 0.82rem;
  box-shadow: var(--shadow-pill, 0 4px 12px rgba(20, 36, 30, 0.1));
}

.floating-gps-btn {
  position: absolute; right: 1rem; bottom: 9.2rem; z-index: 500;
  width: 44px; height: 44px; border-radius: 999px; border: none;
  background: var(--surface-white, #fff); color: var(--text-dark, #18221e);
  box-shadow: var(--shadow-pill, 0 4px 12px rgba(20, 36, 30, 0.12));
  display: flex; align-items: center; justify-content: center; cursor: pointer;
}
.floating-gps-btn svg { width: 20px; height: 20px; }

.map-bottom-overlay {
  position: absolute; left: 0; right: 0; bottom: 0.85rem; z-index: 500;
  display: flex; flex-direction: column; align-items: center; gap: 0.65rem;
  padding: 0 1rem; pointer-events: none;
}

.toggle-view-pill {
  pointer-events: auto; padding: 0.58rem 1.15rem; border: none; border-radius: 999px;
  background-color: var(--brand-dark, #14241e); color: #fff;
  font-size: 0.85rem; font-weight: 700; cursor: pointer;
  box-shadow: 0 6px 18px rgba(20, 36, 30, 0.25);
}

.preview-click-wrap {
  width: 100%;
  pointer-events: auto;
  cursor: pointer;
}
</style>

<style>
.custom-facility-marker-wrapper { background: transparent; border: none; }
.marker-wrap { position: relative; display: flex; flex-direction: column; align-items: center; }
.marker-label {
  position: absolute; bottom: 44px; white-space: nowrap; background: #fff; color: #18221e;
  font-size: 0.74rem; font-weight: 800; padding: 0.24rem 0.6rem; border-radius: 999px;
  box-shadow: 0 4px 12px rgba(20, 36, 30, 0.16);
}
.marker-pin {
  width: 36px; height: 36px; border-radius: 50% 50% 50% 6px; transform: rotate(-45deg);
  background: #fff; border: 2.5px solid #0e6f4e; display: flex; align-items: center; justify-content: center;
  box-shadow: 0 4px 10px rgba(20, 36, 30, 0.18);
}
.marker-wrap.is-selected .marker-pin { background: #0e6f4e; border-color: #fff; transform: rotate(-45deg) scale(1.1); }
.marker-symbol { transform: rotate(45deg); font-size: 0.95rem; line-height: 1; }
</style>
