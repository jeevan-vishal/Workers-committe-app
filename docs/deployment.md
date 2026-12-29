# Deployment

## Netlify Frontend

Create a Netlify site with the repository's `frontend` directory as its base directory. Use `npm run build` and `dist` as the publish directory. `frontend/netlify.toml` contains the SPA fallback and proxies `/api/*` and `/uploads/*` to the Render service.

The deployed site origin is configured in the Render blueprint as `https://worker-committe.netlify.app`. If the Netlify site name changes, update `APP_CORS_ALLOWED_ORIGINS` in Render and redeploy the backend.

## Render Backend

The root `Dockerfile` and `render.yaml` define the backend service. The Render service uses a persistent disk mounted at `/var/data` for uploaded files. The backend must remain available for scheduled birthday emails.

Render does not provide a managed MySQL database. Provision a cloud MySQL database separately and configure its connection below. Do not point the deployment at `localhost` or the development database.

Set these environment variables on the backend host:

| Variable | Required value |
|---|---|
| `DB_URL` | MySQL JDBC URL for the production database, using TLS where supported |
| `DB_USERNAME` | Dedicated application database user; do not use `root` |
| `DB_PASSWORD` | Database password from the host's secret manager |
| `JWT_SECRET` | Base64-encoded random secret with at least 32 random bytes; keep it stable across restarts and instances |
| `ATTENDANCE_QR_SECRET` | Long, random secret for attendance QR signing |
| `APP_CORS_ALLOWED_ORIGINS` | Exact frontend origin, such as `https://app.example.com`; comma-separate origins if needed |
| `GMAIL_USERNAME` | Gmail address used by the app to send mail |
| `GMAIL_APP_PASSWORD` | Gmail App Password, stored as a secret |
| `UPLOAD_DIR` | Persistent writable directory mounted by the host, such as `/var/lib/worker-committee/uploads` |

`DDL_AUTO` defaults to `update` for the current project setup. For production, apply and verify schema migrations before setting `DDL_AUTO=validate`. SQL logging is off by default; keep `SHOW_SQL=false` in production.

Uploaded files are stored on disk, so the Render persistent disk must be mounted at `UPLOAD_DIR=/var/data/uploads`. Run a single backend instance unless storage and scheduled birthday-email coordination are moved to shared services. Render's persistent disk requires a paid web-service plan.

## Local Development

Use `VITE_API_BASE_URL=http://localhost:8080` for the frontend and set the backend variables in the local process environment. Never commit passwords or production secrets to this repository.

Public self-registration creates `MEMBER` accounts only. Admins create or promote accounts through the protected Members endpoint; administrative routes require a signed JWT with the `ADMIN` role. Public self-registration still needs an organization-specific onboarding policy if employee identities must be verified before an account is created. For a fresh production database, bootstrap the first admin through a controlled database migration or one-time administrative procedure before opening the app to members.
