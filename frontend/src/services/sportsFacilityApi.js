import keycloak from '../keycloak';

/**
 * Refreshes the Keycloak token if needed and builds the Authorization header.
 */
async function createAuthHeader() {
  const headers = {};
  if (keycloak.authenticated) {
    try {
      await keycloak.updateToken(30);
    } catch {
      // Token could not be refreshed; fall back to existing token or anonymous request
    }
    if (keycloak.token) {
      headers['Authorization'] = `Bearer ${keycloak.token}`;
    }
  }
  return headers;
}

/**
 * Extracts a readable German error message from the backend JSON error format.
 */
async function parseErrorMessage(response, fallbackMessage) {
  try {
    const text = await response.text();
    if (!text) return fallbackMessage;
    const data = JSON.parse(text);
    if (data.fieldErrors && Object.keys(data.fieldErrors).length > 0) {
      const details = Object.entries(data.fieldErrors)
        .map(([field, msg]) => `${field}: ${msg}`)
        .join(', ');
      return data.message ? `${data.message} (${details})` : details;
    }
    return data.message || text;
  } catch {
    return fallbackMessage;
  }
}

/**
 * Generic request helper that attaches auth headers and handles HTTP errors uniformly.
 */
async function request(url, { method = 'GET', body, isJson = true, fallbackError } = {}) {
  const headers = await createAuthHeader();
  const options = { method, headers };

  if (body !== undefined) {
    if (isJson) {
      headers['Content-Type'] = 'application/json';
      options.body = JSON.stringify(body);
    } else {
      options.body = body;
    }
  }

  const response = await fetch(url, options);

  if (response.status === 401) {
    throw new Error('Bitte logge dich ein, um diese Aktion auszuführen.');
  }
  if (!response.ok) {
    const message = await parseErrorMessage(
      response,
      fallbackError || `Serverfehler (${response.status})`
    );
    throw new Error(message);
  }

  if (response.status === 204) {
    return null;
  }

  const text = await response.text();
  return text ? JSON.parse(text) : null;
}

// ---------- Sports ----------

/** Fetches all available sports (GET /api/sportarten). */
export function fetchSports() {
  return request('/api/sportarten', {
    fallbackError: 'Sportarten konnten nicht geladen werden.',
  });
}

// ---------- Sports Facilities ----------

/** Fetches approved sports facilities using optional filter criteria. */
export function fetchSportsFacilities({ name, sport, latitude, longitude, radius } = {}) {
  const params = new URLSearchParams();

  if (name) params.append('name', name);
  if (sport) params.append('sport', sport);
  if (latitude != null && longitude != null && radius != null) {
    params.append('latitude', Number(latitude).toFixed(6));
    params.append('longitude', Number(longitude).toFixed(6));
    params.append('radius', String(radius));
  }

  const query = params.toString() ? `?${params.toString()}` : '';
  return request(`/api/sportplaetze${query}`, {
    fallbackError: 'Sportplätze konnten nicht geladen werden.',
  });
}

/** Fetches details and rating statistics for a single approved facility. */
export function fetchSportsFacilityDetails(id) {
  return request(`/api/sportplaetze/${id}`, {
    fallbackError: 'Sportplatz-Details konnten nicht geladen werden.',
  });
}

/** Submits a new sports facility (POST /api/sportplaetze). */
export function createSportsFacility(payload) {
  return request('/api/sportplaetze', {
    method: 'POST',
    body: payload,
    fallbackError: 'Sportplatz konnte nicht gespeichert werden.',
  });
}

// ---------- Photos ----------

/** Lists photo metadata for a sports facility (GET /api/sportplaetze/{id}/fotos). */
export function fetchPhotos(sportsFacilityId) {
  return request(`/api/sportplaetze/${sportsFacilityId}/fotos`, {
    fallbackError: 'Fotos konnten nicht geladen werden.',
  });
}

/** Uploads a single image file for a sports facility (POST /api/sportplaetze/{id}/fotos). */
export function uploadPhoto(sportsFacilityId, file) {
  const formData = new FormData();
  formData.append('file', file);

  return request(`/api/sportplaetze/${sportsFacilityId}/fotos`, {
    method: 'POST',
    body: formData,
    isJson: false,
    fallbackError: `Foto "${file.name}" konnte nicht hochgeladen werden.`,
  });
}

