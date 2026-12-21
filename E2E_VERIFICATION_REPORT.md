# WTP End-to-End Verification Report

**Verification date:** 2026-12-01
**Scope:** Safe verification of the current WTP integration workspace. The initial verification did not change application source files or start a backend process. A follow-up added a dedicated E2E Spring profile, but did not start the backend or perform data-writing browser workflows. The latest follow-up performed only MySQL connectivity/authentication checks and updated this report. No commit, push, reset, or discard was performed.

## Summary

- Frontend TypeScript check and production build: **PASS** (`npm run build`). Vite emitted a non-blocking warning that the main minified JS chunk is larger than 500 kB (590.56 kB).
- Focused backend tests: **PASS**, 60 tests, 0 failures, 0 errors, 0 skipped.
- `git diff --check`: **PASS**; no whitespace errors. Git emitted line-ending normalization notices for existing LF files on this Windows checkout.
- Backend health endpoint: **PASS**; browser-observed `GET /actuator/health` returned status `UP`.
- Browser landing and login screens: **PASS** for rendering. Submitting invalid test credentials displayed the expected invalid-credentials feedback; this is a negative-login check, not proof of a valid account login.
- Full manager/employee E2E workflows: **BLOCKED**. No valid test account credentials were available, and the configured application database target was not confirmed as a dedicated test database. The isolated test database credentials were unavailable. To avoid mutating developer data, no registration, approval, training, task, upload, or assignment writes were attempted.
- E2E profile latest configuration review: **PASS**. The profile now selects `webkorps_training` as requested for this configuration review, disables Flyway and SQL init, uses Hibernate `validate`, and excludes the manager seeder. The app has not been started; no database operations were run.
- Current E2E process secrets: **BLOCKED**. `WTP_E2E_DB_PASSWORD` and `WTP_E2E_JWT_SECRET` are unavailable in the process environment; `WTP_E2E_DB_USERNAME` is unset (the supplied username is `wtp_e2e_app`). Manager seed variables are no longer needed because the seeder is disabled under `e2e`.
- Latest browser/CORS check: **PASS** for `http://localhost:5173`; CORS preflight returned 200 and an unauthenticated protected API GET returned 401 with the matching allow-origin header. No application writes were made.
- Native MySQL readiness: **PARTIALLY VERIFIED**. The user confirmed MySQL80 is running. The client reached the server in the previous check but lacked usable credentials in this process. No schema or account was created by the agent.

## Test commands and results

| Command / check | Result | Details |
|---|---|---|
| `npm run build` (from `frontend`) | **PASS** | TypeScript project build and Vite production build completed; 2,283 modules transformed. One bundle-size advisory warning. |
| `.\mvnw.cmd '-Dtest=UserControllerSecurityTest,TaskControllerSecurityTest,TrainingDomainControllerSecurityTest,TrainingModuleControllerSecurityTest,LoginServiceTest,TaskServiceTest,TrainingDomainServiceTest,TrainingFileStorageServiceTest,TrainingModuleServiceTest' test` (from `backend`) | **PASS** | 60 tests passed, zero failures/errors/skips. Includes employee self/cross-user access and manager user-access security tests. These are focused security/service tests, not a live DB-backed E2E run. Maven printed 401 warnings while probing optional private repository metadata; dependencies resolved and the test run succeeded. |
| `git diff --check` | **PASS** | No whitespace errors. LF-to-CRLF warnings are informational working-copy normalization notices. |
| Browser `GET /actuator/health` | **PASS** | Returned `{"groups":["liveness","readiness"],"status":"UP"}` in the local browser. Shell loopback reachability differed from browser reachability, so this is recorded only as browser-observed. |
| Browser landing and `/login` render | **PASS** | Branding and sign-in page rendered. No browser console errors were observed during this check. |
| Invalid credential submission | **PASS** | UI presented invalid-credentials feedback after a dummy negative-login submission. No valid login was tested. |
| Valid manager/employee login and protected-page authorization | **BLOCKED** | No valid credentials supplied; browser route guard behavior for authenticated users was not established. Focused backend authorization tests passed, but they do not replace live role-account E2E coverage. |
| Registration, approvals, task create/assign/status, training create/complete, PDF upload/download | **BLOCKED** | These write or depend on persisted user data. The active database could not be verified as an isolated test database, so workflows were not run. |
| API-unavailable fallback / mocked fixture behavior | **NOT RUN** | No controlled API outage was introduced. No source-only inference is counted as a runtime pass. |

## Feature-wise integration status

| Feature | Status | Verification evidence / limitation |
|---|---|---|
| Frontend compile and production bundle | **Fully integrated and verified** | `npm run build` completed successfully, including TypeScript. The bundle size warning is advisory. |
| Backend focused security and service behavior | **Fully integrated and verified** | 60 selected tests passed, including user access control, task/domain/module security, and service tests. Tests are not live database-backed E2E. |
| Backend availability | **Implemented but not runtime-tested** | Health endpoint returned `UP` in browser. Full application flows were not exercised against this process. |
| Browser landing and login presentation | **Fully integrated and verified** | Pages rendered in browser; invalid-login feedback observed. |
| Valid JWT login, persisted session, logout, protected routes | **Partially integrated** | TypeScript build and invalid-login UI check passed. No valid credentials were available to verify JWT persistence, logout, or authenticated navigation in the browser. |
| User directory/profile authorization | **Implemented but not runtime-tested** | Focused backend security tests cover employee self/cross-user behavior and manager access; no live browser/API checks with real users. |
| Employee directory search and server pagination | **Implemented but not runtime-tested** | TypeScript build passes; no populated API-backed directory was available for end-to-end search/pagination verification. |
| Manager task creation and employee assignment | **Implemented but not runtime-tested** | Relevant backend security/service tests and frontend build passed; no persisted browser workflow. Partial-success display was not runtime-triggered. |
| Task status coverage, including `CANCELLED` | **Implemented but not runtime-tested** | Frontend compiles with the status type; no live task data/status workflow was run. |
| PDF upload/download and validation | **Implemented but not runtime-tested** | File-storage focused tests passed and frontend build passed. No live upload/download was attempted because it writes persistent data. |
| Training modules, domains, approvals, completion | **Implemented but not runtime-tested** | Controller/service tests passed for selected areas; no live workflow due to database isolation and credentials constraints. |
| API failure messaging and fixture fallback behavior | **NOT RUN** | No controlled outage or mocked-response substitution test was executed. |
| Visual consistency and navigation across authenticated roles | **Partially integrated** | Public landing/login appearance observed; manager/employee navigation could not be verified without valid sessions. |

## Runtime constraints and test isolation

The default backend configuration points to the developer MySQL database and application startup can run migrations/bootstrap behavior. The existing test profile targets `webkorps_training_test`; its required credentials were not present. The follow-up E2E profile now targets only `webkorps_training_e2e`, disables automatic database creation in the JDBC URL, enables only Flyway migrations, sets Hibernate to validate, and explicitly disables Flyway clean. Nevertheless, MySQL was not listening on `localhost:3306`, and no E2E datasource credentials were set. Consequently the backend was not started, no schema was provisioned, and no account was seeded. No developer database writes were made.

The browser health endpoint was reachable even though shell loopback checks did not reach the same port. This environment difference is why health is reported as browser-observed and not as a shell-based application startup check.

## Workspace file inventory

The workspace already contained an extensive dirty tree from the earlier integration task when this verification began. The initial verification added only this report; the follow-up added `backend/src/main/resources/application-e2e.properties`. The following existing modified and untracked paths were present at inventory time; the inventory is not an assertion that every item was newly changed by the verification pass.

### Existing modified tracked files

- `backend/pom.xml`
- `backend/src/main/java/com/webkorps/platform/common/exception/GlobalExceptionHandler.java`
- `backend/src/main/java/com/webkorps/platform/controller/UserController.java`
- `backend/src/main/java/com/webkorps/platform/identity/config/S3Config.java`
- `backend/src/main/java/com/webkorps/platform/identity/config/SecurityConfig.java`
- `backend/src/main/java/com/webkorps/platform/identity/service/LoginService.java`
- `backend/src/main/java/com/webkorps/platform/identity/service/UserService.java`
- `backend/src/main/java/com/webkorps/platform/task/service/TaskService.java`
- `backend/src/main/java/com/webkorps/platform/training/module/service/TrainingFileStorageService.java`
- `backend/src/main/resources/application.properties`
- `backend/src/test/java/com/webkorps/platform/TrainingPlatformApplicationTests.java`
- `backend/src/test/java/com/webkorps/platform/controller/TaskControllerSecurityTest.java`
- `backend/src/test/java/com/webkorps/platform/controller/TrainingDomainControllerSecurityTest.java`
- `backend/src/test/java/com/webkorps/platform/controller/TrainingModuleControllerSecurityTest.java`
- `backend/src/test/java/com/webkorps/platform/task/repository/TaskRepositoryIntegrationTest.java`
- `backend/src/test/java/com/webkorps/platform/training/domain/repository/TrainingDomainRepositoryIntegrationTest.java`
- `backend/src/test/java/com/webkorps/platform/training/domain/service/TrainingDomainServiceTest.java`
- `backend/src/test/java/com/webkorps/platform/training/module/repository/TrainingModuleRepositoryIntegrationTest.java`
- `backend/src/test/java/com/webkorps/platform/training/module/service/TrainingFileStorageServiceTest.java`
- `backend/src/test/java/com/webkorps/platform/training/module/service/TrainingModuleServiceTest.java`
- `frontend/src/app/layouts/EmployeeLayout.tsx`
- `frontend/src/app/layouts/ManagerLayout.tsx`
- `frontend/src/app/router/index.tsx`
- `frontend/src/features/auth/components/AuthFeedback.tsx`
- `frontend/src/features/auth/components/LoginForm.tsx`
- `frontend/src/features/auth/components/RegistrationForm.tsx`
- `frontend/src/features/auth/pages/LoginPage.tsx`
- `frontend/src/features/auth/pages/RegisterPage.tsx`
- `frontend/src/features/auth/validation.ts`
- `frontend/src/features/employee/dashboard/pages/EmployeeDashboardPage.tsx`
- `frontend/src/features/employee/profile/EmployeeProfilePage.tsx`
- `frontend/src/features/employee/tasks/pages/EmployeeMyTasksPage.tsx`
- `frontend/src/features/employee/training/pages/TrainingModuleDetailsPage.tsx`
- `frontend/src/features/employee/training/pages/TrainingModulesPage.tsx`
- `frontend/src/features/manager/account/managerAccount.tsx`
- `frontend/src/features/manager/approvals/components/ApprovalConfirmationDialog.tsx`
- `frontend/src/features/manager/approvals/pages/EmployeeApprovalsPage.tsx`
- `frontend/src/features/manager/dashboard/pages/ManagerDashboardPage.tsx`
- `frontend/src/features/manager/employees/pages/AssignEmployeeTaskPage.tsx`
- `frontend/src/features/manager/employees/pages/EmployeeDirectoryPage.tsx`
- `frontend/src/features/manager/employees/pages/EmployeeProfilePage.tsx`
- `frontend/src/features/manager/employees/pages/ManagerProfilePage.tsx`
- `frontend/src/features/manager/training/components/CreateModuleDialog.tsx`
- `frontend/src/features/manager/training/pages/TrainingManagementLibraryPage.tsx`
- `frontend/src/features/manager/training/pages/TrainingManagementPage.tsx`
- `frontend/src/features/manager/training/pages/TrainingModuleManagementPage.tsx`
- `frontend/src/features/manager/training/types/trainingManagement.types.ts`
- `frontend/src/main.tsx`
- `frontend/src/services/apiClient.ts`

### Existing untracked files and artifacts

- `backend/.postman/resources.yaml`
- `backend/data/training-files/176ff3dd-93bf-49cf-8407-c5d9140f3e11.pdf`
- `backend/postman/globals/workspace.globals.yaml`
- `backend/src/test/java/com/webkorps/platform/controller/UserControllerSecurityTest.java`
- `backend/src/test/java/com/webkorps/platform/controller/WebSecurityTestConfig.java`
- `backend/src/test/java/com/webkorps/platform/identity/service/LoginServiceTest.java`
- `frontend/src/app/router/RequireAuth.tsx`
- `frontend/src/features/auth/AuthProvider.tsx`
- `frontend/src/features/manager/tasks/pages/ManagerTasksPage.tsx`
- `frontend/src/features/manager/training/components/ManagerDomainManagementPanel.tsx`
- `frontend/src/services/apiError.ts`
- `frontend/src/services/apiTypes.ts`
- `frontend/src/services/platformApi.ts`

