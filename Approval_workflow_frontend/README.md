# Approval Workflow Frontend

A role-aware web application for the existing `Approval_workflow_JWT` Spring Boot and MongoDB API. It is a separate frontend classroom exercise and does **not** recreate the Java backend or modify its security configuration.

## Requirements

- JDK 21, Maven, and the existing Approval Workflow JWT project
- MongoDB running locally with the backend's existing users and requests database
- Node.js 18 or later and npm
- A current web browser

No third-party frontend packages, build tools, or `npm install` are required.

## Local run: two Terminal windows

**Terminal 1 — Spring Boot API**

```bash
cd ~/Documents/Java_FSD_Exercise/Approval_workflow_JWT
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"
mvn spring-boot:run
```

The expected backend port is 8081. Start MongoDB using your existing Homebrew MongoDB service if it is not already running. Visit `http://localhost:8081/api/auth/csrf` to check API reachability.

**Terminal 2 — frontend**

```bash
cd ~/Documents/Java_FSD_Exercise/Approval_workflow_frontend
npm test
npm start
```

Visit **http://localhost:5173** in your browser. Keep both terminals running.

The Node server exposes the HTML/CSS/JS and proxies relative `/api/*` requests to `http://localhost:8081`. If a different backend port is used, set `BACKEND_URL=http://localhost:PORT npm start`. If frontend port 5173 is occupied, use `PORT=5174 npm start`.

## Sample accounts (local sample data only)

These accounts work only if the backend's supplied sample users are present in MongoDB. The demo buttons merely fill the login fields; they do not bypass API authentication.

| Role | Email | Sample password |
| --- | --- | --- |
| Requester | asha@approvalflow.test | Password@123 |
| Reviewer | ravi.reviewer@approvalflow.test | Password@123 |
| Admin | admin@approvalflow.test | Password@123 |

Alternatively, click **Create account** to register a USER. The backend controls permission assignments: users cannot register themselves as ADMIN or REVIEWER. If seeded logins fail, inspect the existing JWT project's README for sample-data import instructions. Do not repeatedly import sample documents into an existing populated database. Change demo credentials and configure deployment secrets before any public deployment.

## Features

- Register, log in, restore session after refresh, sign out.
- Dashboard with API-derived request counts; filters and pagination.
- Create and update DRAFT requests, submit and delete drafts.
- Reviewer-specific decision permissions; approve or reject with optional remarks.
- Admin-specific reviewer assignment, close/archive requests, and user account management.
- SLA deadline display and escalation only after the deadline passes.
- Request details, decision information, and embedded activity history.
- Responsive layout, input validation, server error messages, loading/empty states.

## Network and security design

```
Browser at localhost:5173
       | same-origin /api requests (cookie + X-XSRF-TOKEN)
Local Node frontend/proxy
       | unchanged HTTP methods, body, cookies, response headers
Spring Boot JWT API at localhost:8081
       | repository layer
MongoDB (users and requests)
```

The API owns all authentication, authorization, workflow rules and persisted data. The front end calls `GET /api/auth/csrf` before login or registration and sends the readable CSRF cookie value in `X-XSRF-TOKEN` for write requests. The `accessToken` JWT stays HttpOnly; it is never read by JavaScript or stored in localStorage. The same-origin proxy preserves Set-Cookie headers and avoids a need to loosen Spring Security's CORS configuration. UI role checks improve usability but are not security boundaries: the backend decides whether every operation is permitted.

The proxy is designed for local classroom development, binds to loopback, applies an origin check to unsafe browser requests, and serves only explicit static files. For actual deployment, use a configured HTTPS reverse proxy, strong backend JWT secret, secure cookies, appropriate production logging and rate limits; do not publish the sample credentials or local database.

## API mapping

| User interaction | Request |
| --- | --- |
| CSRF token | GET /api/auth/csrf |
| Register / login / logout | POST /api/auth/register, /api/auth/login, /api/auth/logout |
| Current account | GET /api/users/me |
| Request list and filters | GET /api/requests?status=&category=&priority=&page=&size= |
| Details | GET /api/requests/{id} |
| Create draft | POST /api/requests |
| Edit or delete draft | PUT or DELETE /api/requests/{id} |
| Submit | POST /api/requests/{id}/submit |
| Assign reviewer | PATCH /api/requests/{id}/assign/{reviewerId} |
| Decide | POST /api/requests/{id}/approve or /reject |
| Escalate | POST /api/requests/{id}/escalate |
| Close or archive | POST /api/requests/{id}/close or /archive |
| Manage users | GET /api/users; PUT /api/users/{id}; PATCH /api/users/{id}/active |

The route names, DTO values and cookie mechanism were checked against the supplied JWT backend's source code. The UI uses its exact enums: DRAFT, PENDING, ESCALATED, APPROVED, REJECTED, CLOSED; LOW, MEDIUM, HIGH, CRITICAL; IT, HR, PROCUREMENT, FINANCE, GENERAL.

## Verify

Run `npm test`. The automated tests cover the proxy, cookie forwarding, CSRF headers, errors, API routes and methods, role-specific actions, SLA rules, and basic DOM-rendering logic with mocked data.

**Manual verification on your Mac with the actual Spring Boot API:**

1. Log in as the sample requester. Create a new draft, edit it, and submit it for review.
2. Sign out. Log in as admin; locate the request and assign the reviewer.
3. Sign out. Log in as that reviewer and approve the request with a remark.
4. Sign out. Log in as admin and close/archive the approved request.
5. Reopen the request and confirm that the history shows all actions. Test filters and pagination.
6. Test an incorrect password and confirm that the server's error is displayed. Verify that refreshing preserves the authenticated session and logout clears it.

The project is intentionally server-backed; there is no fake-data fallback in the production client.

## Validation scope

All 15 automated Node tests pass in the preparation workspace using mocked API responses or a local mock HTTP server. The complete live Spring Boot/MongoDB flow and real browser rendering need to be verified on the student's Mac; the workspace did not have a functioning browser executable. No dedicated frontend marking specification was available, so the interface was implemented from the source of the existing JWT API rather than an unseen rubric. The selected separate folder name is `Approval_workflow_frontend`; adjust it if the trainer specifies an exact alternative name.

## Structure

- `server.mjs`: dependency-free local static server and API proxy
- `public/index.html`, `style.css`, `app.js`: interface and interactions
- `public/api.js`: API client and cookie/CSRF integration
- `public/workflow.js`: UI-side action permissions and backend enums
- `test/`: automated tests