/** Deletes a photo by ID (DELETE /api/fotos/{photoId}). */
export function deletePhoto(photoId) {
  return request(`/api/fotos/${photoId}`, {
    method: 'DELETE',
    fallbackError: 'Foto konnte nicht gelöscht werden.',
  });
}

// ---------- Reviews ----------

/** Lists all reviews for a sports facility. */
export function fetchReviews(sportsFacilityId) {
  return request(`/api/sportplaetze/${sportsFacilityId}/bewertungen`, {
    fallbackError: 'Bewertungen konnten nicht geladen werden.',
  });
}

/** Creates a new review for an approved sports facility. */
export function createReview(sportsFacilityId, payload) {
  return request(`/api/sportplaetze/${sportsFacilityId}/bewertungen`, {
    method: 'POST',
    body: payload,
    fallbackError: 'Bewertung konnte nicht gespeichert werden.',
  });
}

/** Updates an existing review (author only). */
export function updateReview(sportsFacilityId, reviewId, payload) {
  return request(`/api/sportplaetze/${sportsFacilityId}/bewertungen/${reviewId}`, {
    method: 'PUT',
    body: payload,
    fallbackError: 'Bewertung konnte nicht aktualisiert werden.',
  });
}

/** Deletes a review (author or admin). */
export function deleteReview(sportsFacilityId, reviewId) {
  return request(`/api/sportplaetze/${sportsFacilityId}/bewertungen/${reviewId}`, {
    method: 'DELETE',
    fallbackError: 'Bewertung konnte nicht gelöscht werden.',
  });
}

// ---------- Correction Reports ----------

/** Submits a correction report for an approved sports facility. */
export function createCorrectionReport(sportsFacilityId, description) {
  return request(`/api/sportplaetze/${sportsFacilityId}/korrekturmeldungen`, {
    method: 'POST',
    body: { description },
    fallbackError: 'Korrekturmeldung konnte nicht gesendet werden.',
  });
}

/** Lists the current user's own correction reports. */
export function fetchOwnCorrectionReports() {
  return request('/api/korrekturmeldungen', {
    fallbackError: 'Eigene Korrekturmeldungen konnten nicht geladen werden.',
  });
}

// ---------- Admin Endpoints ----------

/** Lists all sports facilities, optionally filtered by status (admin only). */
export function fetchAdminSportsFacilities(status) {
  const query = status ? `?status=${encodeURIComponent(status)}` : '';
  return request(`/api/admin/sportplaetze${query}`, {
    fallbackError: 'Sportplätze konnten nicht geladen werden.',
  });
}

/** Updates a sports facility's status (admin only). */
export function updateSportsFacilityStatus(id, status) {
  return request(`/api/admin/sportplaetze/${id}/status`, {
    method: 'PATCH',
    body: { status },
    fallbackError: 'Status konnte nicht aktualisiert werden.',
  });
}

/** Updates an existing sports facility (admin only). */
export function updateSportsFacility(id, payload) {
  return request(`/api/admin/sportplaetze/${id}`, {
    method: 'PUT',
    body: payload,
    fallbackError: 'Sportplatz konnte nicht aktualisiert werden.',
  });
}

/** Permanently deletes a sports facility (admin only). */
export function deleteSportsFacility(id) {
  return request(`/api/admin/sportplaetze/${id}`, {
    method: 'DELETE',
    fallbackError: 'Sportplatz konnte nicht gelöscht werden.',
  });
}

/** Lists all correction reports, optionally filtered by status (admin only). */
export function fetchAdminCorrectionReports(status) {
  const query = status ? `?status=${encodeURIComponent(status)}` : '';
  return request(`/api/admin/korrekturmeldungen${query}`, {
    fallbackError: 'Korrekturmeldungen konnten nicht geladen werden.',
  });
}

/** Updates a correction report's status (admin only). */
export function updateCorrectionReportStatus(reportId, status) {
  return request(`/api/admin/korrekturmeldungen/${reportId}/status`, {
    method: 'PATCH',
    body: { status },
    fallbackError: 'Status der Korrekturmeldung konnte nicht aktualisiert werden.',
  });
}

/** Deletes a correction report (admin only). */
export function deleteCorrectionReport(reportId) {
  return request(`/api/admin/korrekturmeldungen/${reportId}`, {
    method: 'DELETE',
    fallbackError: 'Korrekturmeldung konnte nicht gelöscht werden.',
  });
}
