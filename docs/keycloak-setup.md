# Keycloak Setup

This guide describes the manual Keycloak configuration required by the Inventory Management REST API.
It assumes that Keycloak is running and that a permanent administrator account has been created, as described in the main README.

## 1. Create the Application Realm

Sign in to the Keycloak Admin Console and create a new realm:

- **Realm name:** `inventory`
- **Enabled:** On

Under **Realm Settings → Login**, configure:

- **User registration:** Off
- **Login with email:** On

The remaining login settings can retain their defaults.

## 2. Configure the `inventory-cli` Client

This client is used by Swagger UI to obtain access tokens through OAuth 2.0 Device Authorization Grant.
Navigate to **Clients → Create client** and configure:

- **Client type:** OpenID Connect
- **Client ID:** `inventory-cli`

Under the client settings, configure:

- **Client authentication:** Off (Public client)
- **Authorization:** Off
- **Standard Flow:** Off
- **Direct Access Grants:** Off
- **Implicit Flow:** Off
- **OAuth 2.0 Device Authorization Grant:** On
- **PKCE method:** S256

The Device Authorization Grant allows users to authenticate through a separate browser using a user code provided by the application.
The PKCE method is retained as part of the client configuration. However, the Device Authorization Grant itself uses device and user codes rather than the authorization-code exchange protected by PKCE.

## 3. Configure the `inventory-api` Client

Create another OpenID Connect client:

- **Client ID:** `inventory-api`

This client represents the protected API and contains the application-specific client roles.
Under **Clients → inventory-api → Roles**, create the following client roles:

- **`ADMIN`:** Administrative operations
- **`INVENTORY_MANAGER`:** Inventory management operations
- **`VIEWER`:** Read-only operations

Keep the roles non-composite.
These are client roles, not realm roles.

## 4. Create an Application User

Navigate to **Users → Add user** in the `inventory` realm.
Create an application user and enable the account.
Under the **Credentials** tab, set a password for the user. For an account intended for regular use, disable the Temporary option.
Assign an application client role:

1. Open the user's **Role mapping** tab.
2. Select **Assign role**.
3. Filter by client roles.
4. Select the appropriate role from `inventory-api`.
5. Confirm the assignment.

Assign the role corresponding to the user's intended access level.

## 5. Verify JWT Token Requirements

The Spring Security Resource Server validates the JWT issuer and audience.

### Issuer (`iss`)

The issuer identifies the Keycloak realm that issued the token.
Retrieve the OpenID Connect Discovery document for the `inventory` realm using the Keycloak base address configured in `compose.yaml`:

`<Keycloak base URL>/realms/inventory/.well-known/openid-configuration`

Check the `issuer` property in the returned document.
The `KEYCLOAK_ISSUER_URI` environment variable used by the Spring Boot application must match this value exactly.

### Audience (`aud`)

The API expects issued access tokens to contain `inventory-api` in the `aud` claim.
Keycloak includes an Audience Resolve protocol mapper in its default `roles` client scope. This scope is assigned by default to realm clients.
The Audience Resolve mapper adds the client identifier to the token audience when the user has at least one client role from that client available in the token.
In this configuration, the assigned role from `inventory-api` results in `inventory-api` being included in the audience.
No additional audience mapper is required in the `inventory-cli-dedicated` client scope.

### Token Verification

Obtain an access token through Swagger UI using the `inventory-cli` client and an application user.
The API uses the **access token**, not the ID token, to authenticate protected requests.
Verify the following claims in the access token:

- **`iss`:** Exact issuer URL of the `inventory` realm
- **`aud`:** Contains `inventory-api`
- **`azp`:** `inventory-cli`
- **`resource_access.inventory-api.roles`:** Contains the assigned client role

The `aud` claim may contain additional audiences, such as `account`. The important requirement is that `inventory-api` is included.
Once these requirements are met, the access token can be used to authenticate requests to the API.

## References

- [Keycloak Server Administration Guide](https://www.keycloak.org/docs/latest/server_admin/)
- [Keycloak OpenID Connect Documentation](https://www.keycloak.org/securing-apps/oidc-layers)
- [Keycloak Protocol Mappers](https://www.keycloak.org/admin-api/protocol-mappers)
