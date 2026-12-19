<script setup>
import { computed, ref, watch } from 'vue';
import keycloak from '../keycloak';
import {
  createCorrectionReport,
  createReview,
  deletePhoto,
  deleteReview,
  fetchPhotos,
  fetchReviews,
  fetchSportsFacilityDetails,
  updateReview,
  uploadPhoto,
} from '../services/sportsFacilityApi';

const MAX_PHOTO_SIZE_BYTES = 5 * 1024 * 1024;
const ALLOWED_PHOTO_TYPES = ['image/jpeg', 'image/png', 'image/webp'];

const props = defineProps({
  facility: { type: Object, required: true },
  isAuthenticated: { type: Boolean, required: true },
});

const emit = defineEmits(['close', 'error']);

const details = ref(null);
const photos = ref([]);
const reviews = ref([]);
const activePhotoIndex = ref(0);
const isLoading = ref(false);
const localError = ref('');
const localSuccess = ref('');

// Review form state
const newStars = ref(5);
const newReviewText = ref('');
const isSubmittingReview = ref(false);
const editingReviewId = ref(null);
const editStars = ref(5);
const editText = ref('');

// Photo upload state
const photoInput = ref(null);
const isUploadingPhoto = ref(false);

// Correction report state
const isReportOpen = ref(false);
const reportDescription = ref('');
const isSubmittingReport = ref(false);

const activePhoto = computed(() => photos.value[activePhotoIndex.value] || null);
const displayedFacility = computed(() => details.value?.sportsFacility || props.facility);

const routeUrl = computed(() => {
  const f = displayedFacility.value;
  return `https://www.google.com/maps/dir/?api=1&destination=${f.latitude},${f.longitude}`;
});

const equipmentSummary = computed(() => {
  const f = displayedFacility.value;
  const parts = [];
  if (f.hoopCount != null && f.hoopCount > 0) {
    parts.push(`${f.hoopCount} ${f.hoopCount === 1 ? 'Korb' : 'Körbe'}`);
  }
  if (f.goalCount != null && f.goalCount > 0) {
    parts.push(`${f.goalCount} ${f.goalCount === 1 ? 'Tor' : 'Tore'}`);
  }
  if (f.pitchCount != null && f.pitchCount > 0) {
    parts.push(`${f.pitchCount} ${f.pitchCount === 1 ? 'Feld' : 'Felder'}`);
  }
  return parts.length > 0 ? parts.join(' · ') : 'Keine Angabe';
});

const login = () => keycloak.login({ redirectUri: window.location.href });

const loadAll = async (facilityId) => {
  isLoading.value = true;
  localError.value = '';
  localSuccess.value = '';
  activePhotoIndex.value = 0;

  try {
    const [detailData, photoData, reviewData] = await Promise.all([
      fetchSportsFacilityDetails(facilityId),
      fetchPhotos(facilityId),
      fetchReviews(facilityId),
    ]);
    details.value = detailData;
    photos.value = photoData || [];
    reviews.value = reviewData || [];
  } catch (err) {
    localError.value = err.message;
  } finally {
    isLoading.value = false;
  }
};

watch(
  () => props.facility?.id,
  (id) => {
    if (id != null) loadAll(id);
  },
  { immediate: true }
);

const refreshStatsAndReviews = async () => {
  const [detailData, reviewData] = await Promise.all([
    fetchSportsFacilityDetails(props.facility.id),
    fetchReviews(props.facility.id),
  ]);
  details.value = detailData;
  reviews.value = reviewData || [];
};

const handlePhotoUpload = async (event) => {
  const files = Array.from(event.target.files || []);
  if (files.length === 0) return;

  localError.value = '';
  localSuccess.value = '';
  isUploadingPhoto.value = true;

  let uploaded = 0;
  const failed = [];
  for (const file of files) {
    if (!ALLOWED_PHOTO_TYPES.includes(file.type)) {
      failed.push(`${file.name} (nur JPG, PNG, WebP)`);
      continue;
    }
    if (file.size > MAX_PHOTO_SIZE_BYTES) {
      failed.push(`${file.name} (max. 5 MB)`);
      continue;
    }
    try {
      await uploadPhoto(props.facility.id, file);
      uploaded++;
    } catch (err) {
      failed.push(`${file.name}: ${err.message}`);
    }
  }

  isUploadingPhoto.value = false;
  if (photoInput.value) photoInput.value.value = '';

  if (uploaded > 0) {
    photos.value = await fetchPhotos(props.facility.id);
    activePhotoIndex.value = Math.max(0, photos.value.length - 1);
    localSuccess.value = `${uploaded} Foto(s) hochgeladen.`;
  }
  if (failed.length > 0) {
    localError.value = `Fehlgeschlagen: ${failed.join('; ')}`;
  }
};

