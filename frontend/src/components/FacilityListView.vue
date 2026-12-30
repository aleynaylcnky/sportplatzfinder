<script setup>
defineProps({
  facilities: { type: Array, required: true },
  statusMessage: { type: String, default: '' },
});

const emit = defineEmits(['select', 'back-to-map']);
</script>

<template>
  <div class="list-stage">
    <div class="list-header">
      <h2>{{ statusMessage }}</h2>
      <button type="button" class="link-to-map" @click="emit('back-to-map')">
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
        @click="emit('select', facility)"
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
</template>

<style scoped>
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

.list-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.thumb-placeholder {
  font-size: 1.7rem;
}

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

.list-card-title {
  margin: 0;
  font-size: 1.02rem;
  font-weight: 800;
  color: var(--text-dark, #18221e);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.list-card-desc {
  margin: 0;
  font-size: 0.8rem;
  color: var(--text-muted, #5f6f68);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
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