## Readiness

**Ready for source-level review and build validation; not yet cleared for end-to-end release acceptance.** Complete authenticated manager/employee workflow checks against a dedicated test database with known test accounts before claiming runtime acceptance. No browser runtime success is claimed for those workflows.

## Follow-up: isolated E2E environment preparation

> This section records the earlier dedicated-schema setup. The later “Existing database configuration review” section below supersedes its E2E target and startup settings.

### Configuration inspected

- `backend/src/main/resources/application.properties` is the default developer profile and points to `webkorps_training`; it also enables Flyway and has a startup `ManagerSeeder`. The existing default profile was not started or used for any write workflow.
- `backend/src/test/resources/application-training-domain-test.properties` targets `webkorps_training_test` and requires `WTP_TEST_DB_USERNAME` / `WTP_TEST_DB_PASSWORD`. Those variables were unset.
- `ManagerSeeder` hashes the configured bootstrap manager password and creates an `APPROVED` `MANAGER` if that email is absent. This is safe only when the active datasource is the dedicated E2E schema.
- Normal employee registration creates an `EMPLOYEE` in `PENDING` state and an employee profile. The manager can approve that user through `PATCH /api/v1/manager/employees/{userId}/approve`; this preserves the production approval workflow and avoids direct table writes.
- `RegistrationRequest` requires full name, email, employee code, department, and an 8–72 character password. No employee or manager account was created in this follow-up.

### Added E2E profile

> Historical configuration at that point: later superseded by the existing-database profile settings below.

Added `backend/src/main/resources/application-e2e.properties`. It pins its JDBC URL to `localhost:3306/webkorps_training_e2e` with `createDatabaseIfNotExist=false`; database username/password, JWT secret, and bootstrap manager name/email/password are required environment variables. The profile runs the normal Flyway migrations against this database, validates rather than changes Hibernate schema, disables Flyway clean, and uses an E2E-specific local PDF directory. It does not change AWS/S3 configuration, JWT architecture, migrations, or the existing default profile.

Required variables before startup: `WTP_E2E_DB_USERNAME`, `WTP_E2E_DB_PASSWORD`, `WTP_E2E_JWT_SECRET`, `WTP_E2E_MANAGER_NAME`, `WTP_E2E_MANAGER_EMAIL`, and `WTP_E2E_MANAGER_PASSWORD`. The JWT secret must be Base64 encoding of at least 32 random bytes because the current JWT service decodes Base64 and uses an HS256-strength key. Supply values through the shell process environment or a protected secret store; do not put values in tracked files or command history. The profile's datasource URL is a literal E2E schema address. Spring environment overrides can supersede property files, so do not set `SPRING_DATASOURCE_URL`; before any start, inspect the effective datasource and confirm it resolves to `webkorps_training_e2e`. That override variable was unset during this check.

### Setup check and stop condition

| Check | Result | Actual observation |
|---|---|---|
| E2E profile target and safety settings | **PASS** | Dedicated schema name is fixed; automatic schema creation is off; Hibernate is validate-only; Flyway clean is disabled. |
| MySQL listener | **BLOCKED** | TCP check to `localhost:3306` failed for IPv4 and IPv6. |
| Local MySQL / Docker provisioning tools | **BLOCKED** | `mysql` and `mysqld` are unavailable. Docker CLI exists, but `docker info` could not connect because the Windows Docker engine pipe is absent; images/containers cannot be inspected or started. |
| E2E environment secrets | **BLOCKED** | `WTP_E2E_DB_USERNAME`, `WTP_E2E_DB_PASSWORD`, `WTP_E2E_JWT_SECRET`, and all `WTP_E2E_MANAGER_*` variables were unset. `SPRING_DATASOURCE_URL` was unset. No credential values were printed or placed in source. |
| Dedicated schema creation and migrations | **NOT RUN** | No MySQL server or credentials. Creating a schema through the developer database was not attempted. |
| Approved manager/employee seeding and JWT authentication | **NOT RUN** | Backend could not be safely started. No tokens or authentication results were fabricated. |
| Browser automation capability | **AVAILABLE** | The local browser automation surface used during the prior pass remains available; browser E2E is gated on the isolated backend/database and test account setup. |
| Backend/frontend startup for E2E | **BLOCKED** | Backend startup would fail without the database and required E2E secrets. The frontend was not restarted for this follow-up. |

**Stop reason:** The exact missing runtime dependency is a reachable MySQL server that can provision/use only `webkorps_training_e2e`, plus a least-privilege database account and the required E2E environment secrets. Once those exist, use `SPRING_PROFILES_ACTIVE=e2e`; the bootstrap manager will be approved automatically in the dedicated schema. Register an employee through `/api/v1/auth/register`, approve it with the manager workflow, then verify login/JWT before continuing browser writes. Until those prerequisites are supplied, the safe E2E run stops here.

### Environment recheck

On the follow-up request, environment checks were repeated. `localhost:3306` remained unreachable; the E2E database, JWT, and manager variables remained unset; `SPRING_DATASOURCE_URL` remained unset. Although `docker.exe` is present, `docker info` failed because the Docker engine named pipe was missing. Thus the isolated database could not be provisioned, and the backend/frontend were not started for E2E. Browser automation remains available, but cannot proceed without the isolated backend and seeded accounts.

### Native MySQL follow-up

The user reported that native MySQL80 is running at `127.0.0.1:3306`, version 8.0.46, root authentication works for them, and `webkorps_training_e2e` does not yet exist. These are user-provided environment details, not independently verified here. The MySQL client executable exists at the supplied path.

An initial sandboxed read-only connection was blocked by the workspace network boundary (Windows socket error 10013). An elevated read-only probe against `127.0.0.1:3306` reached a MySQL server, but the client defaulted to account `ODBC` with no password and received MySQL error 1045. No SQL query succeeded, no database/schema was created, and no existing database was modified. The process environment check found all `WTP_E2E_*` variables unset and `SPRING_DATASOURCE_URL` unset.

The automatic approval review rejected a subsequent attempt to inspect/probe saved MySQL login paths because it could draw credentials from a credential source that was not authorized. No stored login-path data was accessed, and no alternate credential-store probing was attempted. To proceed, provide a database account through an explicitly authorized process environment or run the isolated database provisioning commands locally; do not send passwords in chat. The backend profile and browser automation are ready, but backend/frontend startup, migrations, account seeding, login/JWT checks, and browser write workflows remain **NOT RUN**.

#### Safe operator setup steps

1. In a local PowerShell session, use the MySQL client interactively with `-u root -p` (so the root password is prompted, not placed in command history) and create only the new `webkorps_training_e2e` schema. Create a dedicated least-privilege account scoped only to `webkorps_training_e2e.*`; do not grant access to or run statements against `webkorps_training`.
2. In the same PowerShell process that will launch Spring Boot, set process-scoped variables `WTP_E2E_DB_USERNAME`, `WTP_E2E_DB_PASSWORD`, `WTP_E2E_JWT_SECRET`, `WTP_E2E_MANAGER_NAME`, `WTP_E2E_MANAGER_EMAIL`, and `WTP_E2E_MANAGER_PASSWORD`. Use secure prompts/secret manager tooling; don't paste values into chat or add them to tracked files. `WTP_E2E_JWT_SECRET` must be Base64 for at least 32 random bytes.
3. Keep `SPRING_DATASOURCE_URL` unset, select the `e2e` profile, and start the backend. Confirm `/actuator/health` is `UP` and independently confirm the configured datasource is the E2E schema before proceeding.
4. `ManagerSeeder` will create the configured approved manager in the selected E2E database. Register an employee through the normal registration flow, approve the pending account as that manager, then verify both logins and JWT responses. Continue browser workflows only after those checks pass.

The assistant cannot inherit variables set in a separate interactive PowerShell process. After local provisioning, either start the backend in the configured process and report when it is healthy, or make the approved E2E variables available to the Codex execution process through an approved secure mechanism. Once the isolated backend is reachable, browser verification can continue without receiving credentials in chat by having the user complete the login step manually and return control.

## Existing database configuration review

**Latest user direction:** configure this pre-start test profile to target the existing schema `webkorps_training`; no application start, migrations, DDL, or account changes until after this review. This latest target replaces the earlier `webkorps_training_e2e` target in the profile. The user reports a backup at `%USERPROFILE%\webkorps_training_before_e2e.sql`, MySQL80 running, and a restricted `wtp_e2e_app` account with SELECT, INSERT, UPDATE on `webkorps_training.*`. Those details are user-provided and were not independently verified through a successful authenticated database connection.

### Configuration now reviewed

`backend/src/main/resources/application-e2e.properties` now specifies:

- Datasource URL: `jdbc:mysql://127.0.0.1:3306/webkorps_training`.
- Username/password: required process environment variables `WTP_E2E_DB_USERNAME` and `WTP_E2E_DB_PASSWORD`.
- `spring.flyway.enabled=false`, `spring.flyway.clean-disabled=true`, and `spring.sql.init.mode=never`.
- `spring.jpa.hibernate.ddl-auto=validate`; Hibernate may inspect schema mappings but does not create/update schema objects.
- JWT secret required from `WTP_E2E_JWT_SECRET`.
- No bootstrap-manager properties; the E2E profile does not need manager seed credentials.

`ManagerSeeder` is the only `CommandLineRunner`/`ApplicationRunner` found. It is now annotated `@Profile("!e2e")`, which excludes its account lookup/creation from the `e2e` profile. The only other startup hook found is `TrainingFileStorageService.initialize()` (`@PostConstruct`); it checks that the configured S3 bucket name is non-empty and does not write database or S3 data. No other startup runner, post-construct hook, or application-ready/context event listener was found in backend main sources.

### Startup data-safety checks

| Check | Result | Evidence |
|---|---|---|
| Datasource schema in E2E profile | **PASS (static configuration)** | Exact configured schema is `webkorps_training`, as requested. `SPRING_DATASOURCE_URL` is unset in the current process, so no environment override was observed. No connection was made to verify effective runtime configuration. |
| Flyway migrations | **PASS (static configuration)** | `spring.flyway.enabled=false`; no migration was run. |
| Hibernate DDL | **PASS (static configuration)** | `spring.jpa.hibernate.ddl-auto=validate`. |
| SQL initialization | **PASS (static configuration)** | `spring.sql.init.mode=never`. |
| Manager seeder | **PASS (static configuration)** | `ManagerSeeder` is excluded under profile `e2e`; no manager account is looked up or created at startup under this profile. |
| Other automatic database writes | **PASS (source inspection)** | No other runner/event listener was found. The S3 `@PostConstruct` only validates a bucket-name setting. |
| Existing records / user accounts | **PASS (not touched)** | No database operation or application startup occurred in this review. |
| Authenticated DB connectivity / database contents | **NOT VERIFIED** | No usable `WTP_E2E_DB_PASSWORD` is available to this process. |
| Backend/frontend start or browser workflow | **NOT RUN** | Explicitly deferred until configuration review; not run in this turn. |

**Important scope:** `webkorps_training` is an existing application database, and the configured account can insert/update rows. Future application requests can therefore change existing data even though startup seeders and DDL are disabled. No write workflow has been run. The prior user instruction prohibited E2E write workflows against the developer database; this turn's request explicitly selects `webkorps_training` for the setup review. Before running write workflows, use curated test records and confirm the intended scope; this report does not claim that existing application data is safe to mutate.

### Environment variables still required

| Variable | Required value/status |
|---|---|
| `WTP_E2E_DB_USERNAME` | Required; set to the user-confirmed `wtp_e2e_app`. Currently unset in the Codex process. |
| `WTP_E2E_DB_PASSWORD` | Required; secret for `wtp_e2e_app`; currently unset and not provided to the agent. Configure through a secure process-scoped prompt/secret mechanism. |
| `WTP_E2E_JWT_SECRET` | Required; Base64 of at least 32 cryptographically random bytes; currently unset. Keep only in process environment/secret store. |
| `SPRING_PROFILES_ACTIVE` | Set to `e2e` only when the backend is deliberately started; currently unset. |
| `SPRING_DATASOURCE_URL` | Must remain unset so the profile's explicit `webkorps_training` URL is used; currently unset. |
| `WTP_E2E_MANAGER_NAME`, `WTP_E2E_MANAGER_EMAIL`, `WTP_E2E_MANAGER_PASSWORD` | Not required; manager seeding is disabled in the `e2e` profile. |
| `WTP_E2E_FILE_STORAGE_PATH` | Optional; defaults to `./data/e2e-training-files`. |