const handleDeletePhoto = async (photoId) => {
  localError.value = '';
  localSuccess.value = '';
  try {
    await deletePhoto(photoId);
    photos.value = await fetchPhotos(props.facility.id);
    activePhotoIndex.value = Math.min(activePhotoIndex.value, Math.max(0, photos.value.length - 1));
    localSuccess.value = 'Foto gelöscht.';
  } catch (err) {
    localError.value = err.message;
  }
};

const handleCreateReview = async () => {
  localError.value = '';
  localSuccess.value = '';
  isSubmittingReview.value = true;
  try {
    await createReview(props.facility.id, {
      stars: Number(newStars.value),
      text: newReviewText.value.trim() || null,
    });
    newStars.value = 5;
    newReviewText.value = '';
    await refreshStatsAndReviews();
    localSuccess.value = 'Bewertung gespeichert.';
  } catch (err) {
    localError.value = err.message;
  } finally {
    isSubmittingReview.value = false;
  }
};

const startEditReview = (review) => {
  editingReviewId.value = review.id;
  editStars.value = review.stars;
  editText.value = review.text || '';
};

const handleUpdateReview = async (reviewId) => {
  localError.value = '';
  localSuccess.value = '';
  try {
    await updateReview(props.facility.id, reviewId, {
      stars: Number(editStars.value),
      text: editText.value.trim() || null,
    });
    editingReviewId.value = null;
    await refreshStatsAndReviews();
    localSuccess.value = 'Bewertung aktualisiert.';
  } catch (err) {
    localError.value = err.message;
  }
};

const handleDeleteReview = async (reviewId) => {
  localError.value = '';
  localSuccess.value = '';
  try {
    await deleteReview(props.facility.id, reviewId);
    await refreshStatsAndReviews();
    localSuccess.value = 'Bewertung gelöscht.';
  } catch (err) {
    localError.value = err.message;
  }
};

const handleSendReport = async () => {
  if (!reportDescription.value.trim()) return;
  localError.value = '';
  localSuccess.value = '';
  isSubmittingReport.value = true;
  try {
    await createCorrectionReport(props.facility.id, reportDescription.value.trim());
    reportDescription.value = '';
    isReportOpen.value = false;
    localSuccess.value = 'Korrekturmeldung gesendet. Vielen Dank!';
  } catch (err) {
    localError.value = err.message;
  } finally {
    isSubmittingReport.value = false;
  }
};

const formatDate = (iso) => {
  if (!iso) return '';
  return new Date(iso).toLocaleDateString('de-DE');
};
</script>

