import { UserManager, WebStorageStateStore } from 'oidc-client-ts';
import { config } from '../config';

export const userManager = new UserManager({
  authority: config.authority,
  client_id: config.clientId,
  redirect_uri: window.location.origin + '/callback',
  post_logout_redirect_uri: window.location.origin,
  response_type: 'code',
  scope: 'openid profile',
  userStore: new WebStorageStateStore({ store: window.sessionStorage }),
});
