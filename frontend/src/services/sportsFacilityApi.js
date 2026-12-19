import keycloak from '../keycloak';

/**
 * Refreshes the Keycloak token if needed and builds the Authorization header.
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
 * Fetches all available sports from the backend (GET /api/sportarten).
 */
export async function fetchSports() {
  const headers = await createAuthHeader();
  const response = await fetch('/api/sportarten', { headers });

  if (!response.ok) {
    throw new Error(`Sportarten konnten nicht geladen werden (${response.status})`);
  }
  return response.json();
}

/**
 * Fetches approved sports facilities (status APPROVED) using optional filter criteria.
 */
export async function fetchSportsFacilities({ name, sport, latitude, longitude, radius } = {}) {
  const headers = await createAuthHeader();
  const params = new URLSearchParams();

  if (name) params.append('name', name);
  if (sport) params.append('sport', sport);
  if (latitude != null && longitude != null && radius != null) {
    params.append('latitude', Number(latitude).toFixed(6));
    params.append('longitude', Number(longitude).toFixed(6));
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
 * Submits a new sports facility to the backend (POST /api/sportplaetze).
 */
export async function createSportsFacility(payload) {
  const headers = await createAuthHeader();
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