No environment secrets were configured or printed in this turn because the database password and JWT secret were not available to the process. The supplied DB username is known, but the environment variable remains unset. No app was started, no database was connected to, and no migrations, DDL, or account changes were performed. `git diff --check` reported no whitespace errors; only existing Windows LF/CRLF notices appeared.

## Latest full-functional-test attempt (2026-12-01)

The user requested full functional testing and authorized use of `webkorps_training`. This execution environment could not reach the processes reported as running, and no safe authenticated database connection was available. No application process was started/stopped, no database connection/write was attempted, and no S3 operation was attempted.

| Check | Result | Evidence |
|---|---|---|
| Backend `http://localhost:8080/actuator/health` | **BLOCKED** | PowerShell `Invoke-WebRequest` returned “Unable to connect to the remote server”; this process saw no listener on port 8080. |
| Frontend `http://localhost:5173/` | **BLOCKED** | PowerShell `Invoke-WebRequest` returned “Unable to connect to the remote server”; this process saw no listener on port 5173. |
| Browser UI E2E | **NOT RUN** | Browser automation inventory exposed no Chrome browser tab binding. Native Chrome window selection returned a mismatched foreground screenshot (IntelliJ), so UI interaction stopped without submitting or changing anything. |
| Frontend TypeScript + production build (`npm run build`) | **PASS** | `tsc -b` and Vite build completed; 2,283 modules transformed. Vite emitted a non-blocking warning for a minified JS chunk over 500 kB. |
| Frontend lint (`npm run lint`) | **FAIL** | ESLint reports 12 errors: fast-refresh export rule in `AuthProvider.tsx`, missing `cause` on caught-error wrapping in login/register pages, and synchronous setState-in-effect findings in employee tasks, manager approvals, manager dashboard, employee directory, and manager tasks pages. |
| Focused backend tests | **BLOCKED BEFORE TEST EXECUTION** | Maven could not open the shared `%USERPROFILE%\.m2\repository\.locks` lock for the Spring Boot 4.1.2 parent after five attempts. No backend test result was produced by this invocation. |
| Database-backed flows / valid manager and employee login / S3 PDF upload or retrieval | **NOT RUN** | Services and authenticated DB access were unavailable to this execution context. Avoided guessing credentials and avoided writes to the existing database or S3. |

**Current conclusion:** this run verifies that the frontend compiles and bundles, but it does not verify runtime connectivity or any application workflow. Functional statuses in earlier sections remain bounded by their recorded evidence; no new end-to-end feature is promoted to runtime-verified by this attempt.

### Files changed in this configuration review

- `backend/src/main/resources/application-e2e.properties` — targets the requested existing schema, disables Flyway and SQL initialization, sets Hibernate to validate, and removes manager bootstrap placeholders.
- `backend/src/main/java/com/webkorps/platform/identity/config/ManagerSeeder.java` — excludes the existing seeder under the `e2e` profile via `@Profile("!e2e")`; other profiles retain existing behavior.
- `E2E_VERIFICATION_REPORT.md` — records this review and its current blockers.

## Final pre-start check after user environment setup

The user confirmed that the backend PowerShell terminal has the required DB username/password, Base64 JWT secret, `SPRING_PROFILES_ACTIVE=e2e`, and no `SPRING_DATASOURCE_URL`. The agent's separate command environment does **not** inherit that terminal's process variables: names-only checks found `WTP_E2E_DB_USERNAME`, `WTP_E2E_DB_PASSWORD`, `WTP_E2E_JWT_SECRET`, and `SPRING_PROFILES_ACTIVE` unset here. `SPRING_DATASOURCE_URL` is also unset here. No secret values were read or printed.

| Final check | Result | Evidence |
|---|---|---|
| JDBC host/schema | **PASS (static configuration)** | Profile says `127.0.0.1:3306/webkorps_training`. |
| Flyway / SQL init / Hibernate | **PASS (static configuration)** | Flyway disabled; SQL init `never`; Hibernate `validate`. |
| Startup seeder | **PASS (static configuration)** | `ManagerSeeder` has `@Profile("!e2e")`; the `e2e` profile excludes it. |
| MySQL TCP port | **PASS** | `Test-NetConnection 127.0.0.1:3306` returned `True`; this is network reachability only. |
| Restricted DB authentication | **NOT RUN** | The credentials configured in the user's other PowerShell process are not available to the agent process. No DB login was attempted and no data was queried or changed. |
| Runtime active profile/datasource | **NOT VERIFIED** | Expected from configuration to be `e2e` / `webkorps_training`; backend was not started. |
| `/actuator/health` | **NOT RUN** | Backend was not started. |
| Application startup | **NOT RUN** | The Windows Computer Use policy prohibits automating PowerShell/terminal applications, and the agent shell does not inherit the user's terminal environment. Starting a new shell here would lack the required secrets. |

The configured terminal environment is user-reported; this agent cannot launch the backend *from that existing terminal*. To continue without sharing secrets, either launch the backend manually in that configured PowerShell process and tell the agent when it is healthy, or make the variables available to the agent's approved process environment through a secure mechanism. Then the agent can verify health and continue with the existing constraints. No application process, database login, migration, DDL, seed, or data-writing workflow was run in this final check.

## Runtime browser verification after user startup

The user confirmed both services were already running and explicitly requested not to restart or stop them. This pass did not restart or stop the backend. The browser showed:

| Check | Result | Evidence / limitation |
|---|---|---|
| Frontend landing page | **PASS** | `http://127.0.0.1:5173/` rendered the Webkorps Training Platform landing page. User reports HTTP 200; the browser automation surface confirmed successful render but did not expose the document status code. |
| Login page rendering | **PASS** | `http://127.0.0.1:5173/login` rendered the branded sign-in form, email/password fields, and registration links. No credentials were entered. |
| Browser console | **PASS** | Browser console log query for errors/warnings returned an empty list while viewing the login page. |
| Backend health | **PASS** | Browser navigation to `http://localhost:8080/actuator/health` returned `{"groups":["liveness","readiness"],"status":"UP"}`. |
| Frontend API base URL | **PASS (source default)** | `apiClient.ts` resolves `VITE_API_BASE_URL`, defaulting to `http://localhost:8080/api/v1`. In the agent process `VITE_API_BASE_URL` was unset and no frontend `.env` file exists besides `.env.example`; the running Vite process's environment was not inspectable. |
| App-origin API request / Axios traffic | **NOT VERIFIED** | No login was submitted because no valid test credentials were provided. The login page did not visibly trigger an API request. The browser connector did not expose network-event capture for this tab. A direct navigation to a protected manager API path resulted in a browser non-2xx navigation failure, but the exact HTTP status/body was not exposed; this is not counted as successful frontend-to-backend API integration. |
| CORS alignment | **POTENTIAL ISSUE (static configuration)** | Backend default allowed origin is `http://localhost:5173`; frontend was opened at `http://127.0.0.1:5173`. Those are different browser origins. If the running backend did not set `APP_CORS_ALLOWED_ORIGINS` to include the 127.0.0.1 origin, Axios requests from this page will fail CORS. This was not runtime-confirmed because no app-origin API request was made. |
| Read-only authenticated flows | **BLOCKED** | Valid account credentials were unavailable to the agent; no credential guessing was performed. |
| Database/S3 writes | **NOT RUN** | No login, create/update/delete, approval, task, training, or file-upload action was performed. |

The agent had previously started Vite on port 5174 after its shell reported 5173 occupied. Browser navigation to that agent-side port timed out; the user's working frontend at port 5173 was then verified. The 5174 server was not stopped because the user instructed that running services remain untouched. This extra dev server is not evidence of the frontend under test.

**Runtime status at that time:** public frontend and health endpoint were verified, while frontend-origin API traffic and CORS were still unverified. The later “CORS and API recheck at localhost frontend origin” section supersedes that limitation for `http://localhost:5173`. Valid login/JWT and authenticated read-only workflows remain unverified without test credentials. No database records or S3 files were changed.

## CORS and API recheck at localhost frontend origin

The user opened the frontend at `http://localhost:5173` and asked for a no-write recheck. Neither application was restarted or stopped.

### Backend CORS configuration

`SecurityConfig` injects `app.cors.allowed-origins`, with default `http://localhost:5173`. It splits comma-separated origins, trims whitespace, and registers the CORS configuration for `/api/**`. Allowed methods are `GET`, `POST`, `PATCH`, `PUT`, `DELETE`, and `OPTIONS`; allowed headers are `Authorization`, `Content-Type`, and `Accept`; credentials are disabled. No `app.cors.allowed-origins` override is present in the main or E2E properties. `APP_CORS_ALLOWED_ORIGINS` was unset in the agent process. Runtime response headers below confirm that the running backend accepts the localhost frontend origin.

### Actual results

| Check | Result | Evidence |
|---|---|---|
| `OPTIONS /api/v1/manager/tasks` with `Origin: http://localhost:5173`, requested method `GET`, requested header `authorization` | **PASS** | HTTP 200; `Access-Control-Allow-Origin: http://localhost:5173`; allowed methods included GET/OPTIONS and allowed headers included authorization. |
| Unauthenticated `GET /api/v1/manager/tasks` with `Origin: http://localhost:5173` | **PASS (expected access control)** | HTTP 401 with `Access-Control-Allow-Origin: http://localhost:5173`. The protected route was reachable and returned the expected unauthenticated response; no task data was returned. |
| Frontend landing at `http://localhost:5173/` | **PASS** | Browser rendered the WTP landing page. |
| Login at `http://localhost:5173/login` | **PASS** | Branded login form rendered. Browser console error/warning query returned an empty list. No credentials were entered. |
| Frontend API client target | **PASS (source configuration)** | `apiClient.ts` uses `VITE_API_BASE_URL` when set and defaults to `http://localhost:8080/api/v1`; the current agent process had the override unset, and the only frontend `.env*` file present is `.env.example`. |
| Browser-origin Axios request | **NOT RUN** | Login page does not issue a request by itself; no valid test credentials were provided, and none were guessed. The HTTP-level CORS preflight/GET above verifies backend CORS and route reachability but is not recorded as an Axios browser request. |
| Database or S3 write | **NOT RUN** | Requests were limited to health and an unauthenticated protected GET; no records were changed and no files were uploaded. |

**CORS conclusion:** no mismatch remains for the user's current frontend origin `http://localhost:5173`; the running backend returned the matching allow-origin header. The earlier `127.0.0.1:5173` origin differs from this allowed origin, but the user is now using the matching localhost origin. No `SecurityConfig` change was needed or made. Login/JWT and authenticated read-only browser workflows remain unverified without valid test credentials.

## Manager Training Restructuring, Project Tools Branding, and PDF Storage Audit

### Manager Training UI and backend compatibility

Source inspection confirms the manager currently sees a `Preview Employee Training` link, a `ManagerDomainManagementPanel`, and a required active-domain selector in the create-module dialog. The preview link was removed from `frontend/src/features/manager/training/pages/TrainingManagementPage.tsx`; employee training routes/components were not changed. No domain UI was removed because the current manager create flow would stop working without a backend-compatible change.

The module API currently requires a domain in all layers:

- `backend/src/main/resources/db/migration/V4__create_training_modules_and_files.sql` declares `training_modules.domain_id BIGINT NOT NULL` and a foreign key to `training_domains`.
- `backend/src/main/java/com/webkorps/platform/training/module/entity/TrainingModule.java` declares a mandatory `@ManyToOne` and non-null join column.
- `backend/src/main/java/com/webkorps/platform/dto/TrainingModuleCreateRequest.java` validates a domain ID; `TrainingModuleService.createModule` resolves an active domain and stores it.
- `TrainingModuleResponse` currently exposes non-null `domainId` and `domainName`; `TrainingModuleService.toResponse` dereferences the relationship.
- The manager frontend submits `{ domainId, title, description }`; employee pages display `domainName`.

Smallest backward-compatible proposal (not implemented): add a new Flyway version that makes only `training_modules.domain_id` nullable, leaving current domain rows, FK, table, and old API clients intact; make the JPA relationship optional; accept an omitted `domainId` while preserving validation when one is supplied; return nullable domain fields; and adjust frontend response types/display for null domain values. Existing records and domain-based consumers would continue to work. No migration was created or run, and no database/schema was touched. The manager's domain UI must remain until this proposal is approved and implemented end-to-end.

