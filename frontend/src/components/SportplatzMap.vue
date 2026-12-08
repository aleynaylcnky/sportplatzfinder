<script setup>
import { onMounted, ref } from 'vue';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import markerIcon2x from 'leaflet/dist/images/marker-icon-2x.png';
import markerIcon from 'leaflet/dist/images/marker-icon.png';
import markerShadow from 'leaflet/dist/images/marker-shadow.png';
import keycloak from '../keycloak';

// Standard-Marker-Icons von Leaflet für den Vite-Bundler explizit registrieren
delete L.Icon.Default.prototype._getIconUrl;
L.Icon.Default.mergeOptions({
  iconRetinaUrl: markerIcon2x,
  iconUrl: markerIcon,
  shadowUrl: markerShadow,
});

// Referenzen auf DOM-Elemente, geladene Daten und Statusmeldungen
const mapContainer = ref(null);
const sportplaetze = ref([]);
const verfuegbareSportarten = ref([]);
const statusMeldung = ref('Lade Sportplätze...');
const fehlerMeldung = ref('');
const erfolgsMeldung = ref('');

// Filter-Zustände für Name, Sportart und Umkreissuche
const filterName = ref('');
const filterSportart = ref('');
const filterUmkreisAktiv = ref(false);
const filterRadiusKm = ref(5);

// Zustände und Eingabefelder für das Formular zum Einreichen neuer Sportplätze
const formOffen = ref(false);
const sendetFormular = ref(false);
const formular = ref({
  name: '',
  beschreibung: '',
  breitengrad: 48.7426,
  laengengrad: 9.3201,
  untergrund: '',
  beleuchtung: false,
  anzahlKoerbe: '',
  kostenlos: true,
  sportartIds: [],
});

// Interne Leaflet-Instanzen (nicht reaktiv, um Performance-Probleme zu vermeiden)
let map = null;
let markerLayer = null;
let umkreisKreis = null;
let vorschauMarker = null;

/**
 * Aktualisiert bei Bedarf das Keycloak-Token und gibt den Authorization-Header zurück.
 */
const authHeaderErstellen = async () => {
  const headers = {};
  if (keycloak.authenticated) {
    await keycloak.updateToken(30).catch(() => {});
    if (keycloak.token) {
      headers['Authorization'] = `Bearer ${keycloak.token}`;
    }
  }
  return headers;
};

/**
 * Lädt alle verfügbaren Sportarten vom Backend (GET /api/sportarten)
 * für das Filter-Dropdown und die Formular-Auswahl.
 */
const sportartenLaden = async () => {
  try {
    const headers = await authHeaderErstellen();
    const response = await fetch('/api/sportarten', { headers });
    if (response.ok) {
      verfuegbareSportarten.value = await response.json();
    }
  } catch (err) {
    console.error('Sportarten konnten nicht geladen werden:', err);
  }
};

/**
 * Lädt freigegebene Sportplätze (Status APPROVED) unter Berücksichtigung
 * der aktiven Filter vom Backend (GET /api/sportplaetze).
 */
