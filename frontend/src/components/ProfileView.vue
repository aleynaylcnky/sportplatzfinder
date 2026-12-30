<script setup>
defineProps({
  username: { type: String, default: '' },
  initials: { type: String, default: 'AY' },
  location: { type: String, default: 'Standort wählen' },
  roles: { type: Array, default: () => [] },
});

const emit = defineEmits(['logout', 'edit-profile', 'open-section']);
</script>

<template>
  <div class="profile-page">
    <!-- Profil-Karte oben (Mint-Fläche) -->
    <section class="profile-hero-card">
      <div class="hero-top">
        <div class="avatar-lg">{{ initials }}</div>
        <div class="hero-info">
          <h2 class="hero-name">{{ username || 'Mein Konto' }}</h2>
          <p class="hero-location">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z" />
              <circle cx="12" cy="10" r="3" />
            </svg>
            {{ location }}
            <span v-if="roles.includes('ADMIN')" class="admin-badge">Admin</span>
          </p>
        </div>
      </div>

      <button type="button" class="edit-btn" @click="emit('edit-profile')">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
          <path d="M12 20h9" />
          <path d="M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z" />
        </svg>
        Profil bearbeiten
      </button>
    </section>

    <!-- Sektion: Dein Sport -->
    <section class="profile-section">
      <h3 class="section-title">Dein Sport</h3>
      <div class="group-card">
        <button type="button" class="group-row is-column" @click="emit('open-section', 'sports')">
          <div class="row-head">
            <span class="row-title">Lieblingssportarten</span>
            <span class="chevron">›</span>
          </div>
          <div class="chips-row">
            <span class="sport-chip">🏀 Basketball</span>
            <span class="sport-chip">⚽ Fußball</span>
          </div>
        </button>

        <div class="divider"></div>

        <button type="button" class="group-row" @click="emit('open-section', 'area')">
          <div class="row-icon">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z" />
              <circle cx="12" cy="10" r="3" />
            </svg>
          </div>
          <div class="row-text">
            <span class="row-title">Suchgebiet</span>
            <span class="row-subtitle">{{ location }}</span>
          </div>
          <span class="chevron">›</span>
        </button>
      </div>
    </section>

    <!-- Sektion: Einstellungen -->
    <section class="profile-section">
      <h3 class="section-title">Einstellungen</h3>
      <div class="group-card">
        <button type="button" class="group-row" @click="emit('open-section', 'notifications')">
          <div class="row-icon">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9" />
              <path d="M13.73 21a2 2 0 0 1-3.46 0" />
            </svg>
          </div>
          <div class="row-text">
            <span class="row-title">Benachrichtigungen</span>
            <span class="row-subtitle">Mitteilungen verwalten</span>
          </div>
          <span class="chevron">›</span>
        </button>

        <div class="divider"></div>

        <button type="button" class="group-row" @click="emit('open-section', 'privacy')">
          <div class="row-icon">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z" />
              <polyline points="9 12 11 14 15 10" />
            </svg>
          </div>
          <div class="row-text">
            <span class="row-title">Datenschutz</span>
            <span class="row-subtitle">Standort und Daten verwalten</span>
          </div>
          <span class="chevron">›</span>
        </button>

        <div class="divider"></div>

        <button type="button" class="group-row" @click="emit('open-section', 'help')">
          <div class="row-icon">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="12" r="10" />
              <path d="M9.09 9a3 3 0 0 1 5.83 1c0 2-3 3-3 3" />
              <line x1="12" y1="17" x2="12.01" y2="17" />
            </svg>
          </div>
          <div class="row-text">
            <span class="row-title">Hilfe &amp; Feedback</span>
            <span class="row-subtitle">Kontakt und Fragen zur App</span>
          </div>
          <span class="chevron">›</span>
        </button>
      </div>
    </section>

    <button type="button" class="logout-btn" @click="emit('logout')">
      Abmelden
    </button>
  </div>
</template>

