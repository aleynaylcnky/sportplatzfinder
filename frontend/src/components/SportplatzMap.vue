<script setup>
import { onMounted, ref } from 'vue';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import markerIcon2x from 'leaflet/dist/images/marker-icon-2x.png';
import markerIcon from 'leaflet/dist/images/marker-icon.png';
import markerShadow from 'leaflet/dist/images/marker-shadow.png';
import keycloak from '../keycloak';
import { ladeSportarten, ladeSportplaetze } from '../services/sportplatzApi';
import FilterLeiste from './FilterLeiste.vue';
import SportplatzFormular from './SportplatzFormular.vue';

// Standard-Marker-Icons von Leaflet für den Vite-Bundler registrieren
delete L.Icon.Default.prototype._getIconUrl;
L.Icon.Default.mergeOptions({
  iconRetinaUrl: markerIcon2x,
  iconUrl: markerIcon,
  shadowUrl: markerShadow,
});

// UI- und Anwendungszustände
const mapContainer = ref(null);
const verfuegbareSportarten = ref([]);
const statusMeldung = ref('Lade Sportplätze...');
const fehlerMeldung = ref('');
const erfolgsMeldung = ref('');
const formOffen = ref(false);
const ausgewaehlteKoordinaten = ref({ breitengrad: 48.7426, laengengrad: 9.3201 });

// Nicht-reaktive Leaflet-Instanzen
let map = null;
let markerLayer = null;
let umkreisKreis = null;
let vorschauMarker = null;

/**
 * Lädt Sportplätze über den API-Service und aktualisiert Marker sowie Suchkreis.
 */
const sportplaetzeAktualisieren = async (filter = {}) => {
  fehlerMeldung.value = '';
  statusMeldung.value = 'Lade Sportplätze...';

  try {
    const anfrageParams = {
      name: filter.name || '',
      sportart: filter.sportart || '',
    };

    // Umkreissuche nutzt die aktuelle Kartenmitte (Umrechnung km -> Meter)
    if (filter.umkreisAktiv && map) {
      const zentrum = map.getCenter();
      const radiusMeter = filter.radiusKm * 1000;
      anfrageParams.breitengrad = zentrum.lat;
      anfrageParams.laengengrad = zentrum.lng;
      anfrageParams.radius = radiusMeter;
      umkreisZeichnen(zentrum, radiusMeter);
    } else if (umkreisKreis) {
      umkreisKreis.remove();
      umkreisKreis = null;
    }

    const daten = await ladeSportplaetze(anfrageParams);
    markerAktualisieren(daten);

    statusMeldung.value =
      daten.length === 0
        ? 'Keine freigegebenen (APPROVED) Sportplätze gefunden.'
        : `${daten.length} Sportplatz/Sportplätze gefunden.`;
  } catch (err) {
    statusMeldung.value = '';
    fehlerMeldung.value = err.message;
  }
};

/**
 * Zeichnet oder aktualisiert den blauen Suchradius auf der Karte.
 */
const umkreisZeichnen = (zentrum, radiusMeter) => {
  if (umkreisKreis) umkreisKreis.remove();
  umkreisKreis = L.circle(zentrum, {
    radius: radiusMeter,
    color: '#2563eb',
    fillColor: '#3b82f6',
    fillOpacity: 0.1,
    weight: 2,
  }).addTo(map);
};

/**
 * Erneuert alle Sportplatz-Marker samt Info-Popup auf der Karte.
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
    vorschauMarkerSetzen(Number(zentrum.lat.toFixed(6)), Number(zentrum.lng.toFixed(6)));
  } else {
    vorschauMarkerEntfernen();
  }
};

const vorschauMarkerSetzen = (lat, lng) => {
  if (!map || Number.isNaN(lat) || Number.isNaN(lng)) return;
  ausgewaehlteKoordinaten.value = { breitengrad: lat, laengengrad: lng };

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

const vorschauMarkerEntfernen = () => {
  if (vorschauMarker) {
    vorschauMarker.remove();
    vorschauMarker = null;
  }
};

// Reagiert auf erfolgreiches Einreichen im Kind-Formular
const handleFormularEingereicht = (nachricht) => {
  fehlerMeldung.value = '';
  erfolgsMeldung.value = nachricht;
  formOffen.value = false;
  vorschauMarkerEntfernen();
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
    if (formOffen.value) {
      vorschauMarkerSetzen(Number(e.latlng.lat.toFixed(6)), Number(e.latlng.lng.toFixed(6)));
    }
  });

  try {
    verfuegbareSportarten.value = await ladeSportarten();
  } catch (err) {
    console.error(err);
  }

  sportplaetzeAktualisieren();
});
</script>

<template>
  <div class="map-wrapper">
    <FilterLeiste
      :sportarten="verfuegbareSportarten"
      :is-authenticated="Boolean(keycloak.authenticated)"
      :form-offen="formOffen"
      @suchen="sportplaetzeAktualisieren"
      @formular-umschalten="formularUmschalten"
    />

    <div class="status-bar">
      <span v-if="fehlerMeldung" class="error-text">{{ fehlerMeldung }}</span>
      <span v-else-if="erfolgsMeldung" class="success-text">{{ erfolgsMeldung }}</span>
      <span v-else class="info-text">{{ statusMeldung }}</span>
    </div>

    <div class="main-area">
      <div ref="mapContainer" class="map-container"></div>

      <SportplatzFormular
        v-if="formOffen"
        :sportarten="verfuegbareSportarten"
        :breitengrad="ausgewaehlteKoordinaten.breitengrad"
        :laengengrad="ausgewaehlteKoordinaten.laengengrad"
        @koordinaten-geaendert="({ breitengrad, laengengrad }) => vorschauMarkerSetzen(breitengrad, laengengrad)"
        @eingereicht="handleFormularEingereicht"
        @fehler="(msg) => (fehlerMeldung = msg)"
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