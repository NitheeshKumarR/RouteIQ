# RouteIQ - Member 1 Initial Implementation Plan

## 1. Existing project architecture and folder structure

The repository currently contains two separate applications:

```text
RouteIQ/
├── routeiq/                         # Spring Boot backend
│   ├── pom.xml                      # Maven dependencies and build
│   ├── mvnw, mvnw.cmd               # Maven wrapper
│   └── src/
│       ├── main/
│       │   ├── java/com/logistics/routeiq/
│       │   │   └── RouteiqApplication.java
│       │   └── resources/
│       │       ├── application.properties
│       │       ├── static/           # currently empty
│       │       └── templates/        # currently empty
│       └── test/java/com/logistics/routeiq/
│           └── RouteiqApplicationTests.java
├── routeiq-ui/                      # React + TypeScript + Vite frontend
│   ├── package.json, package-lock.json
│   ├── vite.config.ts
│   ├── tsconfig*.json
│   ├── public/                      # dashboard and login reference images
│   └── src/
│       ├── App.tsx                  # currently empty application component
│       ├── App.css                  # currently empty on this branch
│       ├── globals.css              # shared RouteIQ theme and utility classes
│       ├── index.css
│       ├── main.tsx                 # React entry point
│       └── assets/                  # currently empty
└── word.md                          # this planning document
```

Generated backend `target/` output is present locally but is ignored and is not
part of the source architecture.

## 2. Current implementation status

### Backend

- Spring Boot 4.1.2 project using Java 17.
- Spring Data JPA, Spring Web MVC, and PostgreSQL runtime dependencies are
  present in `routeiq/pom.xml`.
- No Spring Security dependency is present.
- No datasource URL, credentials, JPA settings, or schema migration setup is
  present in `routeiq/src/main/resources/application.properties`.
- Only the generated Spring Boot application class and a context-load test
  exist.
- There are no controllers, services, repositories, entities, DTOs, security
  configuration, or authentication endpoints.

### Frontend

- React 19 + TypeScript 6 + Vite 8.
- `routeiq-ui/src/main.tsx` mounts the existing `App` component.
- `routeiq-ui/src/App.tsx` currently renders no UI.
- No React Router, form library, API client, state-management library, or
  authentication service is installed.
- `routeiq-ui/src/globals.css` provides the shared color tokens, responsive
  layout classes, cards, buttons, inputs, and status styles. New screens
  should use these existing styles rather than redefining the theme.
- Reference images exist for the home, login, customer, driver, and admin
  dashboard designs.

## 3. Files that need modification

These are proposed changes for the approved implementation phase, not changes
made by this planning step:

- `routeiq-ui/src/App.tsx` - add the Member 1 screen integration without
  replacing the application entry contract; coordinate with the member owning
  the dashboard implementation before merging conflicting changes.
- `routeiq-ui/src/App.css` - add only Member 1 page-specific styles if the
  shared theme cannot express them.
- `routeiq-ui/package.json` and `package-lock.json` - only if a dependency is
  approved and actually needed. The initial implementation can avoid adding a
  router by using a small local screen-state switch.
- `routeiq/pom.xml` - add the Spring Security starter and retain existing
  JPA/Web MVC/PostgreSQL dependencies.
- `routeiq/src/main/resources/application.properties` - add only safe,
  environment-driven database and session settings when a database connection
  is agreed upon; no credentials should be committed.
- `routeiq/src/test/java/com/logistics/routeiq/RouteiqApplicationTests.java`
  - retain the existing context test and add focused authentication tests
  alongside it or in separate test classes.

## 4. Files to create for Member 1's scope

### Frontend

Proposed paths:

```text
routeiq-ui/src/
├── components/auth/
│   ├── AuthLayout.tsx
│   ├── PasswordField.tsx
│   └── FormMessage.tsx
├── components/user/
│   └── UserProfileForm.tsx
├── pages/auth/
│   ├── LoginPage.tsx
│   └── SignupPage.tsx
├── pages/user/
│   ├── ProfilePage.tsx
│   └── SettingsPage.tsx
├── pages/admin/
│   └── UserManagementPage.tsx
├── services/
│   └── authApi.ts
└── types/
    └── user.ts
```

The exact file split may be reduced if the existing team integration prefers
fewer files. No separate frontend application will be created.

### Backend

Proposed paths:

```text
routeiq/src/main/java/com/logistics/routeiq/
├── config/
│   └── SecurityConfig.java
├── controller/
│   └── AuthController.java
├── dto/
│   ├── LoginRequest.java
│   ├── SignupRequest.java
│   └── UserResponse.java
├── model/
│   ├── User.java
│   └── Driver.java
├── repository/
│   ├── UserRepository.java
│   └── DriverRepository.java
└── service/
    ├── AuthService.java
    └── CustomUserDetailsService.java
```

Focused backend tests should cover password encoding, registration validation,
duplicate username/email handling, and credential verification.

## 5. Proposed frontend component structure

- `AuthLayout` keeps login and signup visually separate from dashboard pages
  while sharing branding and responsive form layout.
- `PasswordField` owns the password visibility toggle and accessible labels.
- `LoginPage` contains username/email and password fields, validation,
  loading/error states, and navigation to signup.
- `SignupPage` contains username, email, password, and confirm-password
  fields with client-side validation and navigation to login.
- `ProfilePage` displays and edits basic user profile data only.
- `SettingsPage` contains basic account settings; password-change and security
  controls can remain placeholders until backend support exists.
- `UserManagementPage` provides a basic admin user list and simple status/action
  placeholders. It will not become an operational admin dashboard.