### Project Tools branding

The current local catalog contains 19 tools: Microsoft Teams, Microsoft Outlook, Slack, Zoom, Google Meet, Jira, Trello, Asana, Microsoft Planner, Confluence, SharePoint, Google Drive, GitHub, GitLab, Azure DevOps, TeamViewer, AnyDesk, RemotePC, and Remote Captain. Current manager list/detail and employee list/detail components use generic Lucide `Wrench` icons. `frontend/package.json` has Lucide but no brand-icon package, and no local brand asset set was found. The catalog fixture itself describes the records as fictional presentation data.

No logo mapping was added. An official local SVG source would require an added package/assets, and an authoritative brand mark for “Remote Captain” could not be established from the available repository assets. Do not substitute a generic mark or fabricate an icon. The branding requirement remains incomplete pending an approved asset/source for every catalog item (especially Remote Captain).

### PDF storage architecture

Source trace:

1. Manager `TrainingModuleManagementPage` calls `trainingApi.uploadPdf` and `trainingApi.downloadPdf`.
2. Upload sends multipart `file` plus optional `versionNote` to `POST /api/v1/manager/modules/{id}/files`; the controller binds `@RequestPart("file")`. Download calls `GET /api/v1/modules/{id}/download` and the controller returns `application/pdf`.
3. `TrainingModuleService.uploadPdf` calls `TrainingFileStorageService.store`, then persists file metadata and the generated storage key to `training_module_files`. Rollback cleanup removes an unreferenced object through the same storage service.
4. `TrainingFileStorageService.store` calls `S3Client.putObject`; `loadAsResource` calls `getObjectAsBytes`; cleanup calls `deleteObject`. No local filesystem write/read path is used by this service.
5. `S3Config` supplies `S3Client` using `DefaultCredentialsProvider` and `aws.region`. `application.properties` sets `aws.region=ap-south-1` and names the S3 bucket. `application-e2e.properties` does not override the provider, bucket, or region. Its `app.training.file-storage.location` value is not consumed by the storage service.

Conclusion: PDF bytes are implemented to use AWS S3, while file metadata is stored in MySQL. This is **high confidence from source code/configuration**, but not runtime-verified in this pass: no upload, download, S3 request, database write, or AWS resource access was performed. The E2E profile's local-path property does not activate a local storage fallback.

### Validation results

- Frontend production build: **PASS** (`npm run build`; TypeScript compilation and Vite production build succeeded). Vite reported the existing large-chunk warning (590.22 kB uncompressed JS chunk).
- Frontend lint: **FAIL**, 14 errors in pre-existing/otherwise untouched files, including `AuthProvider.tsx`, login/register pages, task/approval/dashboard/directory pages, `TrainingModuleManagementPage.tsx`, and a caught-error rule in `TrainingManagementPage.tsx`. No lint issue is caused by the removed link/import. No unrelated lint cleanup was performed.
- Backend focused tests: **NOT RUN**. Initial Maven invocation failed opening the shared `.m2` lock; retry with a repo-local Maven cache failed because `repo.maven.apache.org` could not resolve in this environment, so Maven could not resolve the Spring Boot parent POM. No backend test reached compilation/execution and no database connection was made.
- Browser workflow: **NOT RUN** for this UI change. No application process was started, restarted, or stopped.
- Database, migration, file, and AWS effects: **NONE**. No database writes/DDL/migrations, file uploads/downloads, S3 operations, or AWS configuration changes were performed.

### Changes in this pass

- `frontend/src/features/manager/training/pages/TrainingManagementPage.tsx` — removed only the manager's `Preview Employee Training` link and its now-unused `Link` import. Employee-facing training remains untouched.
- `E2E_VERIFICATION_REPORT.md` — appended this source audit, schema/API compatibility proposal, PDF storage finding, and actual validation outcomes.

The direct domain-free technology-module workflow and complete Project Tools branding are **partially integrated / blocked** pending the backend-compatible nullable-domain change and an official asset source for the full tool catalog. No unsupported runtime success is claimed.

**Configuration detail:** The source property `aws.s3.bucket-name` currently resolves from `backend/src/main/resources/application.properties` to `webkorps-training-pdfs-ayush-2026-756536536458-ap-south-1-an`; region is `ap-south-1`, and `S3Config` uses `DefaultCredentialsProvider`. This records source configuration only, not a live AWS account/bucket verification. Current icon mapping is the same generic Lucide `Wrench` for each of the 19 catalog entries; no official brand icon has been added.

## Domain-Free Technology Modules and Project Tools Branding Implementation

This section supersedes the earlier proposal-only and generic-icon findings above for the implementation described here. No running app was restarted, no migration was run, and no database or S3 writes were performed.

### Technology modules

- Manager module creation now treats the technology/module title as the primary name and no longer requires choosing a training domain. Domain IDs remain accepted for compatibility with existing clients.
- Backend module creation accepts a missing or null `domainId`; when provided, the existing active-domain validation remains in force. Updates preserve the relationship when `domainId` is omitted and clear it only when the JSON property is explicitly null. Existing domains, foreign key, and domain relationships are retained.
- Module response mapping is null-safe, and the repository browse/count queries use an explicit `LEFT JOIN` so domain-free modules remain visible in unfiltered results. Existing domain filters still filter by the associated domain.
- Employee pages render and search modules without assuming a domain name. Manager and employee module lists are backed by API responses; they do not fall back to fixtures if the request fails.
- Added `V6__make_training_module_domain_optional.sql`, which only changes `training_modules.domain_id` to nullable. It has **not** been applied. A migration or repository integration test against MySQL was not run because the dedicated disposable test database and credentials are unavailable to this process. The existing `webkorps_training` database was not connected to for this change and was not modified.

### Project Tools brand icons

- Added local SVG assets and a shared icon component for Microsoft Teams, Microsoft Outlook, Slack, Zoom, Google Meet, Jira, Trello, Asana, Microsoft Planner, Confluence, SharePoint, Google Drive, GitHub, GitLab, Azure DevOps, TeamViewer, and AnyDesk.
- RemotePC and Remote Captain use labeled initials because an authoritative source asset was not identified. Sources and licensing notes are in `frontend/public/project-tool-icons/SOURCES.md`, `SIMPLE_ICONS_LICENSE.md`, and `SIMPLE_ICONS_DISCLAIMER.md`.
- Manager and employee Project Tools lists and detail pages now use the shared brand component. This change covers presentation icons; it does not add backend Project Tools persistence or change their prior integration status.

### Exact files changed for this implementation

- Backend source: `backend/src/main/java/com/webkorps/platform/dto/TrainingModuleCreateRequest.java`, `backend/src/main/java/com/webkorps/platform/dto/TrainingModuleUpdateRequest.java`, `backend/src/main/java/com/webkorps/platform/training/module/entity/TrainingModule.java`, `backend/src/main/java/com/webkorps/platform/training/module/repository/TrainingModuleRepository.java`, and `backend/src/main/java/com/webkorps/platform/training/module/service/TrainingModuleService.java`.
- Migration: `backend/src/main/resources/db/migration/V6__make_training_module_domain_optional.sql` (created, not executed).
- Backend tests: `backend/src/test/java/com/webkorps/platform/training/module/service/TrainingModuleServiceTest.java`, `backend/src/test/java/com/webkorps/platform/controller/TrainingModuleControllerSecurityTest.java`, and `backend/src/test/java/com/webkorps/platform/training/module/repository/TrainingModuleRepositoryIntegrationTest.java` (integration test updated but not run).
- Frontend API/types and module screens: `frontend/src/services/apiTypes.ts`, `frontend/src/services/platformApi.ts`, `frontend/src/features/manager/training/pages/TrainingManagementPage.tsx`, `frontend/src/features/manager/training/components/CreateModuleDialog.tsx`, `frontend/src/features/manager/training/components/ManagedModuleTable.tsx`, `frontend/src/features/manager/training/pages/TrainingManagementLibraryPage.tsx`, `frontend/src/features/manager/training/pages/TrainingModuleManagementPage.tsx`, `frontend/src/features/manager/training/types/trainingManagement.types.ts`, `frontend/src/features/employee/training/pages/TrainingModulesPage.tsx`, and `frontend/src/features/employee/training/pages/TrainingModuleDetailsPage.tsx`.
- Project Tools icon use: `frontend/src/features/training/components/ProjectToolIcon.tsx`, `frontend/src/features/employee/training/components/ProjectToolsNavigation.tsx`, `frontend/src/features/employee/training/pages/ProjectToolsPages.tsx`, `frontend/src/features/manager/training/components/ProjectToolsManagementPanel.tsx`, and `frontend/src/features/manager/training/pages/ProjectToolManagementDetailsPage.tsx`.
- New static assets/docs: `frontend/public/project-tool-icons/` (17 SVG brand assets, source/license/disclaimer documentation; two catalog entries use initial fallbacks).
- Removed obsolete fixture: `frontend/src/features/manager/training/fixtures/trainingManagementPresentationData.ts`.
- This report: `E2E_VERIFICATION_REPORT.md`.

### Validation and runtime status

- Frontend production build: **PASS**. `npm run build` completed TypeScript compilation and Vite production bundling. Vite emitted its existing advisory that the largest minified chunk is over 500 kB.
- Focused backend tests: **PASS**, 24 tests, 0 failures/errors/skips, covering module service behavior, controller access rules, and file storage unit tests. Command selected `TrainingModuleServiceTest`, `TrainingModuleControllerSecurityTest`, and `TrainingFileStorageServiceTest`; no Spring database integration context was used.
- Frontend lint: **FAIL**, 12 repository-wide errors remain in already-modified integration files. The two module-page issues encountered during this work were corrected (preserve caught exception as `cause`; render invalid module IDs without setting state synchronously in an effect). A targeted ESLint run across the changed module and Project Tools components passed. The 12 repository-wide diagnostics remain in `AuthProvider.tsx`, login/register pages, employee task page, approvals page, manager dashboard, employee directory, and manager task page. No unrelated lint cleanup was made.
- `git diff --check`: **PASS**, with only Windows line-ending notices.
- Browser runtime for the newly domain-free creation/update and icon mapping: **NOT RUN**. The migration is pending application in a verified disposable database, and the user’s running E2E backend must remain untouched.
- PDF/S3: **UNCHANGED**. No upload/download or AWS access was performed; the existing source-traced S3 behavior and runtime limitation remain as documented above.

## Employee Module PDF Preview and Empty Catalog Follow-up

- `frontend/src/features/employee/training/pages/TrainingModuleDetailsPage.tsx` now offers **Preview PDF** and **Download PDF**. Preview loads the existing authenticated download endpoint and displays the returned PDF blob in an inline frame; download retains the same endpoint and filename behavior.
- `frontend/src/features/employee/training/pages/TrainingModulesPage.tsx` now shows **No modules available** only after a successful empty API response. API failures show the request error without incorrectly presenting an empty catalog.
- The API client clears stored credentials on HTTP 401, and `RequireAuth` redirects to `/login` when the auth context has no user. Both module detail and PDF download endpoints require authentication. Therefore a login redirect during download indicates an HTTP 401 (for example, missing, expired, or rejected JWT), whereas the backend reports a missing module/PDF as a not-found error. A valid test login was not available in this pass, so the reported redirect was not reproduced in-browser and its exact response was not captured.
- Frontend production build: **PASS** after this follow-up. Targeted ESLint for both changed employee module screens: **PASS**. Browser runtime: **NOT RUN**.
- S3 status: **NOT verified live**. Source shows `TrainingFileStorageService` uploads and reads PDF objects through AWS SDK `S3Client` with the configured region/bucket and `DefaultCredentialsProvider`; focused service tests use mocked S3 behavior. No AWS credentials, live bucket operation, or upload/download test was performed, so we cannot say S3 is working perfectly.

## PDF Authentication and S3 Verification Follow-up