<template>
  <aside class="detail-sheet" aria-label="Sportplatz-Details">
    <div class="sheet-handle" aria-hidden="true"></div>

    <!-- Top bar -->
    <div class="sheet-header">
      <button type="button" class="back-btn" @click="emit('close')">
        ← Zurück zur Karte
      </button>
    </div>

    <div class="sheet-body">
      <!-- Hero photo -->
      <div class="hero-wrapper">
        <img
          v-if="activePhoto"
          :src="activePhoto.url"
          :alt="displayedFacility.name"
          class="hero-img"
        />
        <div v-else class="hero-placeholder">
          <span>Noch kein Foto vorhanden</span>
        </div>

        <span v-if="displayedFacility.isFree" class="badge-free">
          ✓ Kostenlos & frei zugänglich
        </span>

        <button
          v-if="activePhoto && activePhoto.canDelete"
          type="button"
          class="photo-delete-btn"
          title="Foto löschen"
          @click="handleDeletePhoto(activePhoto.id)"
        >
          Löschen
        </button>
      </div>

      <!-- Thumbnail strip -->
      <div v-if="photos.length > 1" class="thumb-row">
        <button
          v-for="(photo, index) in photos"
          :key="photo.id"
          type="button"
          class="thumb-btn"
          :class="{ active: index === activePhotoIndex }"
          @click="activePhotoIndex = index"
        >
          <img :src="photo.url" alt="" class="thumb-img" />
        </button>
      </div>

      <!-- Header info -->
      <p class="sport-kicker">
        {{ displayedFacility.sports?.join(' · ') || 'Sportplatz' }}
      </p>
      <h2 class="facility-title">{{ displayedFacility.name }}</h2>

      <p class="rating-summary">
        <template v-if="details?.reviewCount">
          ★ {{ Number(details.averageRating).toFixed(1) }}
          <span class="muted">({{ details.reviewCount }} Bewertungen)</span>
        </template>
        <template v-else>
          Noch unbewertet
        </template>
      </p>

      <!-- Feedback banners -->
      <p v-if="localError" class="msg-error">{{ localError }}</p>
      <p v-if="localSuccess" class="msg-success">{{ localSuccess }}</p>
      <p v-if="isLoading" class="muted">Lade Details…</p>

      <!-- 3-column Figma summary card -->
      <div class="summary-grid">
        <div class="summary-item">
          <span class="summary-value">{{ displayedFacility.surface || 'k. A.' }}</span>
          <span class="summary-label">Untergrund</span>
        </div>
        <div class="summary-item">
          <span class="summary-value">{{ equipmentSummary }}</span>
          <span class="summary-label">Ausstattung</span>
        </div>
        <div class="summary-item">
          <span class="summary-value">
            {{ displayedFacility.lighting == null ? 'k. A.' : displayedFacility.lighting ? 'Ja' : 'Nein' }}
          </span>
          <span class="summary-label">Beleuchtung</span>
        </div>
      </div>

      <p v-if="displayedFacility.description" class="description">
        {{ displayedFacility.description }}
      </p>

      <div class="chip-row">
        <span class="chip">
          {{ displayedFacility.isFree ? 'Kostenlos' : 'Gebührenpflichtig' }}
        </span>
        <span v-for="sport in displayedFacility.sports" :key="sport" class="chip">
          {{ sport }}
        </span>
      </div>

      <!-- Photo upload -->
      <section class="section">
        <div class="section-head">
          <h3>Fotos</h3>
          <label v-if="isAuthenticated" class="upload-label">
            {{ isUploadingPhoto ? 'Lädt…' : '+ Foto hinzufügen' }}
            <input
              ref="photoInput"
              type="file"
              accept="image/jpeg,image/png,image/webp"
              multiple
              hidden
              :disabled="isUploadingPhoto"
              @change="handlePhotoUpload"
            />
          </label>
        </div>
        <p v-if="!isAuthenticated" class="muted small">
          <button type="button" class="link-btn" @click="login">Einloggen</button>,
          um eigene Fotos hochzuladen.
        </p>
      </section>

      <!-- Reviews -->
      <section class="section">
        <h3>Bewertungen</h3>

        <form v-if="isAuthenticated" @submit.prevent="handleCreateReview" class="review-form">
          <div class="star-row">
            <label for="new-stars">Sterne:</label>
            <select id="new-stars" v-model.number="newStars" class="input-small">
              <option v-for="n in 5" :key="n" :value="n">{{ '★'.repeat(n) }} ({{ n }})</option>
            </select>
          </div>
          <textarea
            v-model="newReviewText"
            rows="2"
            maxlength="2000"
            placeholder="Wie ist der Zustand vor Ort?"
            class="textarea"
          ></textarea>
          <button type="submit" :disabled="isSubmittingReview" class="btn-outline">
            {{ isSubmittingReview ? 'Speichert…' : 'Bewertung abgeben' }}
          </button>
        </form>
        <p v-else class="muted small">
          <button type="button" class="link-btn" @click="login">Einloggen</button>,
          um eine Bewertung zu schreiben.
        </p>

        <ul v-if="reviews.length > 0" class="review-list">
          <li v-for="review in reviews" :key="review.id" class="review-card">
            <template v-if="editingReviewId === review.id">
              <select v-model.number="editStars" class="input-small">
                <option v-for="n in 5" :key="n" :value="n">{{ n }} ★</option>
              </select>
              <textarea v-model="editText" rows="2" class="textarea"></textarea>
              <div class="review-actions">
                <button type="button" class="btn-mini primary" @click="handleUpdateReview(review.id)">
                  Speichern
                </button>
                <button type="button" class="btn-mini" @click="editingReviewId = null">
                  Abbrechen
                </button>
              </div>
            </template>
            <template v-else>
              <div class="review-top">
                <span class="stars">{{ '★'.repeat(review.stars) }}</span>
                <span class="muted small">{{ formatDate(review.createdAt) }}</span>
              </div>
              <p v-if="review.text" class="review-text">{{ review.text }}</p>
              <div v-if="review.isOwnReview || review.canDelete" class="review-actions">
                <button
                  v-if="review.isOwnReview"
                  type="button"
                  class="btn-mini"
                  @click="startEditReview(review)"
                >
                  Bearbeiten
                </button>
                <button
                  v-if="review.canDelete"
                  type="button"
                  class="btn-mini danger"
                  @click="handleDeleteReview(review.id)"
                >
                  Löschen
                </button>
              </div>
            </template>
          </li>
        </ul>
      </section>

      <!-- Correction report -->
      <section class="section">
        <button
          v-if="isAuthenticated"
          type="button"
          class="link-btn"
          @click="isReportOpen = !isReportOpen"
        >
          {{ isReportOpen ? 'Korrekturmeldung schließen' : 'Fehler / Korrektur melden' }}
        </button>
        <form v-if="isAuthenticated && isReportOpen" @submit.prevent="handleSendReport" class="report-form">
          <textarea
            v-model="reportDescription"
            rows="2"
            required
            maxlength="2000"
            placeholder="Was stimmt an diesem Sportplatz nicht?"
            class="textarea"
          ></textarea>
          <button type="submit" :disabled="isSubmittingReport" class="btn-outline">
            {{ isSubmittingReport ? 'Sendet…' : 'Meldung absenden' }}
          </button>
        </form>
      </section>
    </div>

    <!-- Sticky footer CTA matching Figma DetailAnsicht -->
    <div class="sheet-footer">
      <a
        :href="routeUrl"
        target="_blank"
        rel="noopener noreferrer"
        class="route-btn"
      >
        ➤ Route planen
      </a>
    </div>
  </aside>
