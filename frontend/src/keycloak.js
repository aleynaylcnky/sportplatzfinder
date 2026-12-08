import Keycloak from 'keycloak-js';

const keycloak = new Keycloak({
  url: 'http://localhost:8081',
  realm: 'sportplatzfinder',
  clientId: 'sportplatzfinder-frontend',
});

export default keycloak;