- Request path: employee detail calls `trainingApi.downloadPdf(module.id)`; `platformApi.ts` uses the shared `apiClient` with `responseType: 'blob'`. Its request interceptor attaches `Authorization: Bearer <token>` when `localStorage['wtp.accessToken']` exists. The failure report alone does not contain a captured original request header or response, so whether the user's original request had a token **cannot be proven**. Static inspection confirms the current authenticated request path does attach it when stored.
- Auth policy: `/api/v1/modules/{id}/download` is covered by `SecurityConfig`'s `.anyRequest().authenticated()` rule. Backend permits an authenticated employee to download only a published module's latest file; managers may access non-archived module files. The frontend interceptor clears auth only for HTTP 401, not 403/404/5xx. Therefore the login redirect follows an actual 401; a missing PDF is a 404 and does not trigger logout. No security rule was weakened.
- PDF API now returns the blob and the backend's `Content-Disposition` filename, with a module-title fallback. Employee preview and download both use this response; the manager download was updated for the same return type. Object URLs are revoked after download initiation or preview replacement/unmount. The existing API error helper distinguishes 401, 403, 404, server errors, and network errors. Empty catalogs display a no-modules state only after a successful empty response; API failures remain errors.
- S3 source trace: manager upload reaches `POST /api/v1/manager/modules/{id}/files`, then `TrainingModuleService.uploadPdf`, then `TrainingFileStorageService.store`, which validates PDF extension, MIME and header and calls `S3Client.putObject` in `training-pdfs/` with AES256 server-side encryption. File metadata is saved in `training_module_files` with the S3 key and SHA-256. Employee download reaches `GET /api/v1/modules/{id}/download`, loads latest metadata, then calls `S3Client.getObjectAsBytes`. Runtime uses AWS SDK `DefaultCredentialsProvider`; region is `ap-south-1`; bucket comes from `aws.s3.bucket-name` in application properties. Expected least-privilege operations are `s3:PutObject`, `s3:GetObject`, and `s3:DeleteObject` for the specific bucket/prefix; cleanup uses DeleteObject. No bucket policy or IAM attachment was changed or validated.
- Live AWS verification was not attempted. The request requires explicit authorization before uploading even a temporary test file, and that authorization was not provided. Existing training objects were not touched. S3 is source-code verified only, not runtime verified.
- Validation for this follow-up: frontend production build **PASS**; targeted ESLint for the changed API/module screens **PASS**. No frontend test runner is configured in `package.json`. Backend S3 unit tests previously passed with mocked S3; no live AWS call, DB migration, DB write, app restart, or browser workflow was run.
- Changed files in this follow-up: `frontend/src/features/employee/training/pages/TrainingModuleDetailsPage.tsx`, `frontend/src/features/employee/training/pages/TrainingModulesPage.tsx`, `frontend/src/services/platformApi.ts`, `frontend/src/features/manager/training/pages/TrainingModuleManagementPage.tsx`, and this report.

## Spring Boot Fundamentals versus Java Fundamentals Bug Investigation

- Both catalog entries use the same `TrainingModulesPage` link `/employee/training/${module.id}`. The detail screen converts that route parameter to a number and calls the same `/api/v1/modules/{id}` endpoint. Both preview and download call `/api/v1/modules/{id}/download` through the same Axios instance; the request interceptor conditionally adds the stored Bearer token. The only code-level variable between module flows is the API-returned module ID and corresponding file metadata.
- Backend security requires authentication for the detail and download APIs. For an authenticated employee, the service allows file download only for a published module. Missing module/file and a missing S3 key map to 404. Other S3 runtime failures are wrapped as `TrainingFileStorageException`, which is not handled by the security entry point and should not become 401. Thus the inspected code does not explain a module-specific login redirect from a bad S3 key.
- **Exact module-level root cause remains unproven.** This environment does not have the two records' IDs or a safe read-only database session. The report did not include the failing/successful response status, Authorization-header presence booleans, sanitized server exception, module metadata or storage-key comparison. No database or S3 query was made, and no sensitive values were logged. Consequently we cannot state whether Spring Boot Fundamentals has an absent/stale PDF row, wrong key, non-published status, or a rejected/missing token on its failing request. No module record was changed.
- Frontend build and targeted ESLint passed for the module screens and API client. The focused backend Maven command was attempted but stopped before tests because Maven could not open the shared artifact lock for the cached Spring Boot parent POM under `%USERPROFILE%\.m2\repository\.locks`; no test executed in this run. Earlier focused unit tests are reported in the prior section, but do not prove live module records or S3 state.
- Java Fundamentals and Spring Boot Fundamentals were **not runtime-verified in this pass**. Services were not restarted/stopped. The next evidence needed to identify the exact data/API cause is a sanitized comparison for both module IDs: module status and domain nullable state; latest file metadata fields excluding the full S3 key (presence/format can be indicated); download HTTP status; Authorization header present yes/no; sanitized response; backend exception class and whether `GetObject` was reached. Alternatively, a read-only query against an approved connection can establish each latest file row, without changing the records.

## Manager Domain-Free Module Creation and Deletion Follow-up

The user reports the Spring Boot Fundamentals module had no PDF uploaded, while Java Fundamentals did. Source confirms `getLatestPdf` throws `ResourceNotFoundException` when no metadata row exists, which should become HTTP 404; the Axios interceptor clears auth only for HTTP 401. The frontend now gives this PDF 404 the explicit message “No PDF has been uploaded for this module yet.” The user's observed login redirect was not reproduced here, so the no-PDF explanation is recorded as user-reported, not independently confirmed as the cause of a 401.

The screenshot shows `Domain ID is required` from the manager create flow. Current workspace source already has optional `domainId`; the screenshot therefore reflects an older running backend build or environment. The current source implementation can create domain-free modules, but the active database must have V6 applied before storing null `domain_id`. No application was restarted and no migration was run.

Manager deletion implementation added:

- New manager-only `GET /api/v1/manager/modules` returns all statuses, so drafts and archived modules are available after refresh.
- New manager-only `DELETE /api/v1/manager/modules/{id}` removes associated file metadata and the module in one transaction. S3 cleanup of its associated keys runs only after successful DB commit; if there is no active transaction synchronization (unit context), cleanup runs after repository deletes.
- Manager list includes a per-module delete action with a destructive-action confirmation. No records were deleted in this task.
- Domain-free creation contract retained; no schema changes beyond the existing, unexecuted V6 migration.

Validation: frontend build **PASS** and targeted ESLint **PASS**. Maven focused tests could not start because Maven cannot open the shared artifact lock for the cached Spring Boot parent POM; no backend tests ran during this follow-up. No database/S3 access, app restart, migration, or browser workflow occurred. The running backend must be redeployed/restarted by the user at an appropriate time to pick up these API changes, and V6 must be applied through the approved schema process before creating domain-free rows.

Files changed for this follow-up: `backend/src/main/java/com/webkorps/platform/controller/TrainingModuleController.java`, `backend/src/main/java/com/webkorps/platform/training/module/repository/TrainingModuleFileRepository.java`, `backend/src/main/java/com/webkorps/platform/training/module/service/TrainingModuleService.java`, `backend/src/test/java/com/webkorps/platform/controller/TrainingModuleControllerSecurityTest.java`, `backend/src/test/java/com/webkorps/platform/training/module/service/TrainingModuleServiceTest.java`, `frontend/src/services/platformApi.ts`, `frontend/src/features/manager/training/pages/TrainingManagementPage.tsx`, `frontend/src/features/manager/training/pages/TrainingManagementLibraryPage.tsx`, `frontend/src/features/manager/training/components/ManagedModuleTable.tsx`, `frontend/src/features/manager/training/hooks/useTrainingManagementContext.ts`, and this report.

## Urgent Recovery Attempt

### Runtime and access evidence

- `netstat -ano` showed no listeners on ports 5173, 5174, or 8080 in this process environment. Requests to `http://localhost:5173/` and `http://localhost:8080/actuator/health` failed at the connection layer. The application processes could not be identified through CIM because process query access was denied. No service was restarted or started.
- This process had no environment variable names matching the WTP, Spring datasource, DB/MySQL, AWS, or Vite prefixes. No local application log files were found. The dedicated test profile points to `webkorps_training_test`, but `WTP_TEST_DB_USERNAME` and `WTP_TEST_DB_PASSWORD` are unavailable. The `e2e` profile targets the existing `webkorps_training` database, so it was not launched.
- The default backend profile also points to `webkorps_training`; it was not launched. No database login or query, migration, DDL, record change, or S3 operation occurred.

### Authentication source trace

Static code shows the frontend posts `{ email, password }` to `/api/v1/auth/login`; backend returns `accessToken`, `tokenType`, `userId`, `email`, and enum `role`. `AuthProvider` stores the token under `wtp.accessToken`, stores role/user under `wtp.user`, and updates auth state. `RequireAuth` routes based on `MANAGER`/`EMPLOYEE`; the Axios request interceptor adds the bearer token when present; the backend filter validates JWT, looks up an approved user, and sets role authority. No response contract mismatch was found in source.

Actual login status, token persistence, role state, and dashboard navigation were **not captured** because neither service was reachable and no approved credentials were supplied through this process. The manager login root cause is therefore **unknown**; possibilities such as bad credentials, manager account not approved/present, stale service, or token mismatch cannot be distinguished without runtime evidence. No account changes or credential guessing were performed.

### Recovery validation

- Frontend production build: **PASS** (`npm run build`; Vite reported the existing >500 kB chunk advisory).
- Targeted ESLint: **FAIL** with four pre-existing diagnostics: one fast-refresh export rule in `AuthProvider.tsx` and three `preserve-caught-error` diagnostics in `LoginPage.tsx`. These do not establish the login failure cause; no unrelated lint changes were made.
- Backend tests: **NOT RUN**. The shared Maven repository invocation failed opening its artifact lock. A separate repository at `backend/target/m2-e2e` avoided the shared lock, but its Spring Boot parent POM was absent and Maven Central DNS resolution failed (`repo.maven.apache.org` unknown host). No tests ran.
- V6 remains unapplied. Applying it to `webkorps_training` still requires explicit approval naming that database and migration. The manager all-status list/delete endpoints are source changes only and are not available until the backend is built and deployed.
- End-to-end acceptance is **BLOCKED** by absent running services in this environment, missing secure test-account/database variables, no backend logs, and unavailable Maven dependency resolution. No runtime workflow is claimed successful.

## Manager PDF Upload Feedback and Document Count Follow-up

- Manager module responses now include `documentCount`, backed by the persisted `training_module_files` rows. The manager list uses this API count instead of the previous hardcoded zero. On successful upload, the detail screen increments its count and informs the parent manager list state immediately, so returning to the library in the same session reflects the new count; a fresh list load reads the persisted backend count.
- The upload action now opens a modal overlay with the existing Webkorps icon loader, upload progress, and a keep-page-open message. On completion it displays the uploaded filename, size, success status, and updated count. Failed uploads close the progress overlay and retain an error message.
- Manager module rows have a stronger tinted hover/focus affordance and a high-contrast **Open module** action, with copy explaining what selecting a module allows.
- Files changed: `backend/src/main/java/com/webkorps/platform/dto/TrainingModuleResponse.java`, `backend/src/main/java/com/webkorps/platform/training/module/repository/TrainingModuleFileRepository.java`, `backend/src/main/java/com/webkorps/platform/training/module/service/TrainingModuleService.java`, `backend/src/test/java/com/webkorps/platform/controller/TrainingModuleControllerSecurityTest.java`, `backend/src/test/java/com/webkorps/platform/training/module/service/TrainingModuleServiceTest.java`, `frontend/src/services/apiTypes.ts`, `frontend/src/features/manager/training/pages/TrainingModuleManagementPage.tsx`, `frontend/src/features/manager/training/pages/TrainingManagementPage.tsx`, `frontend/src/features/manager/training/pages/TrainingManagementLibraryPage.tsx`, `frontend/src/features/manager/training/components/ManagedModuleTable.tsx`, `frontend/src/features/manager/training/types/trainingManagement.types.ts`, `frontend/src/features/manager/training/hooks/useTrainingManagementContext.ts`, and this report.
- Frontend production build and targeted ESLint for changed manager screens/types: **PASS**. `git diff --check`: **PASS** with existing Windows line-ending notices. Backend tests were not runnable in this environment due Maven Central DNS failure and the unavailable cached Spring Boot parent POM (blocker documented above). No browser upload was executed, no app was restarted, and no database/S3 record or object was changed.

## Recovery continuation - 2026-12-01

### API operation map from the current frontend service layer

All paths below are relative to `/api/v1` and were compared with the backend controller mappings.

