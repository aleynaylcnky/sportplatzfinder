<script setup>
import { onMounted, ref } from 'vue';
import {
  deleteCorrectionReport,
  deleteSportsFacility,
  fetchAdminCorrectionReports,
  fetchAdminSportsFacilities,
  updateCorrectionReportStatus,
  updateSportsFacilityStatus,
} from '../services/sportsFacilityApi';

const emit = defineEmits(['close', 'changed']);

const activeTab = ref('facilities');
const statusFilter = ref('PENDING');
const facilities = ref([]);
const reports = ref([]);
const isLoading = ref(false);
const errorMessage = ref('');
const successMessage = ref('');

const loadData = async () => {
  isLoading.value = true;
  errorMessage.value = '';
  try {
    const filter = statusFilter.value || undefined;
    if (activeTab.value === 'facilities') {
      facilities.value = await fetchAdminSportsFacilities(filter);
    } else {
      reports.value = await fetchAdminCorrectionReports(filter);
    }
  } catch (err) {
    errorMessage.value = err.message;
  } finally {
    isLoading.value = false;
  }
};

const switchTab = (tab) => {
  activeTab.value = tab;
  successMessage.value = '';
  loadData();
};

const changeFacilityStatus = async (id, status) => {
  errorMessage.value = '';
  successMessage.value = '';
  try {
    await updateSportsFacilityStatus(id, status);
    successMessage.value = `Status auf ${status} gesetzt.`;
    await loadData();
    emit('changed');
  } catch (err) {
    errorMessage.value = err.message;
  }
};

const removeFacility = async (id) => {
  errorMessage.value = '';
  successMessage.value = '';
  try {
    await deleteSportsFacility(id);
    successMessage.value = 'Sportplatz gelöscht.';
    await loadData();
    emit('changed');
  } catch (err) {
    errorMessage.value = err.message;
  }
};

const changeReportStatus = async (id, status) => {
  errorMessage.value = '';
  successMessage.value = '';
  try {
    await updateCorrectionReportStatus(id, status);
    successMessage.value = `Meldung auf ${status} gesetzt.`;
    await loadData();
  } catch (err) {
    errorMessage.value = err.message;
  }
};

const removeReport = async (id) => {
  errorMessage.value = '';
  successMessage.value = '';
  try {
    await deleteCorrectionReport(id);
    successMessage.value = 'Korrekturmeldung gelöscht.';
    await loadData();
  } catch (err) {
    errorMessage.value = err.message;
  }
};

onMounted(loadData);
</script>

<template>
  <aside class="admin-panel" aria-label="Admin-Moderation">
    <div class="panel-header">
      <h2>Admin-Moderation</h2>
      <button type="button" class="close-btn" @click="emit('close')">✕</button>
    </div>

    <div class="tabs">
      <button
        type="button"
        class="tab-btn"
        :class="{ active: activeTab === 'facilities' }"
        @click="switchTab('facilities')"
      >
        Sportplätze
      </button>
      <button
        type="button"
        class="tab-btn"
        :class="{ active: activeTab === 'reports' }"
        @click="switchTab('reports')"
      >
        Meldungen
      </button>
    </div>

    <div class="filter-row">
      <label for="admin-status">Status:</label>
      <select id="admin-status" v-model="statusFilter" class="select" @change="loadData">
        <option value="PENDING">Offen (PENDING)</option>
        <option value="APPROVED">Freigegeben (APPROVED)</option>
        <option value="REJECTED">Abgelehnt (REJECTED)</option>
        <option value="">Alle</option>
      </select>
    </div>

    <p v-if="errorMessage" class="msg-error">{{ errorMessage }}</p>
    <p v-if="successMessage" class="msg-success">{{ successMessage }}</p>
    <p v-if="isLoading" class="muted">Lade Daten…</p>

    <div v-if="activeTab === 'facilities'" class="list-area">
      <p v-if="!isLoading && facilities.length === 0" class="muted">Keine Sportplätze gefunden.</p>
      <article v-for="item in facilities" :key="item.id" class="card">
        <div class="card-head">
          <strong>{{ item.name }}</strong>
          <span class="status-pill">{{ item.status }}</span>
        </div>
        <p class="meta">{{ item.sports?.join(', ') || 'Keine Sportart' }}</p>
        <p v-if="item.description" class="desc">{{ item.description }}</p>
        <div class="actions">
          <button
            v-if="item.status !== 'APPROVED'"
            type="button"
            class="btn approve"
            @click="changeFacilityStatus(item.id, 'APPROVED')"
          >
            Freigeben
          </button>
          <button
            v-if="item.status !== 'REJECTED'"
            type="button"
            class="btn"
            @click="changeFacilityStatus(item.id, 'REJECTED')"
          >
            Ablehnen
          </button>
          <button type="button" class="btn danger" @click="removeFacility(item.id)">
            Löschen
          </button>
        </div>
      </article>
    </div>

    <div v-else class="list-area">
      <p v-if="!isLoading && reports.length === 0" class="muted">Keine Korrekturmeldungen gefunden.</p>
      <article v-for="report in reports" :key="report.id" class="card">
        <div class="card-head">
          <strong>{{ report.sportsFacilityName }}</strong>
          <span class="status-pill">{{ report.status }}</span>
        </div>
        <p class="desc">{{ report.description }}</p>
        <div class="actions">
          <button
            v-if="report.status !== 'APPROVED'"
            type="button"
            class="btn approve"
            @click="changeReportStatus(report.id, 'APPROVED')"
          >
            Erledigt
          </button>
          <button
            v-if="report.status !== 'REJECTED'"
            type="button"
            class="btn"
            @click="changeReportStatus(report.id, 'REJECTED')"
          >
            Abweisen
          </button>
          <button type="button" class="btn danger" @click="removeReport(report.id)">
            Löschen
          </button>
        </div>
      </article>
    </div>
  </aside>
