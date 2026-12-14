import keycloak from '../keycloak';

/**
 * Aktualisiert bei Bedarf das Keycloak-Token und erstellt den Authorization-Header.
 */
async function erstelleAuthHeader() {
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
 * Lädt alle verfügbaren Sportarten vom Backend (GET /api/sportarten).
 */
export async function ladeSportarten() {
  const headers = await erstelleAuthHeader();
  const response = await fetch('/api/sportarten', { headers });

  if (!response.ok) {
    throw new Error(`Sportarten konnten nicht geladen werden (${response.status})`);
  }
  return response.json();
}

/**
 * Lädt freigegebene Sportplätze (Status APPROVED) anhand optionaler Filterkriterien.
 */
export async function ladeSportplaetze({ name, sportart, breitengrad, laengengrad, radius } = {}) {
  const headers = await erstelleAuthHeader();
  const params = new URLSearchParams();

  if (name) params.append('name', name);
  if (sportart) params.append('sportart', sportart);
  if (breitengrad != null && laengengrad != null && radius != null) {
    params.append('breitengrad', Number(breitengrad).toFixed(6));
    params.append('laengengrad', Number(laengengrad).toFixed(6));
    params.append('radius', String(radius));
  }

  const query = params.toString() ? `?${params.toString()}` : '';
  const response = await fetch(`/api/sportplaetze${query}`, { headers });

  if (response.status === 401) {
    throw new Error('Bitte logge dich oben rechts ein, um Sportplätze zu laden.');
  }
  if (!response.ok) {
    throw new Error(`Serverfehler (${response.status})`);
  }

  return response.json();
}

/**
 * Sendet einen neuen Sportplatz an das Backend (POST /api/sportplaetze).
 */
export async function erstelleSportplatz(payload) {
  const headers = await erstelleAuthHeader();
  headers['Content-Type'] = 'application/json';

  const response = await fetch('/api/sportplaetze', {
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