| Frontend operation | Backend route | Access / status |
|---|---|---|
| Login, registration | `POST /auth/login`, `POST /auth/register` | Public; routes exist |
| Manager summary, employee queue, approval | `GET /manager/dashboard/summary`, `GET /manager/employees`, `GET /manager/employees/{id}`, `PATCH /manager/employees/{id}/approve`, `PATCH /manager/employees/{id}/reject` | Manager; routes exist |
| User profile lookup | `GET /users/{id}` | Authenticated; service enforces manager or self access |
| Training domains | `GET /domains`, manager `POST/PATCH /manager/domains...` | Authenticated catalog read; manager writes; routes exist |
| Training modules | `GET /modules`, `GET /modules/{id}`, manager `GET/POST /manager/modules`, `PATCH /manager/modules/{id}`, publish/archive, `DELETE /manager/modules/{id}` | Authenticated catalog/detail; manager writes; routes exist |
| Module PDFs | Manager `POST /manager/modules/{id}/files`; authenticated `GET /modules/{id}/download` | Routes exist; S3/database runtime not verified |
| Employee tasks | `GET /tasks`, `GET /tasks/{id}`, `PATCH /tasks/{id}/status`, `POST /tasks/{id}/remarks` | Authenticated; employee ownership enforced server-side |
| Manager task operations | `GET/POST /manager/tasks`, `PATCH /manager/tasks/{id}`, `POST /manager/tasks/{id}/assign` | Manager; routes exist |
| Project Tools | Uses the training module/domain APIs and client-side navigation | No independent Project Tools backend resource was found |

The route comparison is source inspection, not proof that the live database contains data or that deployed backend code matches this workspace. Client pagination/search parameters and response shapes compile, but only live requests can confirm deployment compatibility.

### Additional verification and safe test-profile correction

- `git diff --check`: **PASS** (only existing LF/CRLF working-copy notices).
- Frontend TypeScript checks (`npx tsc -p tsconfig.app.json --noEmit --incremental false` and the equivalent `tsconfig.node.json` command): **PASS**. `npx vite build`: **PASS**, 2,283 modules transformed; existing bundle advisory remains (588.28 kB JS chunk).
- The requested `npm run build` invocation was **BLOCKED by sandbox filesystem permissions**, because TypeScript could not write the configured build-info files below `frontend/node_modules/.tmp` (`EPERM`). The equivalent explicit no-emit type checks plus Vite production bundle completed successfully without writing to `node_modules`.
- Targeted ESLint: **FAIL**, four diagnostics in `AuthProvider.tsx` and `LoginPage.tsx` (one fast-refresh export rule and three caught-error-cause rules). These are existing workspace diagnostics and no unrelated lint changes were made.
- Backend tests: **NOT RUN**. `mvn` is not on PATH; the checked-in Windows wrapper failed while invoking its PowerShell bootstrap. Calling the existing Maven 3.10.1 distribution directly in offline mode failed before project compilation because `spring-boot-starter-parent:4.1.2` is absent from the local artifact cache. No Maven cache files were deleted and no network dependency fetch was attempted.
- The E2E profile was inspected and found to target `webkorps_training` with Flyway disabled despite its isolation comments. It is now corrected to target only `webkorps_training_e2e` with Flyway enabled and Hibernate validation. This edits configuration only; no database connection or migration was run. `WTP_E2E_DB_USERNAME`, `WTP_E2E_DB_PASSWORD`, and `WTP_E2E_JWT_SECRET` are absent, so profile startup remains unverified.
- The source-only authentication trace remains internally consistent. Live manager/employee sign-in, token persistence, role redirects, module-specific PDF requests, CRUD workflows, and logout remain **NOT VERIFIED** because ports 5173/8080 had no listeners. The module-specific Spring Boot Fundamentals redirect root cause remains unproven; the earlier report's missing-PDF explanation is user-reported only.
- Database migration V6 remains unapplied to `webkorps_training`. S3 credentials, bucket access, and objects were not queried or modified. No account, record, PDF, or S3 object was changed.

### Current blockers

1. Start or provide reachable frontend/backend processes and approved demo accounts to capture actual manager and employee login plus dashboard evidence.
2. Provide isolated MySQL credentials for `webkorps_training_e2e`; create/confirm that dedicated schema before running the E2E profile. Do not use the default `webkorps_training` datasource for write tests.
3. Restore Maven parent/dependency availability through the approved repository/network path, then run the focused security/service tests and isolated database tests.
4. To identify the Spring Boot Fundamentals PDF failure, capture sanitized module ID/status, file-row presence, download HTTP status, Authorization-header presence, and backend exception class for both Spring Boot and Java modules.
5. Live S3 upload/download requires a dedicated test prefix or bucket and explicit approval per the project safety instructions; it was not attempted.

## Local Windows E2E session - 2026-12-01

This section records the latest live checks performed in the user's Chrome/IntelliJ/Workbench environment. A PASS below means the described behavior was observed; it does not imply unobserved API status, DB persistence, or S3 state.

### Runtime and authentication

| Feature | Status | Test and result |
|---|---|---|
| Frontend availability | **PASS** | `GET http://localhost:5173/` returned HTTP 200; local Chrome rendered the Webkorps landing page and login form. |
| Backend availability | **PASS** | `GET http://localhost:8080/actuator/health` returned HTTP 200 with `status: UP`. |
| Port/process inventory | **BLOCKED** | PowerShell `Get-NetTCPConnection` reported no listeners/owners for 5173, 8080, or 3306, despite successful HTTP requests and a connected Workbench window. The process sandbox did not expose the host listener table. |
| Active Spring profile / datasource | **PARTIALLY VERIFIED** | IntelliJ run configuration showed no named profile override; `application.properties` configures `jdbc:mysql://localhost:3306/webkorps_training`, Flyway enabled, Hibernate `validate`. Runtime `/actuator/env` returned HTTP 401 and is not exposed. Effective runtime overrides therefore remain unconfirmed. |
| Database connection | **BLOCKED** | The app served live manager data, but IntelliJ had no configured DB connector. Workbench was connected as `root@localhost:3306`; no SQL was issued because this is an unrestricted root session. No independent least-privilege connection or DB-only health result was available. |
| Invalid login | **PASS** | Sent a dummy, random nonexistent account to `POST /api/v1/auth/login`; actual response HTTP 401, empty response body. No real account was used. |
| Unauthenticated API access | **PASS** | `GET /api/v1/modules` without a bearer token returned HTTP 401. |
| CORS | **PASS** | Browser-origin preflight `OPTIONS /api/v1/modules` with origin `http://localhost:5173` returned HTTP 200 and allowed that origin plus the `authorization` header. |
| Manager login and dashboard | **PASS** | User manually signed in in Chrome; manager dashboard rendered live summary values (4 approved employees, 0 pending, 1 published module). No credential or token was read by the agent. |
| Manager reload persistence | **PASS** | Reloaded `/manager`; the manager dashboard returned after page load with the manager session still active. |
| Manager logout | **PASS** | Used the app's account menu and confirmed its sign-out dialog; app returned to `/login`. |
| Protected route while signed out | **PASS** | Navigated to `/employee/my-tasks` after logout; app redirected to `/login`. |
| Role-specific route guard | **PASS** | While signed in as manager, direct navigation to `/employee` redirected to `/manager`. |
| Manager API authorization | **PARTIALLY VERIFIED** | Manager-protected pages rendered while signed in; unauthenticated modules API returned 401. A manager-vs-employee API request status comparison was not captured. |

### Manager and training workflows

| Feature | Status | Test and result |
|---|---|---|
| Manager directory | **PASS** | `/manager/employees` rendered four approved records on page 1 of 1. |
| Directory search | **PASS** | Entered `Amit`; result count narrowed from 4 to 1. |
| Directory pagination | **NOT TESTED** | Only one page existed; previous/next were disabled, so a second-page transition was unavailable. |
| Manager employee profile | **PASS** | Opened employee profile route `/manager/employees/3`; details and one assigned task rendered. No profile edits were made. |
| Approval queue | **PASS** | Page rendered 0 pending, 4 approved, and 1 rejected account across 5 records. |
| Approve/reject actions | **BLOCKED** | No pending record existed to approve. No existing employee was changed or rejected. |
| Manager task listing | **PASS** | `/manager/tasks` rendered two existing tasks with assignment/status summaries. |
| Task create/assign | **NOT TESTED** | Assignment form rendered after its employee lookup completed. No form was submitted; no task or assignment was written. |
| Manager training listing | **PASS** | `/manager/training` rendered one published module (`devops`, ID 5); Java Fundamentals and Spring Boot Fundamentals were not present in this manager listing. |
| Module details/edit form | **PASS** | `/manager/training/5` rendered editable title/description, archive, and PDF controls. No edit/archive was submitted. |
| Module create without domain | **BLOCKED** | Create dialog opened, but exposes only technology name and description; no domain selector. Submission was deferred because the effective DB schema/V6 state was not verified. |
| Module create with domain | **BLOCKED** | No domain selector exists in the observed manager form. No API write was attempted. |
| Module update/delete | **NOT TESTED** | No update or deletion was submitted; existing module data was preserved. |
| PDF download | **PASS (UI outcome)** | Clicking “Download latest PDF” produced a browser download named for the existing `devops` module, 265 KB, status Done. The HTTP status and S3 object key were not directly captured. The page simultaneously reported 0 documents, so the list metadata/count and downloadable content are inconsistent. |
| PDF upload / S3 metadata | **NOT TESTED** | No upload was attempted. No S3 object or MySQL file metadata was created or inspected. |
| Project Tools management | **FAIL** | The manager page itself rendered and categories expanded, but explicitly says changes stay in presentation state and that its backend API is unavailable. Persistence/CRUD management is not integrated. No category/tool was changed. |
| Dashboard reports | **NOT IMPLEMENTED** | Manager dashboard displays “Reports — Not yet implemented.” |

### Employee workflows and requested modules

| Feature | Status | Test and result |
|---|---|---|
| Employee login | **PASS** | User manually signed into the employee account in Chrome; the employee layout identified the session as Ayush Dubey Employee. No credentials or tokens were read by the agent. |
| Employee dashboard | **PASS** | `/employee` rendered live summary values: 1 published module, 1 completed task, 0 open, and 0 in-progress. Dashboard labels also show training/assignment/progress/notification areas as not implemented. |
| Employee profile | **PASS** | Employee profile route rendered approved account details. The page states employee code/department and profile editing are not exposed through self-service. |
| Employee My Tasks | **PASS** | `/employee/my-tasks` rendered one completed assigned task. No task status was changed. |
| Employee catalog | **PASS (limited)** | `/employee/training` rendered exactly 1 published module, `devops` (ID 5). Java Fundamentals and Spring Boot Fundamentals were absent from the employee catalog. |
| Employee catalog search / filtered-empty state | **PASS** | Searching `Java Fundamentals` and `Spring Boot Fundamentals` each produced `0 published modules` and the “No modules available” state; clearing search restored the one `devops` module. A truly empty database catalog was not available. |
| Employee module details | **PASS (limited)** | Opened `/employee/training/5`; published `devops` title/description and Preview PDF / Download PDF controls rendered. |
| Employee PDF preview | **FAIL — critical content/privacy issue** | Preview opened successfully, but its six-page contents were personal recruiting/resume material unrelated to the `devops` training module. No PDF contents or personal details are reproduced in this report. Further PDF interaction was stopped. This demonstrates wrong-content association or storage/metadata contamination; the precise DB/S3 root cause is not established. |
| Employee PDF download | **BLOCKED** | Not attempted after preview exposed unrelated personal information. Must not distribute this current module PDF. |
| Missing-PDF state | **NOT TESTED** | The current module had a downloadable/previewable PDF object; no module without a PDF was available. |
| Java Fundamentals vs Spring Boot Fundamentals | **FAIL (catalog availability)** | Neither requested module appeared in the manager or employee listings. Their actual module IDs, metadata associations, and authenticated file requests could not be compared. |
| Employee task status update | **NOT TESTED** | Existing task was already completed; no status update was submitted. |
| Employee Tracker navigation | **FAIL — not implemented** | `/employee/tracker` renders “Coming Soon” and states tracker features are not available. |
| Employee Project Tools navigation | **PASS (navigation; preview data only)** | The initial employee dashboard/sidebar omitted an entry despite an existing route. Added a dashboard card and sidebar link. Reloaded the running app, confirmed both links, then opened `/employee/training/project-tools`; five categories rendered. The page explicitly labels records as presentation data, and uploaded files as browser-session local. No manager/employee Project Tools persistence API is available. |

### Database, storage, and automation