</template>

<style scoped>
.detail-sheet {
  width: 400px;
  max-width: 100%;
  background: #ffffff;
  border-left: 1px solid #d1e7dd;
  display: flex;
  flex-direction: column;
  height: 100%;
  z-index: 600;
  box-shadow: -4px 0 24px rgba(15, 23, 42, 0.08);
}

.sheet-handle {
  display: none;
}

.sheet-header {
  padding: 0.7rem 1rem;
  border-bottom: 1px solid #e2e8f0;
}

.back-btn {
  border: none;
  background: transparent;
  color: #0f172a;
  font-weight: 600;
  font-size: 0.9rem;
  cursor: pointer;
  padding: 0;
}

.sheet-body {
  flex: 1;
  overflow-y: auto;
  padding: 1rem;
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}

.hero-wrapper {
  position: relative;
  border-radius: 14px;
  overflow: hidden;
  background: #e9f5ef;
  height: 185px;
  flex-shrink: 0;
}

.hero-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.hero-placeholder {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #0b6e4f;
  font-size: 0.88rem;
  font-weight: 600;
}

.badge-free {
  position: absolute;
  left: 10px;
  bottom: 10px;
  background: #d9f99d;
  color: #14532d;
  font-size: 0.74rem;
  font-weight: 700;
  padding: 0.25rem 0.6rem;
  border-radius: 999px;
}

.photo-delete-btn {
  position: absolute;
  right: 10px;
  top: 10px;
  border: none;
  background: rgba(15, 23, 42, 0.75);
  color: #ffffff;
  font-size: 0.75rem;
  font-weight: 600;
  padding: 0.28rem 0.6rem;
  border-radius: 999px;
  cursor: pointer;
}

.thumb-row {
  display: flex;
  gap: 0.45rem;
  overflow-x: auto;
}

.thumb-btn {
  padding: 0;
  border: 2px solid transparent;
  border-radius: 8px;
  overflow: hidden;
  width: 52px;
  height: 40px;
  flex-shrink: 0;
  cursor: pointer;
}

.thumb-btn.active {
  border-color: #0b6e4f;
}

.thumb-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.sport-kicker {
  margin: 0;
  font-size: 0.72rem;
  font-weight: 700;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: #0b6e4f;
}

.facility-title {
  margin: -0.35rem 0 0;
  font-size: 1.4rem;
  color: #0f172a;
}

.rating-summary {
  margin: -0.25rem 0 0;
  font-size: 0.88rem;
  font-weight: 600;
  color: #0f172a;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 0.5rem;
  background: #edf7f2;
  border-radius: 12px;
  padding: 0.75rem 0.5rem;
  text-align: center;
}