const sportplaetzeLaden = async () => {
  fehlerMeldung.value = '';
  statusMeldung.value = 'Lade Sportplätze...';

  try {
    const headers = await authHeaderErstellen();
    const params = new URLSearchParams();

    // Optionale Suchparameter anhängen
    if (filterName.value.trim()) {
      params.append('name', filterName.value.trim());
    }
    if (filterSportart.value) {
      params.append('sportart', filterSportart.value);
    }

    // Umkreissuche nutzt die aktuelle Kartenmitte und rechnet Kilometer in Meter um
    if (filterUmkreisAktiv.value && map) {
      const zentrum = map.getCenter();
      const radiusMeter = Number(filterRadiusKm.value) * 1000;
      params.append('breitengrad', zentrum.lat.toFixed(6));
      params.append('laengengrad', zentrum.lng.toFixed(6));
      params.append('radius', String(radiusMeter));
      umkreisZeichnen(zentrum, radiusMeter);
    } else if (umkreisKreis) {
      umkreisKreis.remove();
      umkreisKreis = null;
    }

    const query = params.toString() ? `?${params.toString()}` : '';
    const response = await fetch(`/api/sportplaetze${query}`, { headers });

    if (response.status === 401) {
      statusMeldung.value = '';
      fehlerMeldung.value = 'Bitte logge dich oben rechts ein, um Sportplätze zu laden.';
      return;
    }

    if (!response.ok) {
      throw new Error(`Serverfehler (${response.status})`);
    }

    const daten = await response.json();
    sportplaetze.value = daten;
    markerAktualisieren(daten);

    if (daten.length === 0) {
      statusMeldung.value = 'Keine freigegebenen (APPROVED) Sportplätze gefunden.';
    } else {
      statusMeldung.value = `${daten.length} Sportplatz/Sportplätze gefunden.`;
    }
  } catch (err) {
    statusMeldung.value = '';
    fehlerMeldung.value = `Fehler beim Laden: ${err.message}`;
  }
};

/**
 * Setzt alle Suchfilter auf die Standardwerte zurück und lädt alle Plätze neu.
 */
const filterZuruecksetzen = () => {
  filterName.value = '';
  filterSportart.value = '';
  filterUmkreisAktiv.value = false;
  filterRadiusKm.value = 5;
  sportplaetzeLaden();
};

/**
 * Zeichnet oder aktualisiert den Suchradius als blauen Kreis auf der Karte.
 */
const umkreisZeichnen = (zentrum, radiusMeter) => {
  if (umkreisKreis) {
    umkreisKreis.remove();
  }
  umkreisKreis = L.circle(zentrum, {
    radius: radiusMeter,
    color: '#2563eb',
    fillColor: '#3b82f6',
    fillOpacity: 0.1,
    weight: 2,
  }).addTo(map);
};

/**
 * Entfernt alte Marker und setzt für jeden geladenen Sportplatz einen Marker
 * samt Info-Popup auf die Karte.
 */
const markerAktualisieren = (liste) => {
  if (!markerLayer) return;
  markerLayer.clearLayers();

  liste.forEach((platz) => {
    const sportartenText = platz.sportarten?.length ? platz.sportarten.join(', ') : 'Keine Angabe';
    const popupHtml = `
      <div style="min-width: 190px;">
        <h3 style="margin: 0 0 6px 0; font-size: 1rem;">${platz.name}</h3>
        <p style="margin: 0 0 6px 0; color: #334155;"><strong>Sportarten:</strong> ${sportartenText}</p>
        ${platz.beschreibung ? `<p style="margin: 0 0 6px 0;">${platz.beschreibung}</p>` : ''}
        <ul style="margin: 0; padding-left: 16px; font-size: 0.85rem; color: #475569;">
          ${platz.untergrund ? `<li>Untergrund: ${platz.untergrund}</li>` : ''}
          ${platz.beleuchtung !== null ? `<li>Beleuchtung: ${platz.beleuchtung ? 'Ja' : 'Nein'}</li>` : ''}
          ${platz.anzahlKoerbe !== null ? `<li>Körbe: ${platz.anzahlKoerbe}</li>` : ''}
          ${platz.kostenlos !== null ? `<li>Kostenlos: ${platz.kostenlos ? 'Ja' : 'Nein'}</li>` : ''}
        </ul>
      </div>
    `;

    L.marker([platz.breitengrad, platz.laengengrad])
      .bindPopup(popupHtml)
      .addTo(markerLayer);
  });
};

/**
 * Öffnet oder schließt das Eingabeformular und verwaltet den grünen Vorschau-Marker.
 */