- Database: configured default URL is `webkorps_training`; runtime override and migration history for the active schema were not independently confirmed. Agent-issued SQL queries: **0**. Inserts/updates/deletes/DDL: **0**. V6 was not applied. No test records were created or cleaned up.
- S3: no upload, delete, object listing, or credential check was performed. The module PDF download completed through the application but does not independently prove which storage backend/object served it.
- `npm run build`: **PASS**; TypeScript and Vite build completed, 2,283 modules transformed; JS chunk advisory around 590 kB.
- Targeted ESLint: **FAIL** with the same four diagnostics in `AuthProvider.tsx` and `LoginPage.tsx` (fast-refresh export and missing caught-error causes).
- IntelliJ project build: **PASS**, `isSuccess=true`, no problems.
- Maven compile/tests: **BLOCKED** before compilation because Maven Central requests are denied (`Permission denied: getsockopt`) and `spring-boot-starter-parent:4.1.2` is absent from the local cache. No backend tests executed; no Maven cache was deleted.
- `git diff --check`: **PASS**; only existing LF/CRLF notices.
- Files changed in this E2E session: `E2E_VERIFICATION_REPORT.md` only. No application source, database, or S3 object was changed.

### Deployment readiness

**Not ready for deployment sign-off.** Manager and employee dashboards, manager reload persistence and logout, role route guards, directory search, approvals overview, task lists, catalog search behavior, and one manager-side PDF download were observed. A critical PDF content mismatch was reproduced in the employee preview: the published `devops` module serves unrelated personal recruiting/resume material. Do not demo or distribute that PDF until the association is corrected and verified. Java Fundamentals and Spring Boot Fundamentals are absent from the live catalog. Project Tools management is explicitly presentation-only, the employee Tracker is a Coming Soon page, and the manager module create UI lacks domain selection. Write workflows, live DB identity/migration state, S3 upload/metadata behavior, and backend automated tests remain unverified.

## Project Tools video persistence implementation - 2026-12-01

The previous Project Tools video uploader was only a browser preview: it stored metadata in React context and assigned each selected file a temporary `blob:` URL. It made no backend request, so videos could not survive a refresh or be shared with employee sessions.

Source changes now add manager-authenticated MP4 upload, replace, and delete endpoints; authenticated employee video listing; S3 private-object storage with short-lived signed playback URLs; MySQL metadata migration `V7__create_project_tool_video_resources.sql`; and manager/employee UI integration. The existing Project Tools tool catalog remains presentation data, and Project Tools documents remain local previews. Only existing tool IDs are currently supported by the new video API.

| Check | Status | Result |
|---|---|---|
| Frontend production build | **PASS** | `npm run build` passed after the UI integration; 2,283 modules transformed. Existing large-chunk advisory remains. |
| Backend source compilation | **PASS** | IntelliJ/JPS build completed successfully with no problems after adding the API, storage service, entity, and repository. |
| Maven compile | **BLOCKED** | Offline Maven cannot resolve `spring-boot-starter-parent:4.1.2` from the local cache. Maven Central access was not attempted in this run. |
| AWS CLI credential check | **BLOCKED** | `aws sts get-caller-identity` could not find usable credentials in this shell's default credential chain. The configured backend bucket/region are present in source, but S3 upload access is not verified. No secrets or identity values were printed. |
| Database migration | **NOT RUN** | V7 was added to source only. No schema status query or migration was run. The configured default datasource names `webkorps_training`; active runtime overrides and backup status remain unconfirmed. V6 was not applied by this work. |
| Live video upload / playback | **NOT TESTED** | No S3 object was uploaded, listed, or deleted; no manager video upload or employee playback was attempted. The currently running backend was not restarted and does not yet serve the new endpoint until its migration and updated application are applied. |
| Working-tree safety | **PASS** | No existing files were reset, cleaned, or discarded. Changes remain uncommitted. |

Before the real upload flow can be verified against the live app, confirm a dedicated test prefix (the code currently writes under `project-tools/videos/`), make the backend's AWS credential provider available to the running service, confirm the actual datasource and migration history, and establish backup status. Do not run V6 or V7 against the active database or upload a test object until those checks and the required approvals are complete.

## Technology module PDF listing fixes - 2026-12-01

Source changes now add a persisted module-file listing endpoint and per-file download endpoint using the existing `training_module_files` table and S3 storage. Manager module details load the file metadata from the backend, display every saved PDF, derive the displayed count from that list, and upload immediately after the compact `Upload PDF` picker is used. The file input is cleared after the request so the same filename can be selected again. Employee module details now show and preview/download each persisted PDF. The module detail form shows `Save changes` only while title or description differs from the saved module.

| Check | Status | Result |
|---|---|---|
| Frontend production build | **PASS** | `npm run build` passed; 2,283 modules transformed. Existing large-chunk advisory remains. |
| Targeted ESLint | **PASS** | ESLint passed for manager module details, employee module details, and `platformApi.ts`. |
| Backend source compilation | **PASS** | IntelliJ/JPS build completed successfully with no problems. |
| `git diff --check` | **PASS** | No whitespace errors; Git reported existing LF/CRLF notices. |
| Live upload/list/download | **NOT TESTED** | No PDF was uploaded and no database record or S3 object was changed. The running backend was not restarted, so the new file-list routes are not active in that process. |
| Database migration | **NOT REQUIRED FOR THESE CHANGES** | The endpoints use the existing V4 `training_module_files` schema. No migration was applied. |

## Final release-candidate audit — 2026-12-01

**Decision: NO-GO for deployment sign-off.** This was a read-only release audit except for this report. No application code, service process, database, migration history, or S3 object was changed. There is a hardcoded database credential in the default application configuration, the repeated module-files 401 remains unresolved at runtime, and the last live employee PDF preview exposed unrelated personal recruiting material. Do not distribute that current PDF.

### Git release audit

| Check | Result |
|---|---|
| Branch / upstream | `develop` tracking `origin/develop`; no fetch was performed. |
| Ahead / behind | 0 ahead, 0 behind at the local tracking refs. |
| Worktree | 94 status entries: 67 modified tracked paths, one staged addition with further worktree edits (`S3Config.java`), one deleted tracked path, and 25 untracked status entries (48 files after expanding untracked directories). Preserve all; nothing was reset, cleaned, discarded, or unstaged. |
| Worktree diff | 69 tracked files changed; 1,674 insertions and 794 deletions. |
| Index diff | One staged file, `backend/src/main/java/com/webkorps/platform/identity/config/S3Config.java` (4 added lines). |
| Credentials scan | A literal database password property exists in `backend/src/main/resources/application.properties` in both HEAD and the worktree. Its value is intentionally omitted here. Treat it as exposed: rotate it if valid, remove it from release config, and use a secret manager/environment injection. The JWT and bootstrap-manager passwords are placeholders backed by required environment variables. No private-key block, AWS access-key pattern, or literal JWT was detected in the checked configuration/report files. |
| V6 / V7 | Both migration files are untracked source files. Neither migration was run; the active database's Flyway history was not queried, so whether either has been applied elsewhere is unknown. |

#### Exact current worktree path inventory

**Modified tracked paths (67):**

`backend/pom.xml`; `backend/src/main/java/com/webkorps/platform/common/exception/GlobalExceptionHandler.java`; `backend/src/main/java/com/webkorps/platform/controller/TrainingModuleController.java`; `backend/src/main/java/com/webkorps/platform/controller/UserController.java`; `backend/src/main/java/com/webkorps/platform/dto/TrainingModuleCreateRequest.java`; `backend/src/main/java/com/webkorps/platform/dto/TrainingModuleResponse.java`; `backend/src/main/java/com/webkorps/platform/dto/TrainingModuleUpdateRequest.java`; `backend/src/main/java/com/webkorps/platform/identity/config/ManagerSeeder.java`; `backend/src/main/java/com/webkorps/platform/identity/config/SecurityConfig.java`; `backend/src/main/java/com/webkorps/platform/identity/security/JwtAuthenticationFilter.java`; `backend/src/main/java/com/webkorps/platform/identity/service/LoginService.java`; `backend/src/main/java/com/webkorps/platform/identity/service/UserService.java`; `backend/src/main/java/com/webkorps/platform/task/service/TaskService.java`; `backend/src/main/java/com/webkorps/platform/training/module/entity/TrainingModule.java`; `backend/src/main/java/com/webkorps/platform/training/module/repository/TrainingModuleFileRepository.java`; `backend/src/main/java/com/webkorps/platform/training/module/repository/TrainingModuleRepository.java`; `backend/src/main/java/com/webkorps/platform/training/module/service/TrainingFileStorageService.java`; `backend/src/main/java/com/webkorps/platform/training/module/service/TrainingModuleService.java`; `backend/src/main/resources/application.properties`; `backend/src/test/java/com/webkorps/platform/TrainingPlatformApplicationTests.java`; `backend/src/test/java/com/webkorps/platform/controller/TaskControllerSecurityTest.java`; `backend/src/test/java/com/webkorps/platform/controller/TrainingDomainControllerSecurityTest.java`; `backend/src/test/java/com/webkorps/platform/controller/TrainingModuleControllerSecurityTest.java`; `backend/src/test/java/com/webkorps/platform/task/repository/TaskRepositoryIntegrationTest.java`; `backend/src/test/java/com/webkorps/platform/training/domain/repository/TrainingDomainRepositoryIntegrationTest.java`; `backend/src/test/java/com/webkorps/platform/training/domain/service/TrainingDomainServiceTest.java`; `backend/src/test/java/com/webkorps/platform/training/module/repository/TrainingModuleRepositoryIntegrationTest.java`; `backend/src/test/java/com/webkorps/platform/training/module/service/TrainingFileStorageServiceTest.java`; `backend/src/test/java/com/webkorps/platform/training/module/service/TrainingModuleServiceTest.java`; `frontend/src/app/layouts/EmployeeLayout.tsx`; `frontend/src/app/layouts/ManagerLayout.tsx`; `frontend/src/app/router/index.tsx`; `frontend/src/features/auth/components/AuthFeedback.tsx`; `frontend/src/features/auth/components/LoginForm.tsx`; `frontend/src/features/auth/components/RegistrationForm.tsx`; `frontend/src/features/auth/pages/LoginPage.tsx`; `frontend/src/features/auth/pages/RegisterPage.tsx`; `frontend/src/features/auth/validation.ts`; `frontend/src/features/employee/dashboard/pages/EmployeeDashboardPage.tsx`; `frontend/src/features/employee/profile/EmployeeProfilePage.tsx`; `frontend/src/features/employee/tasks/pages/EmployeeMyTasksPage.tsx`; `frontend/src/features/employee/training/components/ProjectToolsNavigation.tsx`; `frontend/src/features/employee/training/pages/ProjectToolsPages.tsx`; `frontend/src/features/employee/training/pages/TrainingModuleDetailsPage.tsx`; `frontend/src/features/employee/training/pages/TrainingModulesPage.tsx`; `frontend/src/features/manager/account/managerAccount.tsx`; `frontend/src/features/manager/approvals/components/ApprovalConfirmationDialog.tsx`; `frontend/src/features/manager/approvals/pages/EmployeeApprovalsPage.tsx`; `frontend/src/features/manager/dashboard/pages/ManagerDashboardPage.tsx`; `frontend/src/features/manager/employees/pages/AssignEmployeeTaskPage.tsx`; `frontend/src/features/manager/employees/pages/EmployeeDirectoryPage.tsx`; `frontend/src/features/manager/employees/pages/EmployeeProfilePage.tsx`; `frontend/src/features/manager/employees/pages/ManagerProfilePage.tsx`; `frontend/src/features/manager/training/components/CreateModuleDialog.tsx`; `frontend/src/features/manager/training/components/ManagedModuleTable.tsx`; `frontend/src/features/manager/training/components/ProjectToolsManagementPanel.tsx`; `frontend/src/features/manager/training/components/ProjectToolsResourceTable.tsx`; `frontend/src/features/manager/training/components/TrainingDocumentDetails.tsx`; `frontend/src/features/manager/training/components/TrainingResourceUploadDialog.tsx`; `frontend/src/features/manager/training/hooks/useTrainingManagementContext.ts`; `frontend/src/features/manager/training/pages/ProjectToolManagementDetailsPage.tsx`; `frontend/src/features/manager/training/pages/TrainingManagementLibraryPage.tsx`; `frontend/src/features/manager/training/pages/TrainingManagementPage.tsx`; `frontend/src/features/manager/training/pages/TrainingModuleManagementPage.tsx`; `frontend/src/features/manager/training/types/trainingManagement.types.ts`; `frontend/src/main.tsx`; `frontend/src/services/apiClient.ts`.