</template>

<style scoped>
.admin-panel {
  width: 400px;
  max-width: 100%;
  background: #ffffff;
  border-left: 1px solid #cbd5e1;
  padding: 1rem;
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
  overflow-y: auto;
  z-index: 650;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.panel-header h2 {
  margin: 0;
  font-size: 1.15rem;
  color: #0f172a;
}

.close-btn {
  border: none;
  background: transparent;
  font-size: 1.1rem;
  cursor: pointer;
}

.tabs {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.4rem;
}

.tab-btn {
  border: 1px solid #cbd5e1;
  background: #f8fafc;
  color: #334155;
  font-weight: 600;
  padding: 0.45rem;
  border-radius: 8px;
  cursor: pointer;
}

.tab-btn.active {
  background: #0b6e4f;
  border-color: #0b6e4f;
  color: #ffffff;
}

.filter-row {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  font-size: 0.85rem;
}

.select {
  flex: 1;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  padding: 0.35rem 0.5rem;
}

.list-area {
  display: flex;
  flex-direction: column;
  gap: 0.6rem;
}

.card {
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  padding: 0.7rem;
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
}

.card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 0.5rem;
}

.status-pill {
  font-size: 0.7rem;
  font-weight: 700;
  background: #edf7f2;
  color: #0b6e4f;
  padding: 0.15rem 0.5rem;
  border-radius: 999px;
}

.meta,
.desc,
.muted {
  margin: 0;
  font-size: 0.84rem;
  color: #475569;
}

.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.4rem;
  margin-top: 0.25rem;
}

.btn {
  border: 1px solid #cbd5e1;
  background: #f8fafc;
  color: #1e293b;
  font-size: 0.78rem;
  font-weight: 600;
  padding: 0.3rem 0.6rem;
  border-radius: 6px;
  cursor: pointer;
}

.btn.approve {
  background: #0b6e4f;
  border-color: #0b6e4f;
  color: #ffffff;
}

.btn.danger {
  color: #dc2626;
  border-color: #fecaca;
  background: #fef2f2;
}

.msg-error {
  margin: 0;
  font-size: 0.82rem;
  color: #b91c1c;
  background: #fef2f2;
  padding: 0.45rem;
  border-radius: 8px;
}

.msg-success {
  margin: 0;
  font-size: 0.82rem;
  color: #065f46;
  background: #ecfdf5;
  padding: 0.45rem;
  border-radius: 8px;
}

@media (max-width: 768px) {
  .admin-panel {
    position: absolute;
    inset: 0;
    width: 100%;
    border-left: none;
  }
}
</style>
