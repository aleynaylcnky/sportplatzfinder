<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';

const props = defineProps({
  facility: { type: Object, default: null },
  isFavorite: { type: Boolean, default: false },
});

const emit = defineEmits(['close', 'toggle-favorite']);

const miniMapEl = ref(null);
let miniMap = null;

const routeUrl = computed(() => {
  if (!props.facility) return '#';
  const { latitude, longitude } = props.facility;
  return `https://www.google.com/maps/dir/?api=1&destination=${latitude},${longitude}`;
});

const renderMiniMap = () => {
  if (!miniMapEl.value || !props.facility) return;
  const { latitude, longitude, name } = props.facility;

  if (miniMap) {
    miniMap.remove();
    miniMap = null;
  }

  miniMap = L.map(miniMapEl.value, {
    zoomControl: false,
    attributionControl: false,
    dragging: false,
    scrollWheelZoom: false,
    doubleClickZoom: false,
  }).setView([latitude, longitude], 15);

  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
  }).addTo(miniMap);

  L.circleMarker([latitude, longitude], {
    radius: 8,
    color: '#0e6f4e',
    fillColor: '#ddf27a',
    fillOpacity: 1,
    weight: 3,
  })
    .bindTooltip(name || 'Sportplatz')
    .addTo(miniMap);
};

watch(
  () => props.facility,
  (val) => {
    if (val) setTimeout(renderMiniMap, 30);
  },
  { immediate: true }
);

onMounted(() => {
  if (props.facility) setTimeout(renderMiniMap, 30);
});

onUnmounted(() => {
  if (miniMap) {
    miniMap.remove();
    miniMap = null;
  }
});
</script>

<template>
  <div v-if="facility" class="sheet-backdrop" @click.self="emit('close')">
    <section class="detail-sheet" aria-label="Sportplatz-Details">
      <div class="sheet-handle"></div>

      <div class="hero-media">
        <img
          v-if="facility.photoUrl"
          :src="facility.photoUrl"
          :alt="facility.name"
        />
        <div v-else class="hero-placeholder">🏟️</div>

        <button type="button" class="close-btn" @click="emit('close')" aria-label="Schließen">
          ✕
        </button>

        <button
          type="button"
          class="fav-btn"
          :class="{ 'is-active': isFavorite }"
          @click="emit('toggle-favorite', facility)"
          aria-label="Auf Merkliste setzen"
        >
          {{ isFavorite ? '♥' : '♡' }}
        </button>
      </div>

      <div class="sheet-body">
        <span class="sport-kicker">
          {{ facility.sportTypes?.join(' · ') || 'SPORTPLATZ' }}
        </span>
        <h2 class="sheet-title">{{ facility.name }}</h2>
        <p class="sheet-desc">
          {{ facility.description || 'Öffentlicher Sportplatz in der Umgebung.' }}
        </p>

        <div class="info-grid">
          <div class="info-box">
            <span class="info-label">Zugang</span>
            <strong class="info-value">
              {{ facility.freeOfCharge === false ? 'Gebührenpflichtig' : 'Kostenlos' }}
            </strong>
          </div>
          <div class="info-box">
            <span class="info-label">Belag</span>
            <strong class="info-value">{{ facility.surface || 'Standard' }}</strong>
          </div>
          <div class="info-box">
            <span class="info-label">Licht</span>
            <strong class="info-value">{{ facility.lighting ? 'Vorhanden' : 'Keine Angabe' }}</strong>
          </div>
        </div>

        <div class="mini-map-wrap">
          <div ref="miniMapEl" class="mini-map"></div>
        </div>

        <a
          :href="routeUrl"
          target="_blank"
          rel="noopener noreferrer"
          class="route-btn"
        >
          Route planen
        </a>
      </div>
    </section>
  </div>
</template>

<style scoped>
.sheet-backdrop {
  position: fixed;
  inset: 0;
  z-index: 900;
  background: rgba(20, 36, 30, 0.42);
  display: flex;
  align-items: flex-end;
  justify-content: center;
}

.detail-sheet {
  width: 100%;
  max-width: 640px;
  max-height: 88dvh;
  overflow-y: auto;
  background: var(--surface-white, #ffffff);
  border-radius: 26px 26px 0 0;
  padding: 0.65rem 1.15rem 1.5rem;
  box-shadow: 0 -12px 36px rgba(20, 36, 30, 0.22);
}

.sheet-handle {
  width: 42px;
  height: 5px;
  border-radius: 999px;
  background: var(--border-soft, #e2ebe6);
  margin: 0 auto 0.85rem;
}

.hero-media {
  position: relative;
  height: 185px;
  border-radius: 18px;
  overflow: hidden;
  background: var(--surface-mint, #eef5f1);
  display: flex;
  align-items: center;
  justify-content: center;
}

.hero-media img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.hero-placeholder {
  font-size: 3rem;
}

.close-btn,
.fav-btn {
  position: absolute;
  top: 0.7rem;
  width: 38px;
  height: 38px;
  border-radius: 999px;
  border: none;
  background: rgba(255, 255, 255, 0.94);
  color: var(--text-dark, #18221e);
  font-size: 1rem;
  font-weight: 800;
  cursor: pointer;
  box-shadow: 0 4px 12px rgba(20, 36, 30, 0.14);
}

.close-btn {
  right: 0.7rem;
}

.fav-btn {
  left: 0.7rem;
  color: var(--brand-green, #0e6f4e);
}

.fav-btn.is-active {
  background: var(--accent-lime, #ddf27a);
  color: var(--brand-dark, #14241e);
}

.sheet-body {
  padding-top: 0.95rem;
  display: flex;
  flex-direction: column;
  gap: 0.65rem;
}

.sport-kicker {
  font-size: 0.7rem;
  font-weight: 800;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: var(--brand-green, #0e6f4e);
}

.sheet-title {
  margin: 0;
  font-size: 1.3rem;
  font-weight: 800;
  color: var(--text-dark, #18221e);
}

.sheet-desc {
  margin: 0;
  font-size: 0.9rem;
  color: var(--text-muted, #5f6f68);
  line-height: 1.4;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 0.55rem;
  margin-top: 0.25rem;
}

.info-box {
  background: var(--surface-mint, #eef5f1);
  border-radius: 14px;
  padding: 0.65rem 0.7rem;
  display: flex;
  flex-direction: column;
  gap: 0.15rem;
}

.info-label {
  font-size: 0.7rem;
  color: var(--text-muted, #5f6f68);
  font-weight: 600;
}

.info-value {
  font-size: 0.85rem;
  color: var(--text-dark, #18221e);
  font-weight: 800;
}

.mini-map-wrap {
  height: 135px;
  border-radius: 16px;
  overflow: hidden;
  border: 1px solid var(--border-soft, #e2ebe6);
  margin-top: 0.2rem;
}

.mini-map {
  width: 100%;
  height: 100%;
}

.route-btn {
  margin-top: 0.35rem;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0.85rem 1rem;
  border-radius: 16px;
  background: var(--brand-green, #0e6f4e);
  color: #ffffff;
  font-weight: 800;
  font-size: 0.95rem;
  text-decoration: none;
}
</style>