**Staged addition with further worktree edits:** `backend/src/main/java/com/webkorps/platform/identity/config/S3Config.java`.

**Deleted tracked path:** `frontend/src/features/manager/training/fixtures/trainingManagementPresentationData.ts`.

**Untracked files (48; Git porcelain groups these into 25 status entries):**

`E2E_VERIFICATION_REPORT.md`; `backend/.postman/resources.yaml`; `backend/data/training-files/176ff3dd-93bf-49cf-8407-c5d9140f3e11.pdf`; `backend/postman/globals/workspace.globals.yaml`; `backend/src/main/java/com/webkorps/platform/controller/ProjectToolResourceController.java`; `backend/src/main/java/com/webkorps/platform/dto/ProjectToolResourceResponse.java`; `backend/src/main/java/com/webkorps/platform/training/projecttools/entity/ProjectToolResource.java`; `backend/src/main/java/com/webkorps/platform/training/projecttools/repository/ProjectToolResourceRepository.java`; `backend/src/main/java/com/webkorps/platform/training/projecttools/service/ProjectToolResourceService.java`; `backend/src/main/java/com/webkorps/platform/training/projecttools/service/ProjectToolVideoStorageService.java`; `backend/src/main/java/com/webkorps/platform/training/projecttools/service/StoredProjectToolVideo.java`; `backend/src/main/resources/application-e2e.properties`; `backend/src/main/resources/db/migration/V6__make_training_module_domain_optional.sql`; `backend/src/main/resources/db/migration/V7__create_project_tool_video_resources.sql`; `backend/src/test/java/com/webkorps/platform/controller/UserControllerSecurityTest.java`; `backend/src/test/java/com/webkorps/platform/controller/WebSecurityTestConfig.java`; `backend/src/test/java/com/webkorps/platform/identity/service/LoginServiceTest.java`; `frontend/public/project-tool-icons/SIMPLE_ICONS_DISCLAIMER.md`; `frontend/public/project-tool-icons/SIMPLE_ICONS_LICENSE.md`; `frontend/public/project-tool-icons/SOURCES.md`; `frontend/public/project-tool-icons/anydesk.svg`; `frontend/public/project-tool-icons/asana.svg`; `frontend/public/project-tool-icons/azuredevops.svg`; `frontend/public/project-tool-icons/confluence.svg`; `frontend/public/project-tool-icons/github.svg`; `frontend/public/project-tool-icons/gitlab.svg`; `frontend/public/project-tool-icons/googledrive.svg`; `frontend/public/project-tool-icons/googlemeet.svg`; `frontend/public/project-tool-icons/jira.svg`; `frontend/public/project-tool-icons/microsoft-outlook.svg`; `frontend/public/project-tool-icons/microsoft-planner.svg`; `frontend/public/project-tool-icons/microsoft-teams.svg`; `frontend/public/project-tool-icons/sharepoint.svg`; `frontend/public/project-tool-icons/slack.svg`; `frontend/public/project-tool-icons/teamviewer.svg`; `frontend/public/project-tool-icons/trello.svg`; `frontend/public/project-tool-icons/zoom.svg`; `frontend/src/app/router/RequireAuth.tsx`; `frontend/src/features/auth/AuthProvider.tsx`; `frontend/src/features/manager/tasks/pages/ManagerTasksPage.tsx`; `frontend/src/features/training/components/ProjectToolIcon.tsx`; `frontend/src/services/apiError.ts`; `frontend/src/services/apiTypes.ts`; `frontend/src/services/authSession.d.mts`; `frontend/src/services/authSession.mjs`; `frontend/src/services/authSession.test.mjs`; `frontend/src/services/authToken.ts`; `frontend/src/services/platformApi.ts`.

**Do not include automatically:** the local PDF under `backend/data/` (prior preview showed unrelated personal recruiting material); Postman workspace/global files until confirmed generic and sanitized; `application.properties` until credentials, local database values, SQL display, and TRACE logging are corrected for deployment. Keep the Simple Icons assets only with their accompanying attribution/license files. The E2E report is a deliverable but should be reviewed for personal/runtime details before publishing externally. No files were deleted by this audit.

### Frontend validation and source review

| Check | Result | Evidence |
|---|---|---|
| Dependency install | **NOT NEEDED** | `frontend/node_modules` exists; the production build and TypeScript check resolved the installed dependency graph. No `npm install` was run. |
| TypeScript | **PASS** | `npx tsc -b --pretty false`. |
| Production build | **PASS** | `npm run build`; 2,285 modules transformed. Vite reports a 599.70 kB minified JS chunk above its 500 kB advisory threshold. |
| Focused ESLint | **PASS** | `apiClient.ts`, `authToken.ts`, `platformApi.ts`, `RequireAuth.tsx`, and manager/employee module detail pages. |
| Auth-page targeted ESLint | **FAIL** | `LoginPage.tsx` and `RegisterPage.tsx`: six `preserve-caught-error` errors. Including `AuthProvider.tsx` also reports one `react-refresh/only-export-components` error. |
| Full ESLint | **FAIL** | `npm run lint`: 13 errors across nine files (six caught-error diagnostics, six `react-hooks/set-state-in-effect` diagnostics, one fast-refresh export diagnostic). Files: `AuthProvider.tsx`, `LoginPage.tsx`, `RegisterPage.tsx`, employee tasks, Project Tools, approvals, manager dashboard, employee directory, and manager tasks pages. |
| Frontend unit tests | **PASS** | `node --test src/services/authSession.test.mjs`: six session-policy tests passed. No browser-level React/API integration test runner is configured. |

Source review confirms login persists `wtp.accessToken` and user data; the shared Axios instance attaches the stored Bearer token; manager and employee training services use that instance; module file listing is `GET /modules/{id}/files`; employee download uses the same authenticated client; and only a current-token 401 invalidates the current session. These are source findings, not live verification. The prior Network evidence still shows the module files request returning 401; there is no post-diagnostic runtime capture to establish why.

### Backend validation and source review

| Check | Result | Evidence |
|---|---|---|
| Maven compile | **PASS** | Maven 3.10.1 direct distribution, `mvn -DskipTests compile`; build success. Initial sandbox attempt could not reach Maven Central; approved network execution resolved it. Optional private Flyway metadata endpoints returned 401 warnings, but the build succeeded. No cache was deleted. |
| Focused backend tests | **PASS** | 72 unit/controller-security tests passed, zero failures/errors/skips. Includes manager file-list access, unauthenticated 401, missing-file 404, service/storage behavior, and controller security. Mocks are used; no live database or S3 is involved. |
| Full backend suite | **NOT RUN** | It includes a default-profile `@SpringBootTest`; `application.properties` targets `webkorps_training` and enables Flyway. The isolated `webkorps_training_test` credentials are absent from this process. Avoiding the full suite prevents an accidental connection/migration against the developer schema. |
| DB-backed integration tests | **BLOCKED** | MySQL port 3306 is reachable, but `WTP_TEST_DB_USERNAME` and `WTP_TEST_DB_PASSWORD` are not present in this process. No database/schema query or migration was made. |
| S3 | **BLOCKED** | No upload, delete, listing, or credential operation was attempted. The services use `DefaultCredentialsProvider`; standard AWS credential environment variables are absent, and access to the shared credentials file could not be checked in this environment. |

Security source review: JWT HMAC key is required through `JWT_SECRET`; account status must be APPROVED; filter builds `ROLE_MANAGER`/`ROLE_EMPLOYEE`; `/api/v1/manager/**` requires MANAGER; other protected APIs require authentication. Training-file storage is private S3 using the configured bucket, and file keys are UUID-based. The code has no public file endpoint. Do not infer production AWS access from source configuration.

### Deployment configuration and migration review

- `application.properties` is development-specific: local MySQL URL/schema, a database password literal, `spring.jpa.show-sql=true`, Spring Security TRACE logging, local storage path fallback, localhost CORS default, and a bootstrap manager seeder configured for every profile except `e2e`. It must not be the production configuration as-is. Rotate the DB credential if real; use injected DB/JWT/bootstrap secrets, production datasource/CORS, and production-safe logging.
- `application-e2e.properties` targets only `webkorps_training_e2e`, disables SQL init and Flyway clean, uses Hibernate validate, and takes DB/JWT values from environment variables. Those variables are not present in the current process. It does **not** override `aws.s3.bucket-name`; it inherits the configured default bucket, so it is not isolated for live S3 writes. Do not use it for upload tests until a dedicated test bucket/prefix is configured and approved.
- `frontend/.env.example` points to localhost, and the Axios base URL fallback also points to localhost. Set `VITE_API_BASE_URL` at production build time; verify the built artifact does not target localhost. Production CORS must explicitly allow only the deployed frontend origin.
- S3 source config specifies `ap-south-1` and a literal bucket identifier in application properties, with credentials resolved by the AWS SDK default chain. Bucket access, object ownership, encryption/policy, and lifecycle were not queried. Externalize per-environment bucket/region configuration.
- Migrations present in source: V1 through V7. V6 makes `training_modules.domain_id` nullable; V7 creates Project Tools video metadata. No migration was applied or inspected in the active schema during this audit. Release execution requires an isolated schema rehearsal, exact target confirmation, backup/rollback plan, and separate authorization before any application-database migration.

### Final runtime test matrix

“PASS” below means the report contains an actual earlier observation or the test listed is an automated test; it is not a claim that the full feature flow was repeated during this release audit. Runtime workflows were not repeated because services were left untouched.

| Test | Status | Latest evidence / remaining work |
|---|---|---|
| Manager login | **PASS** | Earlier manual Chrome login succeeded; not repeated in this audit. |
| Manager dashboard | **PASS** | Earlier live dashboard rendered. |
| Employee login | **PASS** | Earlier manual Chrome login succeeded; not repeated in this audit. |
| Employee dashboard | **PASS** | Earlier live dashboard rendered. |
| Manager directory/search | **PASS** | Earlier live directory and search worked; pagination beyond the only available page was not tested. |
| Approvals queue view | **PASS** | Earlier queue rendered. Approve/reject action **BLOCKED** in the earlier run because no pending account was available. |
| Task creation and assignment | **NOT RUN** | Form was viewed earlier; no task or assignment was submitted. |
| Manager module listing | **PASS** | Earlier live listing rendered one module. |
| Module create/edit/delete | **NOT RUN** | No live CRUD workflow was submitted. V6 state is unknown; UI domain selection was absent in the earlier observation. |
| Manager module file listing | **FAIL** | User-supplied Chrome Network evidence: `GET /api/v1/modules/5/files` returned 401; root cause is not established. New diagnostics have not been observed in a restarted backend. |
| Manager PDF upload | **NOT RUN** | No live S3/database write was authorized or performed. |
| Employee catalog/search | **PASS (limited)** | Earlier live catalog/search rendered one `devops` module; Java Fundamentals and Spring Boot Fundamentals were absent. |
| Employee PDF preview | **FAIL** | Earlier preview served unrelated personal recruiting/resume content. Do not distribute. Root cause/metadata association remains unverified. |
| Employee PDF download | **BLOCKED** | Earlier download was stopped after the privacy mismatch. |
| S3 object verification | **BLOCKED** | No live AWS operation or object inspection was performed. |
| Unauthenticated API access | **PASS** | Earlier unauthenticated `GET /api/v1/modules` returned 401; backend security tests also verify 401 for module file listing. |
| Authenticated forbidden access | **PASS (automated only)** | Focused controller tests exercise manager/employee permissions. No live 403 request was captured. |
| Missing module/file | **PASS (automated only)** | Focused backend test maps a missing file to 404. No live 404 was captured. |
| Repeated manager files redirect | **FAIL / unresolved** | Repeated 401/redirect was reproduced in provided Network evidence. No post-change browser/backend diagnostic pair was provided yet. |

### Recommended release grouping (no staging performed)

After the credential/config blockers and live PDF association issue are resolved, review and stage selected files as separate logical groups: (1) authentication/security plus regression tests; (2) training module/file API, storage, UI, and V6 only as one migration-aware release; (3) Project Tools video API, UI, and V7 as a separate feature group; (4) shared frontend workflows; (5) E2E configuration and sanitized verification documentation. Do not include `backend/data/` PDFs or Postman workspace/global exports by default. Keep V6/V7 deployment separate from code release approval. Review the existing staged `S3Config.java` independently before any commit. No commit or push was made.
