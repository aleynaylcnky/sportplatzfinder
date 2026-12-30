<script setup>
defineProps({
  facility: { type: Object, required: true },
});
</script>

<template>
  <div class="preview-card">
    <div class="preview-thumb">
      <img
        v-if="facility.photoUrl"
        :src="facility.photoUrl"
        :alt="facility.name"
      />
      <div v-else class="thumb-placeholder">🏟️</div>
    </div>

    <div class="preview-body">
      <span class="sport-kicker">
        {{ facility.sportTypes?.join(' · ') || 'SPORTPLATZ' }}
      </span>
      <h3 class="preview-title">{{ facility.name }}</h3>
      <p class="preview-meta">
        {{ facility.description || 'Öffentlicher Sportplatz' }}
      </p>
      <div class="preview-status">
        <span v-if="facility.freeOfCharge !== false" class="status-ok">
          ✓ Kostenlos &amp; frei zugänglich
        </span>
        <span v-if="facility.surface" class="status-dot">
          · {{ facility.surface }}
        </span>
      </div>
    </div>
  </div>
</template>

<style scoped>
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

.preview-thumb {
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

.preview-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.thumb-placeholder {
  font-size: 1.7rem;
}

.preview-body {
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

.preview-title {
  margin: 0;
  font-size: 1.02rem;
  font-weight: 800;
  color: var(--text-dark, #18221e);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.preview-meta {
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
</style>
