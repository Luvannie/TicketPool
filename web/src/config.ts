export const config = {
  authority: import.meta.env.VITE_OIDC_AUTHORITY ?? 'http://localhost:8180/realms/ticketpool',
  clientId: 'ticketpool-web',
};