- `authApi.ts` exposes a small replaceable interface. Initially it returns
  mock responses and should make the mock boundary explicit so it can later
  call the backend without changing page components.
- A minimal screen-state switch in `App.tsx` is sufficient initially. If the
  team later adopts a router, these screens should become routes through that
  shared router rather than introducing a second routing system.

## 6. Proposed backend User and Driver database models

### User

The initial `User` entity should contain:

- `id`: generated database identifier.
- `username`: required and unique.
- `email`: required and unique.
- `passwordHash`: required BCrypt hash; never expose it in response DTOs.
- `displayName`: optional basic profile name.
- `role`: minimal enum or string value for future integration, defaulting to
  `USER`; no advanced RBAC is planned now.
- `enabled`: boolean for basic account status.
- created/updated timestamps if they fit the existing database conventions.

### Driver

The initial `Driver` entity should be deliberately small and ready for the
driver member's later expansion:

- `id`: generated database identifier.
- `user`: optional one-to-one relationship to `User` if the team agrees that a
  driver is also an authenticated user.
- `licenseNumber` and `phoneNumber`: optional placeholders only if required by
  the agreed team model.
- `status`: a minimal future-compatible status field, without route, vehicle,
  availability, or operational behavior.

The ownership boundary must be confirmed before adding `Driver`, because driver
operations belong to another team member. If their branch defines the driver
model first, Member 1 should reference it rather than create a competing
entity.

## 7. Proposed authentication workflow

1. The user opens the login or signup screen.
2. The frontend validates required fields and password confirmation locally.
3. Signup sends a small registration request through `authApi`; the initial
   mock service simulates success, duplicate-account failure, and loading.
4. The backend validates username/email uniqueness, hashes the password with
   BCrypt, saves the user, and returns a safe user response.
5. Login submits username or email plus password.
6. Spring Security authenticates through a repository-backed
   `UserDetailsService` and a BCrypt `PasswordEncoder`.
7. The initial backend uses a session-based authenticated principal. The
   frontend treats the response as replaceable and does not implement JWT
   storage.
8. Successful login navigates to the existing team application shell or a
   temporary profile screen, depending on the integration point agreed with
   the other members.
9. Authentication failures return a clear non-sensitive error. Password
   hashes and detailed account-existence information are never returned.

## 8. Spring Security implementation plan

- Add the Spring Boot Security starter to the existing Maven project.
- Define a `PasswordEncoder` bean using `BCryptPasswordEncoder`.
- Implement `UserDetailsService` backed by `UserRepository`, supporting
  username/email lookup.
- Configure a minimal `SecurityFilterChain`:
  - permit signup, login, and explicitly selected static/public resources;
  - require authentication for user profile/settings endpoints;
  - leave advanced role rules out of this phase;
  - use standard form/session authentication mechanisms;
  - configure CSRF and session behavior deliberately for the chosen frontend
    integration rather than disabling security broadly.
- Use Spring Security's existing authentication manager instead of writing a
  custom authentication framework.
- Return validation and authentication errors through repository-standard
  HTTP responses; do not silently convert failures into successful responses.
- Keep the configuration structured so JWT can be introduced later without
  mixing token filters into this initial phase.

## 9. Features explicitly deferred to later phases

- JWT access tokens, refresh tokens, token storage, and JWT filters.
- OAuth2, Google login, GitHub login, and other social authentication.
- Advanced RBAC, permission matrices, and full admin authorization.
- Password reset, email verification, MFA, account lockout, and audit logs.
- Production session store, remember-me, rate limiting, and security monitoring.
- Full user CRUD, bulk actions, invitations, and admin analytics.
- Driver onboarding, driver operations, vehicle data, route assignment, and
  availability workflows.
- Customer, driver, and admin operational dashboards.
- Profile media, notifications, preferences beyond basic settings, and
  cross-member business workflows.
- Production database migrations and deployment-specific secret management
  until the team's PostgreSQL schema and environment convention are agreed.

## 10. Dependencies required, if any

### Backend

- `spring-boot-starter-security` is required.
- Existing Spring Data JPA, Spring Web MVC, and PostgreSQL dependencies are
  sufficient for this initial foundation.
- No JWT or OAuth dependency is required.
- A migration tool such as Flyway or Liquibase should not be added unless the
  team agrees on it for the shared database phase.

### Frontend

- No new dependency is required for the initial mock-backed screens.
- React state and browser APIs are sufficient for form state, validation,
  loading, and mock responses.
- A routing dependency can be considered only after the team agrees on shared
  application routing; it should not be introduced solely for this plan.

## 11. Potential integration conflicts with other team members

- `routeiq-ui/src/App.tsx` is the shared application entry point and is likely
  to be changed by dashboard owners. Member 1 must integrate through the
  agreed shell/router rather than overwrite another member's work.
- `routeiq-ui/src/App.css` is currently empty on this branch but is populated
  by the member-2 dashboard branch. Page-specific styles should prefer
  `globals.css` tokens and avoid broad selectors that affect dashboards.
- The public dashboard reference images and shared theme are cross-member
  assets; they should remain unchanged.
- The driver member may add a `Driver` entity or user relationship. The team
  must choose one shared model before either branch creates incompatible
  tables, field names, or package locations.
- Other members may add controllers, services, and security rules. The
  authentication endpoints and `SecurityConfig` must be coordinated to avoid
  duplicate mappings or conflicting `SecurityFilterChain` beans.
- PostgreSQL connection properties and schema ownership are not established.
  No credentials or local-only connection values should be committed.
- The current backend branch has no API conventions (error envelope, CORS
  policy, endpoint prefix, or DTO naming). These should be agreed before
  replacing the frontend mock service with live calls.