.summary-item {
  display: flex;
  flex-direction: column;
  gap: 0.15rem;
}

.summary-value {
  font-size: 0.84rem;
  font-weight: 700;
  color: #0f172a;
}

.summary-label {
  font-size: 0.72rem;
  color: #475569;
}

.description {
  margin: 0;
  font-size: 0.9rem;
  line-height: 1.45;
  color: #334155;
}

.chip-row {
  display: flex;
  flex-wrap: wrap;
  gap: 0.4rem;
}

.chip {
  background: #edf7f2;
  color: #0b6e4f;
  font-size: 0.76rem;
  font-weight: 600;
  padding: 0.25rem 0.6rem;
  border-radius: 999px;
}

.section {
  border-top: 1px solid #e2e8f0;
  padding-top: 0.75rem;
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.section-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.section h3 {
  margin: 0;
  font-size: 0.95rem;
  color: #0f172a;
}

.upload-label {
  background: #edf7f2;
  color: #0b6e4f;
  font-size: 0.78rem;
  font-weight: 700;
  padding: 0.3rem 0.65rem;
  border-radius: 999px;
  cursor: pointer;
}

.review-form,
.report-form {
  display: flex;
  flex-direction: column;
  gap: 0.45rem;
}

.star-row {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  font-size: 0.85rem;
}

.input-small,
.textarea {
  border: 1px solid #cbd5e1;
  border-radius: 8px;
  padding: 0.4rem 0.55rem;
  font-size: 0.86rem;
  font-family: inherit;
}

.btn-outline {
  align-self: flex-start;
  border: 1px solid #0b6e4f;
  background: #ffffff;
  color: #0b6e4f;
  font-weight: 600;
  font-size: 0.82rem;
  padding: 0.35rem 0.75rem;
  border-radius: 8px;
  cursor: pointer;
}

.review-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.review-card {
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  padding: 0.6rem 0.75rem;
  display: flex;
  flex-direction: column;
  gap: 0.3rem;
}

.review-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.stars {
  color: #d97706;
  font-size: 0.9rem;
}

.review-text {
  margin: 0;
  font-size: 0.86rem;
  color: #1e293b;
}

.review-actions {
  display: flex;
  gap: 0.4rem;
}

.btn-mini {
  border: 1px solid #cbd5e1;
  background: #f8fafc;
  color: #334155;
  font-size: 0.75rem;
  font-weight: 600;
  padding: 0.2rem 0.5rem;
  border-radius: 6px;
  cursor: pointer;
}

.btn-mini.primary {
  background: #0b6e4f;
  border-color: #0b6e4f;
  color: #ffffff;
}

.btn-mini.danger {
  color: #dc2626;
  border-color: #fecaca;
  background: #fef2f2;
}

.link-btn {
  border: none;
  background: transparent;
  color: #0b6e4f;
  font-weight: 600;
  font-size: 0.85rem;
  padding: 0;
  cursor: pointer;
  text-decoration: underline;
}

.muted {
  color: #64748b;
  font-weight: 400;
}

.small {
  font-size: 0.8rem;
  margin: 0;
}

.msg-error {
  margin: 0;
  font-size: 0.82rem;
  color: #b91c1c;
  background: #fef2f2;
  padding: 0.45rem 0.65rem;
  border-radius: 8px;
}

.msg-success {
  margin: 0;
  font-size: 0.82rem;
  color: #065f46;
  background: #ecfdf5;
  padding: 0.45rem 0.65rem;
  border-radius: 8px;
}

.sheet-footer {
  padding: 0.75rem 1rem;
  border-top: 1px solid #e2e8f0;
  background: #ffffff;
}

.route-btn {
  display: block;
  text-align: center;
  text-decoration: none;
  background: #0b6e4f;
  color: #ffffff;
  font-weight: 700;
  font-size: 0.95rem;
  padding: 0.7rem;
  border-radius: 12px;
}

@media (max-width: 768px) {
  .detail-sheet {
    position: absolute;
    left: 0;
    right: 0;
    bottom: 0;
    width: 100%;
    height: 82%;
    border-left: none;
    border-top: 1px solid #cbd5e1;
    border-radius: 18px 18px 0 0;
    box-shadow: 0 -8px 30px rgba(15, 23, 42, 0.18);
  }

  .sheet-handle {
    display: block;
    width: 40px;
    height: 4px;
    border-radius: 999px;
    background: #cbd5e1;
    margin: 0.5rem auto 0;
  }
}
</style>
