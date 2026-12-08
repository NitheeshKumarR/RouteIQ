# RouteIQ deployment: Render + Netlify

This repository contains two separate apps:

- `routeiq/`: Spring Boot API, built by the repository's Dockerfile.
- `routeiq-ui/`: React/Vite website.

The deployed website needs the backend's public URL. The frontend now reads
`VITE_API_BASE_URL` when it is built and prefixes it to API requests. For local
development this variable can stay unset: Vite keeps proxying `/api` to
`http://localhost:8080`.

## 1. Create a PostgreSQL database

Create a PostgreSQL database with a provider such as Neon or Render Postgres.
Keep its host, database name, username, and password available for the Render
environment variables. For an SSL-required database, use a JDBC URL in this
form:

```text
jdbc:postgresql://<host>/<database>?sslmode=require
```

Use the database provider's actual connection details; do not commit them to
the repository.

## 2. Deploy the backend to Render

1. Push this repository to GitHub and create a **Web Service** in Render from
   that repository.
2. Select **Docker** as the runtime.
3. Set the **Root Directory** to `routeiq`. The Dockerfile is in this folder,
   and its build expects this folder as its build context.
4. Leave the Dockerfile path as `Dockerfile`. Render injects `PORT`; the
   Dockerfile passes it to Spring Boot, so do not hard-code a production port.
5. Add these environment variables in the Render service's **Environment**
   settings:

   | Key | Value |
   | --- | --- |
   | `SPRING_DATASOURCE_URL` | JDBC URL for the PostgreSQL database |
   | `SPRING_DATASOURCE_USERNAME` | Database username |
   | `SPRING_DATASOURCE_PASSWORD` | Database password |
   | `ROUTEIQ_JWT_SECRET` | A randomly generated secret of at least 32 characters |
   | `ROUTEIQ_ADMIN_PASSWORD` | A strong password for the built-in admin |
   | `ROUTEIQ_CORS_ALLOWED_ORIGINS` | Your Netlify site origin, e.g. `https://your-site.netlify.app` |

   Set origins to the exact website origin(s), without a trailing slash. If
   using more than one, separate origins with commas, for example:
   `https://your-site.netlify.app,https://www.example.com`. Add any Netlify
   preview origin separately if that preview needs to call this backend.
6. Optionally configure Google sign-in by setting `GOOGLE_CLIENT_ID`,
   `GOOGLE_CLIENT_SECRET`, and `GOOGLE_REDIRECT_URI`. The redirect URI should be
   `https://your-site.netlify.app/oauth/google/callback`. In Google Cloud
   Console, add that exact URI under **Authorized redirect URIs** and the
   Netlify origin under **Authorized JavaScript origins**. Google sign-in is
   optional; it is not required for email/password login.
7. Optionally set `ROUTEIQ_UPLOAD_DIR` if you configure persistent storage.
   Render's normal service filesystem is ephemeral: uploaded driver documents
   and proof-of-delivery files stored there can be lost when the service
   restarts or redeploys. To retain uploads, attach a persistent disk, choose a
   mount path such as `/var/data/routeiq`, and set `ROUTEIQ_UPLOAD_DIR` to that
   same path.
8. Create the service and wait for its first deploy to finish. Copy its public
   URL, for example `https://routeiq-api.onrender.com`.

The built-in administrator username is `admin`; use the password configured as
`ROUTEIQ_ADMIN_PASSWORD`. Keep the Render environment values private.

## 3. Deploy the frontend to Netlify

1. Create a Netlify site from the same GitHub repository.
2. Configure the build:
   - **Base directory:** `routeiq-ui`
   - **Build command:** `npm run build`
   - **Publish directory:** `dist` (relative to the base directory)
3. In the Netlify site's **Environment variables**, add:

   | Key | Value |
   | --- | --- |
   | `VITE_API_BASE_URL` | The Render backend's public origin, e.g. `https://routeiq-api.onrender.com` |

   Enter the origin only: do not append `/api` or a trailing slash. The app
   already sends requests to paths such as `/api/auth/login`.
4. Trigger a deploy (or redeploy) after setting the variable. Vite embeds
   `VITE_*` values into the frontend at build time, so changing this value
   requires another frontend build.
5. Open the published Netlify URL and test sign-up/login and a page that loads
   data from the backend.

The `routeiq-ui/public/_redirects` file makes Netlify serve the app for the
OAuth callback path (`/oauth/google/callback`) instead of returning a 404.

## 4. Check the connection and troubleshoot

- In the browser's developer tools, inspect the Network tab. API calls should
  go to `https://<your-render-service>.onrender.com/api/...`, not to the
  Netlify domain.
- If the browser reports a CORS error, verify
  `ROUTEIQ_CORS_ALLOWED_ORIGINS` exactly matches the deployed Netlify origin,
  then redeploy the backend.
- If requests return 404 from Netlify, confirm `VITE_API_BASE_URL` is set and
  redeploy the frontend. A Vite environment variable changed after a build
  does not alter the already-published bundle.
- If the backend fails to start or database-backed calls fail, check the
  Render service logs and verify the three PostgreSQL variables and JDBC URL.
- Render's free web services may sleep when idle and take time to respond to
  the first request after inactivity.