const formularUmschalten = () => {
  formOffen.value = !formOffen.value;
  fehlerMeldung.value = '';
  erfolgsMeldung.value = '';

  if (formOffen.value && map) {
    const zentrum = map.getCenter();
    formular.value.breitengrad = Number(zentrum.lat.toFixed(6));
    formular.value.laengengrad = Number(zentrum.lng.toFixed(6));
    vorschauMarkerSetzen(formular.value.breitengrad, formular.value.laengengrad);
  } else if (vorschauMarker) {
    vorschauMarker.remove();
    vorschauMarker = null;
  }
};

/**
 * Setzt oder verschiebt den grünen Punkt für den neu einzutragenden Standort.
 */
const vorschauMarkerSetzen = (lat, lng) => {
  if (!map) return;
  if (vorschauMarker) {
    vorschauMarker.setLatLng([lat, lng]);
  } else {
    vorschauMarker = L.circleMarker([lat, lng], {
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

/**
 * Validiert das Formular und sendet den neuen Sportplatz per POST /api/sportplaetze
 * an das Backend (wird dort zunächst mit Status PENDING angelegt).
 */
const sportplatzEinreichen = async () => {
  fehlerMeldung.value = '';
  erfolgsMeldung.value = '';

  if (!keycloak.authenticated) {
    fehlerMeldung.value = 'Bitte logge dich zuerst ein, um einen Sportplatz einzureichen.';
    return;
  }

  if (formular.value.sportartIds.length === 0) {
    fehlerMeldung.value = 'Bitte wähle mindestens eine Sportart aus.';
    return;
  }

  sendetFormular.value = true;
  try {
    const headers = await authHeaderErstellen();
    headers['Content-Type'] = 'application/json';

    // Datenstruktur entsprechend SportplatzService.SportplatzAnfrage aufbauen
    const payload = {
      name: formular.value.name.trim(),
      beschreibung: formular.value.beschreibung.trim() || null,
      breitengrad: Number(formular.value.breitengrad),
      laengengrad: Number(formular.value.laengengrad),
      untergrund: formular.value.untergrund.trim() || null,
      beleuchtung: formular.value.beleuchtung,
      anzahlKoerbe:
        formular.value.anzahlKoerbe !== '' && formular.value.anzahlKoerbe !== null
          ? Number(formular.value.anzahlKoerbe)
          : null,
      kostenlos: formular.value.kostenlos,
      sportartIds: formular.value.sportartIds,
    };

    const response = await fetch('/api/sportplaetze', {
      method: 'POST',
      headers,
      body: JSON.stringify(payload),
    });

    if (!response.ok) {
      const text = await response.text();
      throw new Error(text || `Fehler (${response.status})`);
    }

    erfolgsMeldung.value =
      'Sportplatz eingereicht! Er hat den Status PENDING und erscheint auf der Karte, sobald ein Admin ihn freigibt.';

    // Formularfelder nach erfolgreichem Speichern zurücksetzen
    formular.value.name = '';
    formular.value.beschreibung = '';
    formular.value.untergrund = '';
    formular.value.anzahlKoerbe = '';
    formular.value.sportartIds = [];
    formOffen.value = false;

    if (vorschauMarker) {
      vorschauMarker.remove();
      vorschauMarker = null;
    }
  } catch (err) {
    fehlerMeldung.value = `Speichern fehlgeschlagen: ${err.message}`;
  } finally {
    sendetFormular.value = false;
  }
};

/**
 * Initialisiert die Leaflet-Karte nach dem Laden der Komponente,
 * registriert den Karten-Klick für Koordinaten und lädt Initialdaten.
 */
onMounted(() => {
  // Startansicht auf Esslingen am Neckar zentrieren
  map = L.map(mapContainer.value).setView([48.7426, 9.3201], 13);

  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution: '&copy; OpenStreetMap-Mitwirkende',
  }).addTo(map);

  markerLayer = L.layerGroup().addTo(map);

  // Bei geöffnetem Formular übernimmt ein Klick auf die Karte die Koordinaten
  map.on('click', (e) => {
    if (formOffen.value) {
      formular.value.breitengrad = Number(e.latlng.lat.toFixed(6));
      formular.value.laengengrad = Number(e.latlng.lng.toFixed(6));
      vorschauMarkerSetzen(formular.value.breitengrad, formular.value.laengengrad);
    }
  });

  sportartenLaden();
  sportplaetzeLaden();
});
</script>

<template>
  <div class="map-wrapper">
    <!-- Filter- und Aktionsleiste oberhalb der Karte -->
    <div class="toolbar">
      <div class="filters">
        <input
          v-model="filterName"
          type="text"
          placeholder="Nach Name suchen..."
          class="input"
          @keyup.enter="sportplaetzeLaden"
        />

        <select v-model="filterSportart" class="input" @change="sportplaetzeLaden">
          <option value="">Alle Sportarten</option>
          <option
            v-for="s in verfuegbareSportarten"
            :key="s.id"
            :value="s.bezeichnung || s.name"
          >
            {{ s.bezeichnung || s.name }}
          </option>
        </select>

        <label class="checkbox-label">
          <input type="checkbox" v-model="filterUmkreisAktiv" @change="sportplaetzeLaden" />
          Umkreis (Kartenmitte):
        </label>
        <input
          v-if="filterUmkreisAktiv"
          v-model.number="filterRadiusKm"
          type="number"
          min="1"
          max="100"
          class="input radius-input"
          @change="sportplaetzeLaden"
        />
        <span v-if="filterUmkreisAktiv" class="unit">km</span>

        <button @click="sportplaetzeLaden" class="btn btn-primary">Suchen</button>
        <button @click="filterZuruecksetzen" class="btn btn-light">Zurücksetzen</button>
      </div>

      <!-- Button zum Einblenden des Eingabeformulars (nur für eingeloggte Nutzer) -->
      <button v-if="keycloak.authenticated" @click="formularUmschalten" class="btn btn-success">
        {{ formOffen ? 'Abbrechen' : '+ Sportplatz eintragen' }}
      </button>
    </div>

    <!-- Status-, Erfolgs- und Fehlermeldungen -->
    <div class="status-bar">
      <span v-if="fehlerMeldung" class="error-text">{{ fehlerMeldung }}</span>
      <span v-else-if="erfolgsMeldung" class="success-text">{{ erfolgsMeldung }}</span>
      <span v-else class="info-text">{{ statusMeldung }}</span>
    </div>

    <!-- Hauptbereich: Interaktive Karte links, optionales Eingabeformular rechts -->
    <div class="main-area">
      <div ref="mapContainer" class="map-container"></div>

      <aside v-if="formOffen" class="side-panel">
        <h2>Neuen Sportplatz eintragen</h2>
        <p class="hint">Tipp: Klicke einfach auf die Karte, um den Standort zu setzen.</p>

        <form @submit.prevent="sportplatzEinreichen" class="form-grid">
          <label>
            Name *
            <input v-model="formular.name" type="text" required maxlength="150" class="input" />
          </label>

          <label>
            Beschreibung
            <textarea v-model="formular.beschreibung" rows="2" class="input"></textarea>
          </label>

          <div class="coord-row">
            <label>
              Breitengrad *
              <input
                v-model.number="formular.breitengrad"
                type="number"
                step="any"
                required
                class="input"
              />
            </label>
            <label>
              Längengrad *
              <input
                v-model.number="formular.laengengrad"
                type="number"
                step="any"
                required
                class="input"
              />
            </label>
          </div>

          <div class="sportarten-box">
            <span class="field-title">Sportarten *</span>
            <p v-if="verfuegbareSportarten.length === 0" class="warn-small">
              Hinweis: In der Datenbank sind noch keine Sportarten hinterlegt (Tabelle <code>sportart</code> ist leer).
            </p>
            <div v-else class="sportarten-list">
              <label v-for="s in verfuegbareSportarten" :key="s.id" class="checkbox-label">
                <input type="checkbox" :value="s.id" v-model="formular.sportartIds" />
                {{ s.bezeichnung || s.name }}
              </label>
            </div>
          </div>

          <label>
            Untergrund
            <input
              v-model="formular.untergrund"
              type="text"
              placeholder="z. B. Tartan, Rasen, Asphalt"
              maxlength="100"
              class="input"
            />
          </label>

          <label>
            Anzahl Körbe (optional)
            <input v-model="formular.anzahlKoerbe" type="number" min="0" class="input" />
          </label>

          <div class="toggle-row">
            <label class="checkbox-label">
              <input type="checkbox" v-model="formular.beleuchtung" />
              Beleuchtung vorhanden
            </label>
            <label class="checkbox-label">
              <input type="checkbox" v-model="formular.kostenlos" />
              Kostenlos nutzbar
            </label>
          </div>

          <button type="submit" :disabled="sendetFormular" class="btn btn-success submit-btn">
            {{ sendetFormular ? 'Wird gespeichert...' : 'Sportplatz einreichen' }}
          </button>
        </form>
      </aside>
    </div>
  </div>
</template>

<style scoped>
/* Layout der Karten-Komponente */
.map-wrapper {
  flex: 1;
  display: flex;
  flex-direction: column;
  height: 100%;
}

/* Filter- und Aktionsleiste */
.toolbar {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 0.75rem;
  padding: 0.65rem 1.5rem;
  background-color: #f8fafc;
  border-bottom: 1px solid #cbd5e1;
}

.filters {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.5rem;
}

.input {
  padding: 0.4rem 0.65rem;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  font-size: 0.9rem;
  width: 100%;
}

.filters .input {
  width: auto;
}

.radius-input {
  width: 65px !important;
}

.unit {
  font-size: 0.85rem;
  color: #475569;
}

.checkbox-label {
  display: flex;
  align-items: center;
  gap: 0.35rem;
  font-size: 0.9rem;
  color: #1e293b;
  cursor: pointer;
}

/* Schaltflächen */
.btn {
  padding: 0.42rem 0.85rem;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-weight: 600;
  font-size: 0.88rem;
}

.btn-primary {
  background-color: #2563eb;
  color: white;
}

.btn-light {
  background-color: #e2e8f0;
  color: #1e293b;
}

.btn-success {
  background-color: #10b981;
  color: white;
}

/* Statusleiste */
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

/* Hauptbereich (Karte + Seitenpanel) */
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

/* Formular-Seitenleiste */
.side-panel {
  width: 360px;
  max-width: 100%;
  background-color: #ffffff;
  border-left: 1px solid #cbd5e1;
  padding: 1.25rem;
  overflow-y: auto;
}

.side-panel h2 {
  margin: 0 0 0.25rem 0;
  font-size: 1.15rem;
  color: #0f172a;
}

.hint {
  margin: 0 0 1rem 0;
  font-size: 0.82rem;
  color: #475569;
}

.form-grid {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}

.form-grid label {
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
  font-size: 0.85rem;
  font-weight: 600;
  color: #334155;
}

.coord-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.5rem;
}

.sportarten-box {
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
}

.field-title {
  font-size: 0.85rem;
  font-weight: 600;
  color: #334155;
}

.sportarten-list {
  display: flex;
  flex-wrap: wrap;
  gap: 0.65rem;
  padding: 0.5rem;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
}

.warn-small {
  margin: 0;
  font-size: 0.8rem;
  color: #b45309;
  background-color: #fef3c7;
  padding: 0.45rem;
  border-radius: 5px;
}

.toggle-row {
  display: flex;
  flex-direction: column;
  gap: 0.4rem;
}

.submit-btn {
  margin-top: 0.4rem;
  padding: 0.6rem;
}
</style>