<style scoped>
.profile-page {
  flex: 1;
  overflow-y: auto;
  padding: 0.5rem 1.15rem 1.75rem;
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
  background-color: var(--surface-white, #ffffff);
}

/* Hero-Card */
.profile-hero-card {
  background-color: var(--surface-mint, #eef5f1);
  border-radius: 22px;
  padding: 1.15rem;
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.hero-top {
  display: flex;
  align-items: center;
  gap: 0.9rem;
}

.avatar-lg {
  width: 60px;
  height: 60px;
  border-radius: 999px;
  background-color: var(--accent-lime, #ddf27a);
  color: var(--brand-dark, #14241e);
  font-size: 1.3rem;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.hero-info {
  min-width: 0;
}

.hero-name {
  margin: 0;
  font-size: 1.25rem;
  font-weight: 800;
  color: var(--text-dark, #18221e);
}

.hero-location {
  margin: 0.2rem 0 0;
  display: flex;
  align-items: center;
  gap: 0.3rem;
  font-size: 0.86rem;
  color: var(--text-muted, #5f6f68);
}

.hero-location svg {
  width: 15px;
  height: 15px;
  color: var(--brand-green, #0e6f4e);
}

.admin-badge {
  margin-left: 0.35rem;
  padding: 0.1rem 0.45rem;
  border-radius: 999px;
  background-color: var(--brand-green, #0e6f4e);
  color: #ffffff;
  font-size: 0.7rem;
  font-weight: 700;
}

.edit-btn {
  width: 100%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 0.45rem;
  padding: 0.7rem 1rem;
  border: 1px solid var(--border-soft, #e2ebe6);
  border-radius: 14px;
  background-color: #ffffff;
  color: var(--brand-green, #0e6f4e);
  font-size: 0.9rem;
  font-weight: 700;
  cursor: pointer;
}

.edit-btn svg {
  width: 16px;
  height: 16px;
}

/* Sektionen */
.profile-section {
  display: flex;
  flex-direction: column;
  gap: 0.55rem;
}

.section-title {
  margin: 0 0 0 0.15rem;
  font-size: 1.05rem;
  font-weight: 800;
  color: var(--text-dark, #18221e);
}

.group-card {
  background-color: var(--surface-white, #ffffff);
  border: 1px solid var(--border-soft, #e2ebe6);
  border-radius: 20px;
  overflow: hidden;
}

.group-row {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 0.85rem;
  padding: 0.95rem 1rem;
  background: transparent;
  border: none;
  text-align: left;
  cursor: pointer;
}

.group-row.is-column {
  flex-direction: column;
  align-items: stretch;
  gap: 0.65rem;
}

.row-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}

.chips-row {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
}

.sport-chip {
  padding: 0.35rem 0.75rem;
  border-radius: 999px;
  background-color: var(--surface-mint, #eef5f1);
  color: var(--brand-green, #0e6f4e);
  font-size: 0.8rem;
  font-weight: 700;
}

.row-icon {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background-color: var(--surface-mint, #eef5f1);
  color: var(--brand-green, #0e6f4e);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.row-icon svg {
  width: 20px;
  height: 20px;
}

.row-text {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 0.12rem;
}

.row-title {
  font-size: 0.94rem;
  font-weight: 700;
  color: var(--text-dark, #18221e);
}

.row-subtitle {
  font-size: 0.8rem;
  color: var(--text-muted, #5f6f68);
}

.chevron {
  color: var(--brand-green, #0e6f4e);
  font-size: 1.35rem;
  line-height: 1;
}

.divider {
  height: 1px;
  background-color: var(--border-soft, #e2ebe6);
  margin: 0 1rem;
}

.logout-btn {
  margin-top: 0.25rem;
  padding: 0.75rem;
  border-radius: 14px;
  border: 1px solid #fecaca;
  background-color: #fef2f2;
  color: #b91c1c;
  font-weight: 700;
  font-size: 0.9rem;
  cursor: pointer;
}
</style>
