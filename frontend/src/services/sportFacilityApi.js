import keycloak from '../keycloak';

/**
 * Aktualisiert bei Bedarf das Keycloak-Token und erstellt den Authorization-Header.
 */
async function createAuthHeader() {
  const headers = {};
  if (keycloak.authenticated) {
    await keycloak.updateToken(30).catch(() => {});
    if (keycloak.token) {
      headers['Authorization'] = `Bearer ${keycloak.token}`;
    }
  }
  return headers;
}

/**
 * Lädt alle verfügbaren Sportarten vom Backend (GET /api/sport-types).
 */
export async function loadSportTypes() {
  const headers = await createAuthHeader();
  const response = await fetch('/api/sport-types', { headers });

  if (!response.ok) {
    throw new Error(`Sportarten konnten nicht geladen werden (${response.status})`);
  }
  return response.json();
}

/**
 * Lädt freigegebene Sportplätze (Status APPROVED) anhand optionaler Filterkriterien.
 */
export async function loadSportFacilities({ name, sportType, latitude, longitude, radius } = {}) {
  const headers = await createAuthHeader();
  const params = new URLSearchParams();

  if (name) params.append('name', name);
  if (sportType) params.append('sportType', sportType);
  if (latitude != null && longitude != null && radius != null) {
    params.append('latitude', Number(latitude).toFixed(6));
    params.append('longitude', Number(longitude).toFixed(6));
    params.append('radius', String(radius));
  }

  const query = params.toString() ? `?${params.toString()}` : '';
  const response = await fetch(`/api/sport-facilities${query}`, { headers });

  if (response.status === 401) {
    throw new Error('Bitte logge dich oben rechts ein, um Sportplätze zu laden.');
  }
  if (!response.ok) {
    throw new Error(`Serverfehler (${response.status})`);
  }

  return response.json();
}

/**
 * Sendet einen neuen Sportplatz an das Backend (POST /api/sport-facilities).
 */
export async function createSportFacility(payload) {
  const headers = await createAuthHeader();
  headers['Content-Type'] = 'application/json';

  const response = await fetch('/api/sport-facilities', {
    method: 'POST',
    headers,
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    const text = await response.text();
    throw new Error(text || `Fehler (${response.status})`);
  }

  const text = await response.text();
  return text ? JSON.parse(text) : null;
}
