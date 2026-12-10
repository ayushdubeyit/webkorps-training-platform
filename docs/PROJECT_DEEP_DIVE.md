# Webkorps Training Platform — Project Deep Dive

> A code-verified guide to the current repository. “Implemented” means a code path exists here; “partial” means some screen/data is fixture-backed or browser-only; “planned” means a future option. AWS topology and live production state are **Not verified in the codebase.** No secret values are reproduced.

## Table of contents

- [1. Business overview](#1-business-overview)
- [2. Feature status](#2-feature-status)
- [3. Technology stack](#3-technology-stack)
- [4. System architecture](#4-system-architecture)
- [5. Frontend architecture](#5-frontend-architecture)
- [6. Backend architecture](#6-backend-architecture)
- [7. API reference](#7-api-reference)
- [8. Authentication and authorization](#8-authentication-and-authorization)
- [9. Database design](#9-database-design)
- [10. Files and S3](#10-files-and-s3)
- [11. AWS architecture](#11-aws-architecture)
- [12. Docker and Compose](#12-docker-and-compose)
- [13. Nginx](#13-nginx)
- [14. Jenkins](#14-jenkins)
- [15. Deployment flow](#15-deployment-flow)
- [16. Configuration](#16-configuration)
- [17. Security gaps and improvements](#17-security-gaps-and-improvements)
- [18. Troubleshooting](#18-troubleshooting)
- [19. Scalability and future architecture](#19-scalability-and-future-architecture)
- [20. Glossary](#20-glossary)
- [21. Interview questions](#21-interview-questions)
- [22. How to explain WTP in an interview](#22-how-to-explain-wtp-in-an-interview)
- [23. Verification limits](#23-verification-limits)

---

## 1. Business overview

Webkorps Training Platform (WTP) is a role-based web application for employee onboarding, learning resources, and manager-assigned work. It addresses the fragmentation that occurs when training PDFs, onboarding approvals, and task follow-up live in separate email threads, shared drives, and spreadsheets. Managers organize learning material, approve employee accounts, and assign work. Employees use a portal to browse published training and Project Tools resources, and to update assigned task progress.

### Roles and user journeys

- **Manager** (`ROLE_MANAGER`) can view manager dashboard counts, browse/search employees, approve or reject pending registrations, manage training domains/modules/files, and create/filter/assign tasks. Managers can upload, replace, and delete supported Project Tools PDFs and MP4 videos.
- **Employee** (`ROLE_EMPLOYEE`) can view their own profile, browse published training modules/resources, access Project Tools resources, and read/update their own active task assignments and add remarks.
- **Registration** creates an `EMPLOYEE` with `PENDING` status. A manager approves/rejects it. Login is allowed only after the account is `APPROVED`.
- **Learning journey:** manager creates module → uploads PDF → module/file metadata is recorded in MySQL while bytes go to S3 → manager publishes → employee browses and downloads.
- **Task journey:** manager creates a task and assigns approved employees → one assignment row per employee → employee changes status/adds remarks → manager sees active assignment state.
- **Project Tool journey:** manager uploads PDF/MP4 to S3 and metadata is stored in MySQL → employee fetches resource list with a short-lived S3 URL.

Business view: WTP coordinates people, learning content, and work follow-up. Technical view: React SPA + Nginx, Spring Boot REST API, MySQL relational data, Flyway schema history, and S3 binary storage, with JWT bearer authentication.

## 2. Feature status

| Capability | Status | Evidence/boundary |
| --- | --- | --- |
| Registration, pending status, manager approval/rejection | Implemented | Auth and manager employee controllers/services, `users` and `employee_profiles`. |
| JWT login and manager/employee roles | Implemented | Security config, filter, JWT service, React auth provider. |
| Employee directory and manager counts | Implemented | Paged/searchable APIs and summary query. |
| Domains, modules, publication and module PDF versions | Implemented | MySQL entities, APIs, Flyway, S3 storage. |
| Task creation, assignment, status, remarks | Implemented | Task/assignment/remark APIs and tables. |
| Project Tool PDF/MP4 resource API | Implemented | Allowlisted tool IDs, S3 objects, metadata rows. |
| Project Tool taxonomy/categories and much dashboard presentation | Partial | React fixture/context state; no matching persistence APIs/tables. |
| Project Tool DOC/DOCX preview | Partial/browser-only | Upload UI says local session preview; no server upload. |
| Learning progress tracking | Not verified in the codebase | Tracker/dashboard components exist; no progress API/entity was found. |
| Refresh/revocation/password reset | Not implemented | No refresh, logout, password reset, or revocation endpoint/storage found. |
| Jenkins build/test and ECR push | Implemented | Jenkinsfile ends after image pushes. |
| Jenkins deploy to EC2 using SSM | Not implemented in Jenkinsfile | No SSM call, Compose rollout stage, or deploy stage. |
| TLS, ALB, RDS, VPC provisioning, CloudWatch setup | Not verified in the codebase | No IaC or infrastructure definitions for these resources. |

## 3. Technology stack

| Technology | What/why and where in WTP | If removed |
| --- | --- | --- |
| React 19 | Component UI, state and rendering (`frontend/src`). | Replace UI framework or write imperative DOM. |
| TypeScript 6 | Static types for API contracts and components. | More mismatches discovered only at runtime. |
| Vite 8 | Dev server and production bundler; emits `dist`. | Replace development/build toolchain. |
| Tailwind CSS 4 | Utility-based visual styling, Vite plugin. | Existing utility classes no longer style views. |
| React Router 7 | Route tree and client navigation/layouts. | Need route and history handling elsewhere. |
| Axios | API calls, interceptors, upload progress, auth header. | Use `fetch` or another client. |
| React Context/hooks | Shared auth/task/training presentation state; no Redux/Zustand. | State duplication or another shared-state tool. |
| Java 21 | Backend language/runtime; Jenkins checks it. | Rewrite/rehost backend runtime. |
| Spring Boot 4.1.2 | Application startup, auto-configuration, embedded server. | Manual server and object wiring. |
| Spring MVC/Web | REST routes, JSON, multipart, HTTP responses. | No current HTTP/controller stack. |
| Spring Security | Filter chain, auth, CORS and route access rules. | Replace security controls or routes become unprotected. |
| Spring Data JPA | Repository abstraction and paging/queries. | More direct SQL/DAO code. |
| Hibernate | JPA ORM; maps entities and validates schema. | Another JPA provider or manual SQL. |
| Jakarta Bean Validation | DTO field constraints applied via `@Valid`. | Validation must be hand-coded. |
| BCrypt | Slow salted password encoding through `PasswordEncoder`. | Must replace with another password-hashing scheme. |
| JJWT 0.12.6 | HMAC JWT signing/parsing. | Replace token implementation/library. |
| Flyway | Runs versioned SQL V1–V8. | Schema updates lose ordered migration history. |
| Maven/Wrapper | Dependency/build/test/package lifecycle. Docker uses wrapper; Jenkins uses Maven. | Replace build/dependency system. |
| MySQL 8.4 + Connector/J | Relational storage and JDBC connectivity. | Replace persistence DB and mappings. |
| AWS SDK v2 S3 | `S3Client`, `S3Presigner`, object operations, default credentials. | S3 workflows need a replacement adapter. |
| Actuator | Health endpoint used by backend probes. | Replace container health endpoint. |
| Lombok | Generates common entity methods. | Handwrite generated methods. |
| Docker/Compose | Package frontend/backend and declare local/prod services. | Need another runtime/orchestrator. |
| Nginx | Serves frontend and proxies `/api/`. | Need another static server/reverse proxy. |
| Jenkins | Declarative CI pipeline on agent label `ayush`. | Current automated build/test/push process disappears. |
| ECR | Private registry in Jenkins/production config. | Store/pull images from another registry. |
| EC2/IAM/S3 | Deployment target, identity, object storage; actual account state external. | Replace hosting, credentials or file store. |
| Git | `checkout scm` and repository history. | No source revision checkout/versioning. |
| GitHub | Hosting provider is **Not verified in the codebase**. Jenkins SCM does not prove provider. | Do not claim GitHub-specific integration. |
| AWS SSM | **Not implemented in Jenkinsfile**; possible future remote command channel. | No effect on current pipeline; deployment remains separate. |

The frontend type interfaces do not runtime-validate JSON. The backend is the authoritative validation/security boundary. Maven includes Spring Boot web MVC, security, JPA, validation, Flyway, MySQL driver, Actuator, AWS S3, JJWT, and test dependencies.

## 4. System architecture

```mermaid
flowchart LR
  User[Manager or employee browser] -->|HTTP| Nginx[Nginx frontend :80]
  Nginx -->|static files / SPA fallback| SPA[React bundle built by Vite]
  User -->|same-origin /api/v1 + bearer token| Nginx
  Nginx -->|/api/ proxy| API[Spring Boot :8080]
  API -->|JPA/JDBC| DB[(MySQL 8.4)]
  API -->|AWS SDK default credentials| S3[(S3 object storage)]
```

The React bundle is copied into the Nginx runtime image; Vite is not the production web server. Compose's internal network lets Nginx resolve `wtp-backend` and the backend resolve `mysql`. Only Nginx is published in production Compose. MySQL stores structured records and S3 object keys; S3 stores selected file bytes.

```mermaid
sequenceDiagram
  actor User
  participant React
  participant Nginx
  participant Security as Spring Security filters
  participant Controller
  participant Service
  participant Repo as Repository/Hibernate
  participant MySQL
  User->>React: View or submit UI
  React->>Nginx: /api/v1 request + JWT
  Nginx->>Security: Proxy to wtp-backend:8080
  Security->>Security: Validate JWT/account, set SecurityContext
  Security->>Controller: Authorize and continue
  Controller->>Service: Pass DTO, principal, path/query values
  Service->>Repo: Apply rules and query/save
  Repo->>MySQL: SQL
  MySQL-->>Repo: Rows / generated IDs
  Repo-->>Service: Entity/projection
  Service-->>Controller: Response DTO/resource
  Controller-->>React: JSON/PDF/status
  React-->>User: Render state or error
```

Development frontend base URL defaults to `http://localhost:8080/api/v1`; production defaults to relative `/api/v1`. Nginx's `/api/` location preserves and forwards that URI.

## 5. Frontend architecture

### Structure and startup

```text
frontend/src/
  main.tsx, index.css
  app/router/                 createBrowserRouter, RequireAuth
  app/layouts/                public, manager, employee shells
  app/providers/              TrainingPresentationProvider
  features/auth/              AuthProvider, forms, validation, pages
  features/home/              public landing page
  features/manager/           dashboard, approvals, staff, tasks, training
  features/employee/          dashboard, profile, tasks, training, tracker
  features/training/          fixtures, types, hooks, resource policy
  features/tasks/              context, hooks, types and display helpers
  services/                   Axios client, APIs, types, errors
  components/ui/               loading, network error, branded loader
```

`main.tsx` mounts `AuthProvider`, `TrainingPresentationProvider`, `TaskAssignmentProvider`, then `RouterProvider`. Public routes: `/`, `/login`, `/register`, `/registration-pending`. `/manager` and `/employee` route groups are wrapped in `RequireAuth` and respective layouts. Manager children include dashboard, profile/settings, employees/detail/assign-task, tasks, approvals, and training management. Employee children include dashboard, profile, tracker, tasks, training modules, Project Tools, and details.

```mermaid
flowchart TD
  A[Open URL] --> B{Public route?}
  B -->|yes| C[Home/login/register]
  B -->|no| D{AuthProvider user exists?}
  D -->|no| E[Redirect login]
  D -->|yes| F{Required role matches?}
  F -->|yes| G[ManagerLayout or EmployeeLayout]
  F -->|no| H[Redirect to own role portal]
```

`RequireAuth` is a frontend convenience guard, not security enforcement. A crafted HTTP request is checked by Spring. Pending registration does not log a user in; backend login requires approved status.

### API client and auth state

`platformApi.ts` groups Axios helpers (`authApi`, `managerApi`, `userApi`, `trainingApi`, `taskApi`, `projectToolsApi`). `apiClient.ts` selects the base URL, adds `Authorization: Bearer ...`, checks browser-decoded expiration and reacts to 401. `AuthProvider` stores `wtp.accessToken` and a minimal `wtp.user` object in localStorage, clears expired state and listens for storage/unauthorized events. No refresh token call exists.

JSON helpers send DTO-shaped bodies. Upload helpers construct `FormData`, add `file` and metadata fields, and expose Axios progress callbacks. PDF download helpers request a Blob and parse `Content-Disposition`. `apiError.ts`, loading/network error components, and page catch blocks show failures/retry controls. 401 logging records safe request metadata and redacts bearer/JWT-like values.

### Forms, pages, persisted vs presentation state

Auth forms call `/auth/login` and `/auth/register`, with client validation in `features/auth/validation.ts`; backend DTO validation is authoritative. Upload components use `trainingResourcePolicy` for client-side type/signature checks, but server checks remain mandatory.

| Area | UI components and API behavior | Data status |
| --- | --- | --- |
| Manager dashboard | Summary cards and overview components; summary API returns approved/pending counts. | Summary persisted; recent activity/showcase includes fixtures, no activity API found. |
| Employee dashboard | Quick navigation, task/training/progress sections. | Mix of real feature APIs and fixture presentation; no progress API/entity found. |
| Approvals/directory | Approval table/filters/details, employee directory/profile. | Calls manager endpoints with pages, search/status, approve/reject. |
| Training catalog | `TrainingModulesPage`, grid/cards/search, module details, `PdfViewer`. | Published module/file metadata and downloads from backend; presentation domain fixture also exists. |
| Manager training | Library, module management, create/upload dialogs/tables. | API supports domain/module CRUD/status and PDF upload. |
| Project Tools | Navigation, resource list, details, upload dialogs. | Resources: real API for PDF/MP4. Taxonomy: fixture context. DOC/DOCX: local browser object URL preview only. |
| Employee tasks | `EmployeeMyTasksPage` fetches tasks, updates status, posts remarks. | Backend/MySQL. |
| Manager tasks | `ManagerTasksPage`, assign page; task API supports filter/create/update/assign. | Backend/MySQL. |
| Tracker | `EmployeeTrackerPage` route. | Persistent tracker implementation not verified. |

`TrainingPresentationProvider` starts from fixture datasets and mutates subcategories/tools/resources/documents in React state. It creates and revokes object URLs. Such state is lost on reload; it is not backend persistence. `TaskAssignmentProvider` is also wired globally, but task API data itself comes from MySQL.

## 6. Backend architecture

### Package responsibilities

```text
com.webkorps.platform
  common/exception/        ApiError, domain exceptions, GlobalExceptionHandler
  controller/              REST/HTTP boundary
  dto/                     request/response records/classes
  identity/config/         Spring Security, S3 clients, manager seeding
  identity/entity/         User, EmployeeProfile, enums
  identity/repository/     identity data access
  identity/security/       JWT request filter
  identity/service/        login, registration, JWT, approvals, directory
  task/entity|repository|service
  training/domain/entity|repository|service
  training/module/entity|repository|service
  training/projecttools/entity|repository|service
```

There is no separate mapper/util package in main source. Most mapping occurs in services. Controllers bind HTTP details and delegate; services own workflow rules; repositories query; entities map to rows; DTOs define API payloads.

### Spring concepts and request lifecycle

IoC (Inversion of Control) means Spring creates/owns application objects. A Spring bean is such an object. `@Service`, `@RestController`, `@Configuration`, and `@Bean` register beans; constructor injection provides dependencies. Example: `TrainingModuleController` constructor receives `TrainingModuleService`, which receives repository/storage dependencies. This is easier to test and avoids every class constructing its collaborators.

1. Embedded server receives HTTP. The Spring Security filter chain runs before controller logic.
2. `JwtAuthenticationFilter` checks Authorization bearer token. On success it parses subject, loads current user, requires `APPROVED`, validates token and sets authority in `SecurityContextHolder`.
3. `SecurityFilterChain` applies URL rules (auth/health public, manager paths manager-only, other paths authenticated).
4. Spring MVC maps URL to controller; `@PathVariable`, `@RequestParam`, `@RequestBody`, `@RequestPart` bind input. `@Valid` invokes Jakarta validation on annotated DTOs.
5. Controller delegates to service; service checks business rules and coordinates repositories and optional S3 service.
6. Spring Data JPA/Hibernate translates repository calls to SQL. Transactional methods commit or roll back DB work.
7. Service returns DTO/projection or binary `Resource`; Jackson serializes JSON; MVC emits HTTP status/headers/body.
8. Axios receives result; React state updates or displays an error.

Controllers should not embed business rules: doing so couples workflows to HTTP and makes tests/reuse harder. DTOs keep API shape separate from entities and avoid leaking password hashes, lazy proxies, and unrelated relationships. `UserResponse` never exposes `passwordHash`; `TrainingModuleFileResponse` does not expose S3 storage key.

### Validation and exceptions

DTOs use Jakarta constraints (`@NotBlank`, `@Email`, `@Size`, `@Positive`, `@NotNull`, `@NotEmpty`). Controllers mark several JSON bodies `@Valid`; service logic adds workflow checks. `GlobalExceptionHandler` maps not-found to 404, duplicate email/domain/file to 409, invalid training domain/argument to 400, account status to 403, and oversized uploads to 413. Some controllers have local validation/multipart handlers; Project Tools maps storage failure to 502. `InvalidTaskException` and `InvalidTrainingModuleException` are custom runtime exceptions but are not explicitly handled by this advice in inspected source, so their HTTP status contract is not normalized. Authentication provider failures also have no dedicated controller exception mapping. Unhandled exceptions may become generic server errors. Validation coverage depends on `@Valid`/service checks; do not assume all input is annotated.

Dependency injection of repository/services also allows Spring transaction proxies. A method annotated `@Transactional` runs within a transaction. `@Value` injects config. `@Entity`, `@ManyToOne`, and similar annotations map objects to relational tables.

## 7. API reference

All routes have base `/api/v1`. In production browser calls use same-origin `/api/v1` and Nginx proxies `/api/`; development defaults to `http://localhost:8080/api/v1`. Protected routes use `Authorization: Bearer <token>`. JSON bodies use `application/json`; uploads use multipart with a `file` part. Page values are zero-based. Statuses below are explicit where annotated/returned, otherwise likely outcomes from handlers/framework.

### Identity, dashboard, approvals

| Method | Endpoint | Controller | Purpose / body | Auth / role | Response / likely status |
| --- | --- | --- | --- | --- | --- |
| POST | `/auth/register` | RegistrationController | Employee fields | Anonymous | RegistrationResponse, 201; 400/409 |
| POST | `/auth/login` | AuthController | `{email,password}` | Anonymous | LoginResponse, 200; validation/auth error/403 account state |
| GET | `/users` | UserController | List users | Manager | UserResponse list, 200 |
| GET | `/users/{id}` | UserController | Read profile | Authenticated; self or manager-to-employee | UserResponse; 200/403/404 |
| GET | `/manager/dashboard/summary` | ManagerDashboardController | Counts | Manager | `{totalApprovedEmployees,pendingApprovals}` |
| GET | `/manager/dashboard/pending-approvals?page=&size=` | ManagerDashboardController | Pending users page | Manager | Page<EmployeeDirectoryResponse> |
| GET | `/manager/employees?page=&size=&search=&status=` | ManagerEmployeeController | Directory filter | Manager | Page<EmployeeDirectoryResponse> |
| GET | `/manager/employees/{userId}` | ManagerEmployeeController | Employee detail | Manager | EmployeeDirectoryResponse; 404 |
| PATCH | `/manager/employees/{userId}/approve` | EmployeeApprovalController | Approve pending employee | Manager | UserResponse; 200/404/invalid-state |
| PATCH | `/manager/employees/{userId}/reject` | EmployeeApprovalController | Reject pending employee | Manager | UserResponse; 200/404/invalid-state |

Registration request has `fullName`, `email`, `employeeCode`, `department`, `password`; email is validated, names/codes/departments have maximum lengths, and password length is 8–72 characters. Response has `userId`, `fullName`, `email`, `role`, `accountStatus`, `message`. Login request validates nonblank, email format, and password nonblank. Login response has `accessToken`, `tokenType`, `userId`, `email`, `role`; token is intentionally redacted in examples. Registration does not return a token.

### Training domain/module endpoints

| Method | Endpoint | Controller | Purpose / input | Auth | Response / likely status |
| --- | --- | --- | --- | --- | --- |
| GET | `/domains` | TrainingDomainController | Active domain list | Authenticated | TrainingDomainResponse[] |
| POST | `/manager/domains` | TrainingDomainController | `{name,description}` | Manager | Domain, 201; 400/409 |
| PATCH | `/manager/domains/{id}` | TrainingDomainController | Partial name/description | Manager | Domain; 200/400/404/409 |
| PATCH | `/manager/domains/{id}/deactivate` | TrainingDomainController | Deactivate | Manager | Domain; 200/404 |
| GET | `/modules?page=&size=&domainId=&search=` | TrainingModuleController | Published module browse | Authenticated | Page<TrainingModuleResponse> |
| GET | `/manager/modules?page=&size=` | TrainingModuleController | Manager list | Manager | Page<TrainingModuleResponse> |
| GET | `/modules/{id}` | TrainingModuleController | Module details | Authenticated; service checks visibility | TrainingModuleResponse; 404 |
| POST | `/manager/modules` | TrainingModuleController | `{domainId,title,description}` | Manager | Module; 201 |
| PATCH | `/manager/modules/{id}` | TrainingModuleController | Partial domain/title/description | Manager | Module; 200 |
| PATCH | `/manager/modules/{id}/publish` | TrainingModuleController | Publish module | Manager | Module; 200 |
| PATCH | `/manager/modules/{id}/archive` | TrainingModuleController | Archive module | Manager | Module; 200 |
| DELETE | `/manager/modules/{id}` | TrainingModuleController | Delete subject to service/FK constraints | Manager | 204; possible 404/conflict |
| POST | `/manager/modules/{id}/files` | TrainingModuleController | Multipart `file`, optional `versionNote` | Manager | File metadata; 201/400/413/404/409 |
| GET | `/modules/{id}/files` | TrainingModuleController | File versions metadata | Authenticated; service visibility | File metadata list |
| DELETE | `/manager/modules/{id}/files/{fileId}` | TrainingModuleController | Delete metadata/object | Manager | 204 |
| GET | `/modules/{id}/download` | TrainingModuleController | Latest PDF download | Authenticated; visibility | PDF bytes, 200/404 |
| GET | `/modules/{id}/files/{fileId}/download` | TrainingModuleController | Specific PDF version | Authenticated; visibility | PDF bytes, 200/404 |

`TrainingModuleResponse`: id, documentCount, nullable domain ID/name, title/description, status, creator, timestamps, optional publishedAt. `TrainingModuleFileResponse`: id, original filename, MIME, bytes, version note, uploader and timestamp. The server stores metadata, not object bytes, in MySQL.

### Tasks

| Method | Endpoint | Controller | Purpose / body | Auth / role | Response / likely status |
| --- | --- | --- | --- | --- | --- |
| GET | `/tasks?page=&size=&status=&priority=&search=` | TaskController | Caller’s active assignments | Authenticated; scoped by principal | Page<TaskResponse> |
| GET | `/tasks/{id}` | TaskController | Task detail | Authenticated; employee assignment ownership | TaskResponse; 404 |
| PATCH | `/tasks/{id}/status` | TaskController | `{status}` | Authenticated, own assignment | TaskResponse; 404; DTO validation 400; custom invalid-task status is not explicitly mapped |
| POST | `/tasks/{id}/remarks` | TaskController | `{remark}` | Authenticated, own assignment | TaskRemarkResponse, 201 |
| GET | `/manager/tasks?page=&size=&employeeId=&status=&priority=&search=` | ManagerTaskController | Filter all tasks | Manager | Page<TaskResponse> |
| POST | `/manager/tasks` | ManagerTaskController | title/description/priority/dueDate | Manager | TaskResponse, 201 |
| PATCH | `/manager/tasks/{id}` | ManagerTaskController | Optional task fields | Manager | TaskResponse; custom invalid-task status is not explicitly mapped |
| POST | `/manager/tasks/{id}/assign` | ManagerTaskController | `{employeeIds:[...]}` | Manager | TaskResponse; custom invalid-task status is not explicitly mapped |

`TaskResponse` contains ID, title, description, priority, due date, creator ID/name, timestamps and assignments. Each assignment response contains employee identity, status, assigned time and remarks; each remark contains author identity, text and creation time. Enums: task status `TODO`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`; priority `LOW`, `MEDIUM`, `HIGH`, `URGENT`. Task create requires title, priority and due date. Assignment rejects duplicate/missing IDs and users who are not approved employees. Reassignment toggles active rows; unique `(task_id,employee_id)` preserves a single historical row. Status update sets the requested enum; no separate transition state machine was found.

### Project Tools resource endpoints

| Method | Endpoint | Controller | Purpose / input | Auth | Response / likely status |
| --- | --- | --- | --- | --- | --- |
| GET | `/project-tools/{toolId}/videos` | ProjectToolResourceController | List video metadata + presigned URL | Authenticated | ResourceResponse[] |
| GET | `/project-tools/{toolId}/documents` | ProjectToolResourceController | List PDF metadata + presigned URL | Authenticated | ResourceResponse[] |
| POST | `/manager/project-tools/{toolId}/videos` | ProjectToolResourceController | Multipart file/title/optional description | Manager | ResourceResponse, 201; 400/413/404/502 |
| POST | `/manager/project-tools/{toolId}/documents` | ProjectToolResourceController | Multipart file/title/description/version | Manager | ResourceResponse, 201 |
| PUT | `/manager/project-tools/{toolId}/videos/{videoId}` | ProjectToolResourceController | Replace video + metadata | Manager | ResourceResponse |
| PUT | `/manager/project-tools/{toolId}/documents/{documentId}` | ProjectToolResourceController | Replace PDF + metadata/version | Manager | ResourceResponse |
| DELETE | `/manager/project-tools/{toolId}/videos/{videoId}` | ProjectToolResourceController | Delete record/object | Manager | 204 |
| DELETE | `/manager/project-tools/{toolId}/documents/{documentId}` | ProjectToolResourceController | Delete record/object | Manager | 204 |

Response fields are id, toolId, type, title, description, fileName, mimeType, version, fileSizeBytes, uploadedAt, fileReference. Supported tool IDs are checked against this service allowlist: `microsoft-teams`, `microsoft-outlook`, `slack`, `zoom`, `google-meet`, `jira`, `trello`, `asana`, `microsoft-planner`, `confluence`, `sharepoint`, `google-drive`, `github`, `gitlab`, `azure-devops`, `teamviewer`, `anydesk`, `remotepc`, and `remote-captain`. IDs in UI fixtures do not by themselves guarantee API support.

### Request DTO shapes and endpoint execution details

| DTO/form | Fields and checks |
| --- | --- |
| `TrainingDomainCreateRequest` | Required nonblank `name`; optional description up to 1000 characters. |
| `TrainingDomainUpdateRequest` | Optional `name`, `description`; service trims/checks unique name. |
| `TrainingModuleCreateRequest` | Optional positive `domainId`; required nonblank `title` up to 200; optional description up to 5000. |
| `TrainingModuleUpdateRequest` | Optional `domainId`, title, description. It tracks whether domainId was present, so omit means unchanged while explicit `null` clears it. Archived modules cannot be updated. |
| Module file multipart | Required `file`; optional `versionNote` up to 500. PDF only. |
| `TaskCreateRequest` | Required nonblank title up to 200, priority enum, due date; optional description up to 5000. |
| `TaskUpdateRequest` | Optional title/description/priority/dueDate; service rejects an empty update. |
| `TaskAssignmentRequest` | Non-empty list of non-null employee IDs; service rejects duplicates, missing users, non-employees, and unapproved accounts. |
| `TaskStatusUpdateRequest` | Required `status` enum. Service finds only the caller's active assignment, then saves requested status. |
| `TaskRemarkRequest` | Required nonblank remark up to 2000; service trims and attaches to caller's assignment. |
| Project Tool multipart | `file`, required title, optional description; documents may include optional version. Service trims title and caps description/title/version. |

Endpoint-family execution flows:

1. **Registration/login:** registration public route binds `RegistrationRequest`, checks email/code uniqueness, BCrypt-encodes password, creates pending employee plus profile in one transaction, returns `RegistrationResponse`. Login binds `LoginRequest`, delegates credentials to `AuthenticationManager`, then reloads user and checks approved status, signs JWT and returns `LoginResponse`. Bad credentials have no custom exception response mapping in this repository; exact HTTP error status should be verified at runtime rather than assumed.
2. **User/profile reads:** `GET /users` passes manager-only URL authorization then maps all users to `UserResponse`. `GET /users/{id}` uses principal email and manager authority; service permits self or manager-to-employee, otherwise throws forbidden. The manager summary executes role/status count queries. Pending approvals call the same paged employee-directory repository with status fixed to PENDING. Directory endpoint normalizes search, validates paging bounds, queries role/status and employee-profile fields, then returns a Page projection.
3. **Approve/reject:** endpoint passes the user ID to `EmployeeApprovalService`; service loads row, requires role EMPLOYEE and status PENDING, changes status, saves, and returns a minimal user DTO. It does not delete an account.
4. **Domains:** GET returns active domains sorted by name. POST validates and normalizes name, checks uniqueness and stores. PATCH loads existing domain, applies supplied fields and rechecks uniqueness. Deactivate flips `active`; it does not delete existing modules. Creating/assigning a module to a domain requires it to be active.
5. **Modules:** employee browse asks repository only for PUBLISHED modules and filters optional domain/title search with paging. Manager browse lists all module statuses. Single-module and file-list/download service checks conceal non-published modules from employees but allow managers. Create assigns DRAFT and creator; update rejects ARCHIVED and requires at least one provided field; publish sets PUBLISHED and timestamp, repeated publish returns current object; archive changes status. Upload rejects archived modules, writes validated file to S3, checks duplicate SHA per module, then saves metadata. Downloads locate latest by createdAt/id or requested file ID and stream S3 bytes. Delete removes metadata in DB and schedules S3 cleanup after commit; parent module deletion removes file rows and cleans their S3 keys after commit.
6. **Tasks:** manager list uses optional employee/status/priority/search filters and pagination; manager create resolves manager from principal email and stores task; patch requires at least one field and updates provided values; assign validates IDs/approved employee roles, toggles current assignments active and creates rows only for previously unseen employee/task pairs. Employee list queries only their active assignments; detail resolves manager view or employee's active assignment. Status and remarks require a matching active assignment for principal. Response mapping includes all active assignments/remarks for manager and only caller's assignment for employee.
7. **Project Tools:** read endpoints validate tool ID against supported allowlist, query records by tool/type in reverse created order, and build presigned URL in response. Create validates and uploads new object, then saves metadata; rollback cleanup removes a just-uploaded object if DB work fails. Replace writes a new object/key, updates same metadata row, commits, then deletes old object. Delete deletes metadata transactionally and schedules S3 object deletion only after commit. Controller maps storage exceptions to 502.

### API mechanics and examples

HTTP is request/response transport. `GET` reads, `POST` creates/actions, `PATCH` partially updates, `PUT` replaces, `DELETE` removes. Path variables identify records; query parameters filter/page; JSON is structured input; `Content-Type` identifies request encoding. Spring/Jackson deserialize JSON into DTOs and serialize DTOs to JSON. Multipart/form-data carries a file plus fields. PDF downloads set `application/pdf` and content disposition. CORS controls browser cross-origin behavior but is not authorization; same-origin Nginx reduces CORS need.

Example registration body:

```json
{"fullName":"Taylor Example","email":"taylor@example.com","employeeCode":"EMP-1042","department":"Engineering","password":"example-only"}
```

Example task:

```json
{"title":"Complete security onboarding","description":"Read the guide","priority":"HIGH","dueDate":"2026-12-20"}
```

Create task flow: manager bearer token passes manager path rule → DTO binds/validates → `TaskService` loads manager principal → writes Task → builds response DTO → HTTP 201. Employee task listing passes principal email to repository query so only active assignments for that employee are returned.

## 8. Authentication and authorization

Authentication answers “who is calling?” Authorization answers “may this caller do this?” Login authenticates; route/service rules authorize.

```mermaid
sequenceDiagram
  actor Employee
  participant UI as React AuthProvider
  participant API as AuthController/LoginService
  participant AM as AuthenticationManager
  participant DAO as DaoAuthenticationProvider
  participant UDS as CustomUserDetailsService
  participant DB as UserRepository/MySQL
  participant JWT as JwtService
  Employee->>UI: Submit email/password
  UI->>API: POST /auth/login JSON
  API->>AM: authenticate username/password token
  AM->>DAO: delegate
  DAO->>UDS: loadUserByUsername(email)
  UDS->>DB: Find user/hash/role
  DB-->>UDS: UserDetails
  DAO->>DAO: BCrypt matches raw password and stored hash
  DAO-->>API: Authentication result
  API->>DB: Load User and require APPROVED
  API->>JWT: Sign token with subject/userId/role/time claims
  JWT-->>API: access token
  API-->>UI: LoginResponse
  UI->>UI: Save token/user in localStorage/context
```

`SecurityConfig` creates a `BCryptPasswordEncoder`, `DaoAuthenticationProvider`, `AuthenticationManager`, CORS source, and stateless `SecurityFilterChain`. `LoginService` calls the manager, then checks account status; token creation follows approval. JWT claims include email subject, user ID, role, issued-at and expiration. `JwtService` Base64-decodes configured key text and calls `Keys.hmacShaKeyFor`, so configuration must be valid Base64 with at least 32 bytes of decoded material. HMAC signature provides integrity, not encryption.

`ManagerSeeder` is active for every profile except `e2e`. At startup it looks up the configured bootstrap email; if absent, it creates an approved manager and BCrypt-encodes the configured bootstrap password. If that email already belongs to a non-manager, startup fails. An existing manager row is not overwritten. This is bootstrap logic, not a password-reset path.

Subsequent `JwtAuthenticationFilter` runs once per request. It parses `Authorization: Bearer`, extracts email, reloads current user, requires `APPROVED`, validates signature/expiration, derives authority from current DB role, and sets `SecurityContextHolder`. This DB lookup makes account-state changes effective before JWT expiry, but adds a lookup to authenticated requests. `CustomUserDetailsService` provides username/password loading for the DAO provider.

Security URL rules: `/api/v1/auth/**` and `/actuator/health` are public; `GET /api/v1/users` requires manager; `/api/v1/manager/**` requires manager; all other routes require authentication. Services additionally scope task/profile/module access. UI `RequireAuth` is not a security boundary.

- **401**: no valid authentication (missing, invalid, expired token/account not authenticated).
- **403**: recognized caller lacks role/ownership or domain permission.
- **BCrypt**: salted and deliberately slow, reducing offline guessing; plain passwords are never the storage format.
- **JWT vs sessions**: stateless request authentication supports replicas without session affinity. There is no refresh/revoke service, and DB lookup still occurs per request.
- **Expiry/invalid**: backend rejects the token; UI clears local state on local expiry/qualifying 401 and user logs in again.
- **Frontend token security**: token is currently in `localStorage`, readable by JavaScript. This is implemented but susceptible to theft if XSS occurs; no HttpOnly cookie is used.
- **CORS**: configured origins/methods/headers apply to `/api/**`; `allowCredentials(false)`. It is browser policy, not caller authentication.

## 9. Database design

Flyway migrations V1–V8 are the schema source. Docker profile enables Flyway, sets clean-disabled, disables SQL init and Hibernate uses `ddl-auto=validate`: migrations evolve schema, Hibernate checks mappings but does not create schema.

| Table | Columns/types and constraints from migrations | Purpose/relations |
| --- | --- | --- |
| `users` | `id BIGINT AUTO_INCREMENT PK`; `full_name VARCHAR(100) NOT NULL`; `email VARCHAR(150) NOT NULL UNIQUE`; `password_hash VARCHAR(255) NOT NULL`; `role VARCHAR(20)` check MANAGER/EMPLOYEE; `account_status VARCHAR(20)` check PENDING/APPROVED/REJECTED/SUSPENDED; `created_at`, `updated_at DATETIME NOT NULL` | Identity and current role/status. |
| `employee_profiles` | `id BIGINT PK`; `user_id BIGINT NOT NULL UNIQUE FK`; `employee_code VARCHAR(50) UNIQUE NULL`; `department VARCHAR(100) NULL`; `job_title VARCHAR(100) NULL` | One-to-one employee data. FK delete restrict/update cascade. |
| `training_domains` | id BIGINT PK; name VARCHAR(100) unique/non-null; description VARCHAR(1000) nullable; active BIT(1) non-null default 1 after V3; timestamps | Domain/category. |
| `training_modules` | id BIGINT PK; domain_id BIGINT nullable after V6 (initially not null); title VARCHAR(200); description VARCHAR(5000) nullable; status VARCHAR(20) check DRAFT/PUBLISHED/ARCHIVED; created_by BIGINT FK; timestamps; nullable published_at; browse index | Module and publication status. |
| `training_module_files` | id BIGINT PK; module_id/uploader BIGINT FKs; filename VARCHAR(255); storage_key VARCHAR(100) unique; mime VARCHAR(100); size_bytes BIGINT; `sha256 VARCHAR(64)` with ASCII/binary collation; nullable version_note VARCHAR(500); created_at; unique `(module_id,sha256)`; latest index | Module PDF metadata; bytes S3. |
| `tasks` | id BIGINT PK; title VARCHAR(200); description VARCHAR(5000) nullable; priority VARCHAR(20) checked LOW/MEDIUM/HIGH/URGENT; due_date DATE; created_by BIGINT FK; timestamps; due/priority indexes | Manager work item. |
| `task_assignments` | id BIGINT PK; task_id/employee_id BIGINT FKs; status VARCHAR(20) check TODO/IN_PROGRESS/COMPLETED/CANCELLED; active BOOLEAN; assigned/updated timestamps; unique task+employee; employee-active-status and task-active indexes | Independent employee progress for task. |
| `task_remarks` | id BIGINT PK; assignment_id/employee_id BIGINT FKs; remark VARCHAR(2000); created_at; assignment/date index | Employee commentary on assignment. |
| `project_tool_resources` | id BIGINT PK; tool_id VARCHAR(100); type VARCHAR(20) check VIDEO/DOCUMENT (V7 was VIDEO-only, V8 expanded); title VARCHAR(200); description VARCHAR(1000) nullable; filename VARCHAR(255); unique storage_key VARCHAR(160); mime VARCHAR(100); version VARCHAR(30) default 1.0; size_bytes BIGINT positive; uploader BIGINT FK; created_at; tool/date index | S3 resource metadata. `tool_id` is not FK; taxonomy is not persisted. |
| `flyway_schema_history` | Flyway-managed metadata; exact columns depend on Flyway version | Tracks applied migrations/checksums. |

All IDs are auto-increment BIGINT. Timestamp SQL types are DATETIME. FK delete actions in migration SQL are `RESTRICT` and update actions `CASCADE`. Migrations add tables in V1–V8: users/profile; domains; active type change; modules/files; tasks/assignments/remarks; nullable module domain; video resources; document support/version.

```mermaid
erDiagram
  USERS ||--o| EMPLOYEE_PROFILES : profile
  TRAINING_DOMAINS o|--o{ TRAINING_MODULES : categorizes
  USERS ||--o{ TRAINING_MODULES : creates
  TRAINING_MODULES ||--o{ TRAINING_MODULE_FILES : contains
  USERS ||--o{ TRAINING_MODULE_FILES : uploads
  USERS ||--o{ TASKS : creates
  TASKS ||--o{ TASK_ASSIGNMENTS : has
  USERS ||--o{ TASK_ASSIGNMENTS : receives
  TASK_ASSIGNMENTS ||--o{ TASK_REMARKS : has
  USERS ||--o{ TASK_REMARKS : writes
  USERS ||--o{ PROJECT_TOOL_RESOURCES : uploads
  USERS {
    BIGINT id PK
    VARCHAR email UK
    VARCHAR role
    VARCHAR account_status
  }
  EMPLOYEE_PROFILES {
    BIGINT id PK
    BIGINT user_id FK
    VARCHAR employee_code UK
  }
  TRAINING_DOMAINS {
    BIGINT id PK
    VARCHAR name UK
    BIT active
  }
  TRAINING_MODULES {
    BIGINT id PK
    BIGINT domain_id FK
    BIGINT created_by FK
    VARCHAR status
  }
  TRAINING_MODULE_FILES {
    BIGINT id PK
    BIGINT module_id FK
    BIGINT uploaded_by FK
    VARCHAR storage_key UK
    VARCHAR sha256
  }
  TASKS {
    BIGINT id PK
    BIGINT created_by FK
    VARCHAR priority
    DATE due_date
  }
  TASK_ASSIGNMENTS {
    BIGINT id PK
    BIGINT task_id FK
    BIGINT employee_id FK
    VARCHAR status
    BOOLEAN active
  }
  TASK_REMARKS {
    BIGINT id PK
    BIGINT assignment_id FK
    BIGINT employee_id FK
    VARCHAR remark
  }
  PROJECT_TOOL_RESOURCES {
    BIGINT id PK
    VARCHAR tool_id
    VARCHAR type
    VARCHAR storage_key UK
    BIGINT uploaded_by FK
  }
```

Entity mappings: `EmployeeProfile.user` is lazy one-to-one; several `ManyToOne` relationships are lazy. Enums store as strings. There are no entity cascade-removal mappings in the inspected classes. Assignment is a join entity because it has status/active/timestamps. A task can have many assignments; a `(task, employee)` unique key prevents duplicates. Remark references assignment and author. Project tool resource uploader references User; tool taxonomy has no DB table.

ORM maps objects to rows: JPA defines API/annotations; Hibernate implements it and generates SQL. `JpaRepository` supplies CRUD/paging; method names such as `findByEmail` derive queries; explicit JPQL handles joins/search. An entity can be transient (new, not persisted), managed (tracked in a persistence context), detached (no longer tracked), or removed (scheduled for delete). A managed entity changes within a transaction and Hibernate flushes at commit. Mapped relationships explicitly use LAZY; no explicit EAGER relationship mapping was found. Lazy loading delays relation reads; DTO mapping inside transaction helps avoid lazy serialization problems. Unique/FK constraints provide race-resistant integrity. Separate tables reduce duplicated data. Task response assembly may make repeated assignment/remark queries (N+1 risk) as pages grow.

Registration transaction checks duplicates, BCrypt-encodes password, creates pending EMPLOYEE and profile. Approval loads target and only permits pending employee. Login loads credentials then current user status. Schema changes should be new versioned forward migrations, not edits to already-applied migrations; Flyway checks history/checksums. `validate` catches mismatch at startup; migration rollback is not automatic.

## 10. Files and S3

### Implemented storage model

Verified prefixes: `training-pdfs/<UUID>.pdf`, `project-tools/documents/<UUID>.pdf`, and `project-tools/videos/<UUID>.mp4`. MySQL stores metadata/reference keys; S3 stores bytes. `TrainingFileStorageService` currently uploads PDFs to S3. `app.training.file-storage.location` exists as configurable local path and Compose persists it, but current training upload implementation uses S3 rather than this local directory; no local persistence path for these supported resources was found.

`S3Config` builds AWS SDK v2 `S3Client` and `S3Presigner` using `DefaultCredentialsProvider` and configured region. In EC2, absent higher-priority credentials, default chain can obtain and refresh temporary instance-profile credentials through instance metadata ([AWS SDK Java credentials chain](https://docs.aws.amazon.com/sdk-for-java/latest/developer-guide/credentials-chain.html), [EC2 role credentials](https://docs.aws.amazon.com/sdk-for-java/latest/developer-guide/ec2-iam-roles.html)). Production Compose passes region/bucket only, no access keys or host credential file. Actual IAM attachment/policy and bucket public-access configuration are **Not verified in the codebase**. Uploads request AES256 server-side encryption and do not set public ACLs.

```mermaid
sequenceDiagram
  actor Manager
  participant UI as React FormData dialog
  participant API as Nginx/Spring
  participant Sec as JWT + role rules
  participant Service
  participant S3
  participant DB as MySQL
  Manager->>UI: Pick file and enter metadata
  UI->>UI: Browser type/signature policy checks
  UI->>API: multipart request with Bearer token
  API->>Sec: Authenticate and require manager
  Sec->>Service: Controller passes MultipartFile/principal
  Service->>Service: Validate name/MIME/size/signature
  Service->>S3: PutObject at UUID key, SSE AES256
  S3-->>Service: Success
  Service->>DB: Persist resource metadata + key
  DB-->>Service: Generated ID/row
  Service-->>UI: Resource metadata/read URL
```

### Validation, reads, deletes

- Training PDFs: nonempty, default 10 MB service cap, `.pdf`, `application/pdf`, `%PDF-` within first 1024 bytes; reads file bytes, calculates SHA-256 and uploads. Duplicate module/hash rejected. `GetObject` buffers bytes to `ByteArrayResource` then controller returns PDF with attachment disposition/content length.
- Project Tools PDFs: nonempty, PDF name/MIME/header, default 10 MB, key under documents prefix.
- Project Tools videos: nonempty, `.mp4`, `video/mp4`, MP4 `ftyp` header, docker default max 200 MB, key under videos prefix.
- Spring Docker multipart cap is 210 MB; Nginx cap is 210 MB; service-specific PDF/video limits are lower.
- Project Tools listing returns metadata with 10-minute presigned S3 GET URL. Browser then fetches S3 directly. URLs are bearer capabilities; anyone holding a URL can access that object until expiry.
- S3 `PutObject`, `GetObject`, and `DeleteObject` paths exist. No custom S3 multipart/chunked uploader found; browser multipart/form-data is not the same feature.
- Project Tools service uploads object before DB save, registers cleanup on rollback, deletes replaced/removed object after DB commit. This limits orphaning but is not a distributed transaction; process crash windows can still need reconciliation.

Project Tool route reads require authentication; manager writes are under `/manager/**`. Training module service checks module visibility. S3 service exceptions are wrapped; Project Tools controller maps storage exceptions to 502. Invalid type/input usually 400; too large 413.

## 11. AWS architecture

### Repository-verifiable AWS facts

Jenkinsfile uses ECR registry account endpoint in `us-east-1`, repositories `wtp-backend`/`wtp-frontend`, and build-number tags. Production Compose references those image repos. S3 region/bucket are configured in the deployment setup. Deployment docs describe an Application EC2 with an instance profile and ECR authentication. These files do not provision AWS. Deployment values supplied by the project owner are AWS account `756536536458`, ECR/EC2 region `us-east-1`, S3 region `ap-south-1`, application role name `WTP-Application-EC2-Role`, and bucket `webkorps-training-pdfs-ayush-2026-756536536458-ap-south-1-an`. They are configuration inputs, not independent proof of current live AWS state.

| Service | Role in this design | Verification boundary |
| --- | --- | --- |
| EC2 | Application VM runs Docker Compose; separate CI agent may run Jenkins tools. | Agent label `ayush` is in Jenkinsfile; actual host, roles, IPs, types, groups are external. |
| ECR | Private image registry; CI pushes, runtime host pulls. | CLI login and repo refs are in source. |
| S3 | Object store for PDF/video bytes. | SDK code/config exists; live bucket policy, contents, encryption config are external. |
| IAM | Roles/policies authorize CI push, EC2 pull, app S3. | No role/policy JSON checked in. |
| SSM | Could remotely run deployment commands without SSH private key. | Not used by current Jenkinsfile; no SSM deployment stage. |
| CloudWatch | Could aggregate logs/metrics/alarms. | No agent/log/metric configuration found. |

IAM user is a potentially long-lived identity; role is assumed with temporary credentials through trust relationship; policy grants actions/resources. AWS managed policies are AWS-maintained, customer-managed policies reusable by account, inline policies attached directly. Least privilege means specific actions and resources. CI identity should push to two repos; application role should pull and access only required S3 paths. Separate roles reduce blast radius. `DefaultCredentialsProvider` supports environment/profile/container/instance sources; application Compose does not inject credentials, allowing EC2 instance profile use. Exact WTP role is external and not verified from source.

### SSM as a future deployment option

AWS Systems Manager can manage a registered EC2 instance through SSM Agent and the AWS control plane, so an operator or authorized Jenkins role can submit [Run Command](https://docs.aws.amazon.com/systems-manager/latest/userguide/run-command.html) without storing an SSH private key in Jenkins. A managed instance typically needs the agent, an EC2 instance role with appropriate Systems Manager permissions (commonly the AWS-managed `AmazonSSMManagedInstanceCore` policy, described in [AWS Systems Manager managed policies](https://docs.aws.amazon.com/systems-manager/latest/userguide/security-iam-awsmanpol.html)), and network access to SSM endpoints. Jenkins would separately need permission to send a command and inspect command status/output, scoped to approved instances/documents. A robust stage would select a release tag, invoke a controlled deployment script, poll completion, check health, and fail/rollback safely. Never pass plaintext secret values as Run Command parameters or embed them in shell commands; use a secure parameter mechanism and tightly scoped access. These role attachments, policies, agent settings, and Jenkins calls do not exist in the current pipeline; live AWS presence is **Not verified in the codebase**.

VPC is a virtual network, subnets are address ranges, route tables select paths, IGW provides internet routing for public subnets, security groups are stateful network firewalls. Public IP alone does not guarantee reachability; routes and rules also matter. Production docs recommend HTTP 80 and restricted admin access, but actual VPC/subnets/IGW/routes/security groups/public/private addresses are **Not verified in the codebase**. No ALB, NAT, VPC endpoint or DNS/TLS resource is defined. For hardening, consider ALB/TLS public edge, private application/database subnets and VPC endpoints to AWS services. These are proposals, not current facts.

```mermaid
flowchart LR
  Dev[Developer] --> Git[Git remote provider not verified]
  Git --> Jenkins[Jenkins controller]
  Jenkins --> Agent[Agent label ayush]
  Agent -->|AWS CLI push| ECR[(ECR us-east-1)]
  Agent -. no deployment stage .-> EC2[Application EC2]
  Browser -->|HTTP 80 in Compose config| EC2
  EC2 -->|role-based pull| ECR
  EC2 --> FE[Nginx/React] --> API[Spring backend] --> DB[(Compose MySQL volume)]
  API -->|SDK role credentials| S3[(S3 bucket, configured region)]
  SSM[SSM future option] -. not pipeline-wired .-> EC2
```

## 12. Docker and Compose

Docker image is a layered package; container is its running instance. Compose declares services, network, volumes, ports, dependencies, health probes and restart behavior. A named volume survives container replacement. MySQL's own container layer is disposable; `/var/lib/mysql` must be on a volume.

### Dockerfiles

- **Backend:** multi-stage build, Maven 3.9.11 + Temurin 21, Maven Wrapper package (`-DskipTests`); runtime Temurin 21 JRE Jammy, curl for health, non-root UID 10001, JAR at `/app/application.jar`, port 8080 internal. Docker image health check curls Actuator.
- **Frontend:** Node 22 Alpine, `npm ci`, Vite build with `/api/v1`, then Nginx stable Alpine receives `nginx.conf` and `dist`; port 80 and wget health check.
- Jenkins runs backend tests before image build, despite Docker packaging step skipping tests.

### Production Compose sections

- `mysql`: MySQL 8.4, required `PROD_MYSQL_*`; `wtp-prod-mysql-data:/var/lib/mysql`; `mysqladmin ping` health check; bridge network; no published port; restart `unless-stopped`.
- `wtp-backend`: tagged ECR backend; `SPRING_PROFILES_ACTIVE=docker`; DB host `mysql`; receives DB/JWT/bootstrap/CORS env, AWS region/bucket only; local file path volume; waits for healthy MySQL; curl Actuator health check; no host port; restart policy.
- `wtp-frontend`: tagged ECR frontend; only mapping `80:80`; waits for backend healthy; Nginx wget check; restart policy.
- `wtp-private`: user-defined bridge; Compose service names resolve as DNS names.
- Volumes: `wtp-prod-mysql-data` and `wtp-prod-training-files`; routine `down` without `-v` preserves them. `down -v` deletes state and is not a safe routine restart.
- `.env.prod` supplies `${PROD_*}` interpolation when passed explicitly. Environment variables can be inspected by privileged Docker users; protect env file and host.

Local `docker-compose.yml` is different: builds images locally, publishes MySQL/backend ports for development, uses local env variables, and mounts Windows AWS credentials. Do not treat that as production Compose.

Health-based `depends_on` delays backend until DB healthy and frontend until backend healthy at startup. It is not automatic recovery from every runtime outage. Docker restart policy restarts containers after host restart; volume lifecycle remains separate. Example safe command is `docker compose ... restart`, not `down -v`.

```mermaid
flowchart TB
  Internet -->|host :80 only| FE[Nginx React container]
  subgraph Docker[Application EC2 / wtp-private bridge]
    FE -->|/api/| BE[Spring :8080]
    BE --> DB[(MySQL :3306)]
    DB --> Vol[(wtp-prod-mysql-data)]
    BE --> Files[(wtp-prod-training-files)]
  end
  BE --> S3[(AWS S3)]
```

## 13. Nginx

Actual `frontend/nginx.conf`:

- `listen 80`, catch-all `server_name _`, root `/usr/share/nginx/html`, index `index.html` match Dockerfile copy location.
- `client_max_body_size 210m` is proxy request cap.
- `location ^~ /api/` proxies to `http://wtp-backend:8080`; no URI replacement slash means original `/api/v1/...` path is retained. Docker DNS resolves service name.
- HTTP/1.1 plus Host, real IP, forwarded-for, and forwarded-proto headers pass context upstream.
- `proxy_read_timeout` and `proxy_send_timeout` are 300s for long upload/response work.
- `location /` uses `try_files $uri $uri/ /index.html`, so React Router refresh returns SPA entry point.
- Static file extension location checks file exists then uses seven-day expiry and immutable cache header. Hashed assets are important when using long immutable cache.

Production browser connects to host port 80, Nginx serves assets or forwards API. It does not directly reach backend host port.

## 14. Jenkins

CI automatically verifies/builds/tests and publishes images. CD deploys the app; the checked-in Jenkinsfile does **not** deploy. It uses declarative pipeline syntax, agent label `ayush`, disables default checkout then explicitly runs `checkout scm`. Jenkins controller schedules; agent supplies shell, Java, Maven, Docker daemon, OpenSSL and AWS CLI. Actual agent host/role/SCM provider are external.

### Stages in order

1. **Checkout:** `checkout scm` obtains job revision.
2. **Verify CI Prerequisites:** verifies Java 21, Maven runs on Java 21, OpenSSL, Docker CLI and daemon.
3. **Backend Build:** `mvn -B compile` under backend.
4. **Backend Unit Tests:** generates ephemeral random DB/root/JWT values, starts disposable MySQL 8.4 with loopback dynamic port, waits for healthy, runs `mvn -B test`, sets dummy AWS environment and disables metadata/profile credential sources. A shell trap removes that exact container and attached anonymous volume. Failure emits safe DB diagnostics.
5. **Frontend Build:** `npm ci` and `npm run build` (TypeScript build plus Vite).
6. **Docker Image Build:** builds both images tagged `${BUILD_NUMBER}`.
7. **ECR Login:** AWS CLI `get-login-password --region us-east-1` piped to Docker login.
8. **Push Images to ECR:** tags full repository URIs and pushes both.

`post { always }` archives Surefire XML even on failure. No SSM, EC2, Compose, approval, or deployment stage is present. The pipeline needs external AWS identity; no `credentials()` binding is shown. Test DB cleanup is present; general image/workspace cleanup is not evident.

```mermaid
flowchart TD
  A[Checkout scm] --> B[Prerequisites]
  B --> C[Backend compile]
  C --> D[Ephemeral MySQL + Maven tests]
  D --> E[Frontend npm ci + build]
  E --> F[Docker images with BUILD_NUMBER]
  F --> G[ECR login]
  G --> H[Push both images]
  H --> I[Archive Surefire reports]
  H -. not implemented .-> J[EC2/SSM Compose deploy]
```

ECR is a registry, image is package and container is runtime instance. Build-number tags link artifacts to builds. Production Compose applies one `PROD_IMAGE_TAG` to both repos and expects a matching image pair. Jenkins does not produce a release manifest or `latest` alias.

## 15. Deployment flow

```text
Developer pushes revision (hosting provider unverified)
 → Jenkins checkout and checks
 → backend compile + tests using throwaway MySQL
 → frontend typecheck/build
 → Docker build
 → ECR auth and tagged image push
 → separate operator/manual EC2 Compose rollout per DEPLOYMENT.md
 → Nginx available to browser on HTTP port 80
```

This is automated CI and image publication, not fully automated CD. `DEPLOYMENT.md` has EC2 preparation, role-based ECR authentication, Compose config/pull/up, health/logs, tag update, and rollback commands. For illustration (no secrets shown):

```sh
aws ecr get-login-password --region us-east-1 |
  docker login --username AWS --password-stdin 756536536458.dkr.ecr.us-east-1.amazonaws.com
cd /opt/wtp
docker compose --env-file .env.prod -f docker-compose.prod.yml config -q
docker compose --env-file .env.prod -f docker-compose.prod.yml pull
docker compose --env-file .env.prod -f docker-compose.prod.yml up -d
docker compose --env-file .env.prod -f docker-compose.prod.yml ps
```

Update tag after verifying both images and migration compatibility. Rollback previous pair only if it can read current schema; migrations are not automatically reversed. Back up DB before risky migration and never remove named volumes for routine restart.

## 16. Configuration

### Spring profiles

`application.properties` contains base defaults and is tracked in this checkout. Its literal sensitive-looking values are deliberately not reproduced; maintainers should review privately. `application-docker.properties` overrides datasource URL/credentials, JWT, bootstrap manager, CORS, file settings, multipart limits, region/bucket. Production Compose activates `docker`. Docker profile enables Flyway, disables Flyway clean/SQL init, uses Hibernate `validate`, exposes health only, and sets max multipart file/request size 210 MB. `application-e2e.properties` accepts `WTP_E2E_*`; Jenkins supplies throwaway DB/dummy AWS values.

Compose `.env` interpolation is host-side. Production uses `PROD_` names to avoid accidentally using local values and maps them into app/MySQL environment variables. `.env.example` is placeholders; `.env.prod` should be private/ignored. Environment variables are not a vault: Docker administrators can inspect runtime config.

| Runtime variable family | Purpose in the Docker Spring profile |
| --- | --- |
| `MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD` | JDBC connection endpoint/schema and application credentials; Compose uses host `mysql`. |
| `JWT_SECRET`, `JWT_EXPIRATION_MS` | Base64 signing key and access token lifetime. |
| `BOOTSTRAP_MANAGER_NAME`, `BOOTSTRAP_MANAGER_EMAIL`, `BOOTSTRAP_MANAGER_PASSWORD` | Initial manager seeder configuration; password only used if that email is absent. |
| `APP_CORS_ALLOWED_ORIGINS` | Comma-separated browser origins allowed by SecurityConfig. |
| `AWS_REGION`, `AWS_S3_BUCKET_NAME` | AWS SDK S3 region and bucket. No access key variables are set in production Compose. |
| `TRAINING_FILE_STORAGE_PATH` | Configured local application data directory; production Compose persists it even though current shared PDF/video flows use S3. |
| `TRAINING_MAX_FILE_SIZE`, `PROJECT_TOOLS_MAX_VIDEO_SIZE`, `PROJECT_TOOLS_MAX_DOCUMENT_SIZE` | Optional service-level file limits; Docker profile contains defaults. |
| `VITE_API_BASE_URL` | Frontend build-time API base, not a secret; production uses same-origin `/api/v1`. |
| `PROD_*` | Compose interpolation values for image tag, DB secrets, JWT, bootstrap manager and CORS. These are host-side names mapped into the runtime variables above. |

`JWT_SECRET` must decode from Base64 to at least 32 bytes for current `JwtService`. The production Compose file pins `AWS_REGION` and bucket rather than taking them from a secret-bearing env file.

Vite variables prefixed `VITE_` are embedded in built browser code and public. `VITE_API_BASE_URL` is routing only; never store DB/JWT/AWS secrets in it. `APP_CORS_ALLOWED_ORIGINS` controls allowed browser origins; choose exact public origin.

Secrets must not be committed. Ignore rules do not erase already tracked content from history. If a tracked literal is a real credential, rotate and remove it from Git history through approved process; document only variable names, never values.

## 17. Security gaps and improvements

### Implemented

BCrypt; signed/expiring JWT; approved-account check; manager route RBAC; service-level task/profile/module ownership; DTO boundary; input and file validation; S3 AES256 request and no public ACL; production no public MySQL/backend ports; no production AWS keys/Windows credential mounts; backend non-root runtime; private Compose bridge; named volumes; health checks and restarts.

### Security gaps and production improvements

1. JWT localStorage is script-readable; reduce XSS risk and evaluate HttpOnly/SameSite cookie/BFF design with CSRF protection.
2. No refresh/revocation/password reset, rate limiting, or login abuse control found.
3. Production Compose publishes HTTP only; terminate TLS, redirect HTTP, and set trusted proxy headers.
4. `.env.prod` is still environment-based secret delivery; protect it or adopt Secrets Manager/Parameter Store with controlled injection.
5. `application.properties` is tracked despite ignore rules and includes literal configuration values. Review/rotate any real credential and clean history; do not copy values here.
6. IAM role policies, bucket Block Public Access, bucket policy, lifecycle, and key scoping are not checked in; verify least privilege in AWS.
7. File signature checks are not malware scanning; add quarantine/scanning and quotas if required.
8. Presigned URLs are bearer capabilities; avoid logging/sharing and consider referrer/cache headers.
9. No checked-in CloudWatch/OTel logs, metrics, alarms, backup automation, or restore playbook configuration.
10. Pin/scanning/SBOM/signing and ECR immutability/lifecycle controls are not configured here.
11. Reassess N+1 task response queries and add batching/projections as measured scale requires.
12. CSRF is disabled for stateless bearer design; revisit if moving auth to cookies.

These gaps are code/deployment-file observations; AWS console controls may exist but are **Not verified in the codebase**.

## 18. Troubleshooting

| Scenario | Cause/check | General fix |
| --- | --- | --- |
| Invalid login | LoginService/provider, wrong password, user missing; check account status without logging credentials. | Verify approved account; use reset workflow only if later implemented. |
| Expired token | JWT exp or frontend expiry check; 401 and auth state cleared. | Sign in again; no refresh flow exists. |
| 401 | Missing/invalid token, signing key mismatch, user absent/not approved. Inspect request header presence and backend safe diagnostics. | Re-authenticate, check profile/key/account. |
| 403 | Valid identity without role/ownership or rejected state transition. | Use correct role/resource; do not weaken route rules. |
| 400 | DTO/service validation, malformed JSON/enum, missing multipart file. | Match DTO/enum/field names and limits. |
| DB startup failure | MySQL health/env/network/old volume credentials/Flyway/schema validation. | Check logs and volume initialization; use forward migration; do not delete volume to change password. |
| S3 AccessDenied | Role, trust, region, bucket/key scope or network. | Confirm instance role/default chain and least-privilege S3 actions. |
| Upload 413 | Nginx/Spring cap or endpoint type limit. | Check layer; 210 MB transport cap does not override 10 MB PDF/200 MB video service limits. |
| Container unhealthy | `compose ps`, service logs, probe, dependency state. | Fix dependency/config and recreate without volume deletion. |
| React route 404 on refresh | SPA fallback absent in deployed Nginx image. | Verify `try_files ... /index.html`. |
| API 502/refused | Nginx upstream, service DNS, backend health/network. | Check `wtp-backend:8080`, shared network, logs. |
| Jenkins prerequisite failure | Agent lacks Java/Maven/OpenSSL/Docker/AWS CLI. | Fix selected agent environment and daemon access. |
| Jenkins test failure | MySQL readiness, migration, test assertion. | Inspect Surefire and emitted DB diagnostics; use isolated DB only. |
| ECR denied | Wrong region/account/repo/tag or role policy/login. | Check caller identity, us-east-1, re-login, repository permissions/tag. |
| SSM failure | Only relevant to future/external deployment; current Jenkins does not invoke SSM. | Check agent registration, role, endpoints, command output if introduced. |
| Rollback loses data | Wrong Compose project/volume or `down -v`. | Preserve volumes, snapshot first, review schema compatibility. |

```sh
docker compose --env-file .env.prod -f docker-compose.prod.yml ps
docker compose --env-file .env.prod -f docker-compose.prod.yml logs --tail=200 wtp-backend
docker compose --env-file .env.prod -f docker-compose.prod.yml exec wtp-backend curl --fail http://127.0.0.1:8080/actuator/health
aws sts get-caller-identity
```

## 19. Scalability and future architecture

Current target is one EC2/Compose host with one backend, Nginx, and MySQL container/volume: a single-host failure domain. S3 separates binary storage but the app/network/IAM remains required. There is no checked-in load balancer, RDS, autoscaling, monitoring, or backup automation.

Proposed path:

- Move MySQL to private RDS for managed backups/maintenance/HA; migrate data intentionally, enable TLS and scoped DB credentials.
- Add ALB and multiple backend replicas. Stateless JWT helps, but all replicas need same key/config and DB lookup capacity. Use compatible rolling schema changes.
- Add HTTPS/custom domain through ALB/certificate/DNS and redirect HTTP.
- Add tested DB backups/restore, S3 versioning/lifecycle if appropriate, CloudWatch or OTel logs/metrics/traces and alarms.
- Add gated Jenkins SSM or deployment service stage with immutable artifact, approval, health check, audit trail and rollback. This is not current behavior.
- Optimize measured DB hotspots (task response query fan-out), page large lists, cache stable metadata with invalidation. Redis is not present.
- Consider direct-to-S3 upload for large files with signed restrictions, scan/quarantine, and metadata reconciliation. Current app proxies upload bytes through Nginx/backend.

## 20. Glossary

| Term | Definition with WTP example |
| --- | --- |
| Client-server | Client asks server for data; React browser calls Spring API. |
| REST | Resource-oriented HTTP conventions; `GET /modules` reads modules. |
| API | Software communication contract; `platformApi.ts` calls backend routes. |
| JSON | Structured text payload; login request has email/password. |
| HTTP | Browser/server request-response protocol. |
| JWT | Signed token with user claims and expiry; sent as Bearer. |
| Authentication | Establish identity; login verifies password. |
| Authorization | Permit/deny action; manager routes require manager role. |
| RBAC | Access based on role; WTP has MANAGER/EMPLOYEE. |
| ORM | Object-row mapping; Hibernate maps Task to SQL table. |
| JPA | Persistence API/annotations used by entities/repositories. |
| Hibernate | JPA implementation generating SQL and tracking entities. |
| Dependency injection | Spring supplies a service to a controller constructor. |
| IoC | Spring controls bean lifecycle/construction. |
| DTO | API payload object such as LoginResponse. |
| Entity | Persistent Java class such as TrainingModule. |
| Repository | Data access abstraction such as UserRepository. |
| Service layer | Workflow rules, e.g. TaskService validates assignees. |
| Controller | HTTP mapping boundary. |
| Filter/middleware | Pre-controller request processing; JWT filter authenticates. |
| CORS | Browser cross-origin policy, not authorization. |
| SQL | Relational query/schema language; Flyway files are SQL. |
| Migration | Versioned schema delta; V5 creates task tables. |
| Flyway | Tool applying ordered migrations. |
| Docker | Packages/runs isolated processes. |
| Container | Running instance of image. |
| Image | Layered package Jenkins pushes to ECR. |
| Registry | Image store; ECR holds WTP images. |
| Reverse proxy | Nginx forwards `/api/` to Spring. |
| CI/CD | Automated integration/release; current CI pushes images but does not deploy. |
| IAM | AWS identity and permission system. |
| EC2 | AWS virtual machine hosting Compose target. |
| ECR | AWS container registry. |
| S3 | Object storage for supported binaries. |
| SSM | AWS managed command channel; not Jenkins-wired here. |
| VPC | AWS virtual network; actual WTP VPC not verified. |
| Security group | Stateful AWS network firewall; exact rules not in repo. |
| Environment variable | Runtime config such as MYSQL_HOST. |
| Persistent volume | Container-external storage preserving MySQL files. |
| Health check | Probe; backend uses Actuator and MySQL uses mysqladmin. |
| Spring Bean | Object managed by Spring, such as S3Client. |
| Presigned URL | Temporary signed S3 capability for one object. |
| Multipart form | HTTP encoding for fields and files. |
| SPA | Single-page frontend; Nginx fallback serves React entry. |
| BCrypt | Slow salted password hash. |
| HMAC | Keyed signing used for JWT integrity. |
| Transaction | DB unit commit/rollback; registration creates user/profile. |
| Lazy loading | Related row fetched when needed; entity relations commonly use LAZY. |
| N+1 query | One query per item after a list query; task response mapping may exhibit this. |
| Idempotency | Repeat-safe operation; POST upload creates new object and is not inherently idempotent. |

## 21. Interview questions

Each answer provides a short response, explanation, and project example in one compact entry. Practice expanding the explanation in your own words.

### Project overview

1. **What problem does WTP solve?** Short: centralizes training, approvals, tasks. Detail: replaces scattered resource/work tracking. Example: employee registration leads to approved portal and assigned tasks.
2. **Who uses it?** Short: managers and employees. Detail: role controls capabilities. Example: only manager can call `/manager/tasks`.
3. **What is persisted?** Short: account, task, module and resource metadata. Detail: not all UI state is server data. Example: taxonomy additions in provider are in-memory.
4. **What is partial?** Short: dashboards/taxonomy and some previews. Detail: fixture state does not survive reload. Example: DOCX Project Tool preview is browser-only.
5. **Give a one-sentence summary.** Short: role-based learning/task portal. Detail: React/Spring/MySQL/S3 architecture. Example: module PDF metadata in SQL and bytes in S3.

### Architecture

6. **How does a request travel?** Short: React → Nginx → filters → controller/service/repository → MySQL. Detail: reverse proxy then layered request lifecycle. Example: task list query.
7. **Why Nginx?** Short: static serving plus API proxy. Detail: also supports SPA deep links. Example: `try_files` returns index on refresh.
8. **How does Compose networking work?** Short: service DNS on bridge. Detail: internal ports need no host publication. Example: `wtp-backend` resolves from Nginx.
9. **What is the failure boundary?** Short: single EC2 is a single host failure domain. Detail: all Compose tiers stop together. Example: RDS/ALB are future options.
10. **Why separate S3?** Short: object bytes differ from relational metadata. Detail: database stays smaller and objects use object storage. Example: PDF bytes not stored in MySQL.

### Frontend

11. **Where does app start?** Short: `main.tsx`. Detail: mounts providers and router. Example: AuthProvider wraps routes.
12. **How are routes guarded?** Short: RequireAuth checks local user/role. Detail: UX guard only; backend rechecks. Example: crafted manager API still gets denied.
13. **How is API URL selected?** Short: localhost in dev, relative path in production. Detail: allows Nginx same origin. Example: `/api/v1`.
14. **How is token stored?** Short: localStorage. Detail: expiry checked and 401 may clear it. Example: `wtp.accessToken`.
15. **What is token-storage risk?** Short: JS-readable token. Detail: XSS can steal it; consider cookie/BFF strategy. Example: no HttpOnly cookie currently.
16. **Which Project Tools state is server-backed?** Short: PDF/MP4 resources only. Detail: taxonomy and DOC/DOCX preview local. Example: resource list endpoint vs fixture categories.

### Spring Boot

17. **Controller responsibility?** Short: bind HTTP and delegate. Detail: keep workflow in service. Example: TaskController delegates to TaskService.
18. **Service responsibility?** Short: business rules and coordination. Detail: validates ownership/data and persists. Example: approved-employee assignment check.
19. **Explain DI.** Short: Spring supplies dependencies. Detail: container manages beans/lifecycle. Example: controller constructor receives service.
20. **Why DTOs?** Short: separate API contract from entity. Detail: reduce accidental field/lazy relation exposure. Example: UserResponse omits password hash.
21. **What does `@Transactional` do?** Short: commit/rollback boundary. Detail: changes become atomic DB work. Example: registration creates user and profile together.
22. **How is validation applied?** Short: `@Valid` plus Jakarta constraints. Detail: service also validates workflow. Example: task title nonblank.

### REST APIs

23. **How create task?** Short: manager POST with title/priority/date. Detail: authorization, validation, service save. Example: returns 201.
24. **How paging works?** Short: page/size query parameters. Detail: Spring Page includes count metadata. Example: employee list defaults size 20.
25. **Why multipart?** Short: carries file and metadata together. Detail: FormData encodes file part. Example: `file` plus `versionNote`.
26. **What means 204?** Short: success with no body. Detail: delete route uses it. Example: deleting module file.
27. **400 vs 403?** Short: invalid data vs insufficient permission. Detail: auth filter may reject before controller. Example: invalid enum vs employee manager request.

### Authentication and authorization

28. **How password checked?** Short: Dao provider and BCrypt. Detail: DB hash loaded by UserDetailsService then compared. Example: raw password is not stored.
29. **JWT claims?** Short: subject/email, user ID, role, issued/expiry. Detail: signed, not encrypted. Example: no secrets in claims.
30. **Does filter trust role claim?** Short: reloads user and derives current authority. Detail: current status/role can affect request. Example: rejected user cannot keep access until expiry.
31. **401 vs 403?** Short: unauthenticated vs unauthorized. Detail: missing token vs wrong role. Example: employee token on manager path.
32. **Is logout revocation implemented?** Short: no. Detail: frontend removes local copy only; token otherwise expires. Example: no revocation store.
33. **Why BCrypt?** Short: salted and slow. Detail: raises offline guessing cost. Example: registration and bootstrap use PasswordEncoder.

### Database and SQL

34. **Name core tables.** Short: users, profiles, modules/files, tasks/assignments/remarks, Project Tool resources. Detail: V1–V8 migrations define them. Example: V5 task tables.
35. **Why task assignment table?** Short: each assignee has own progress. Detail: join row carries status/active/timestamps. Example: two employees can differ in status.
36. **What does unique task+employee do?** Short: prevents duplicate assignment rows. Detail: DB enforces under concurrency. Example: reassign toggles active.
37. **Meaning of Hibernate validate?** Short: checks mapping/schema. Detail: not DDL creation. Example: missing column causes startup failure.
38. **Why Flyway?** Short: versioned schema evolution. Detail: same ordered scripts in environments. Example: V8 adds document support.
39. **What is N+1?** Short: repeated relation queries per result. Detail: latency grows with page size. Example: mapping task assignments/remarks.
40. **Can module omit domain?** Short: yes after V6. Detail: schema/entity allow null. Example: standalone module.

### AWS

41. **Why S3?** Short: durable binary object store. Detail: SQL holds metadata/key. Example: `training-pdfs/` prefix.
42. **How EC2 credentials work?** Short: SDK default chain can use instance profile. Detail: temporary role creds, no source key. Example: S3Config uses DefaultCredentialsProvider.
43. **What should runtime role allow?** Short: ECR pull plus scoped S3 operations. Detail: least privilege. Example: only WTP object prefixes.
44. **What does ECR do?** Short: private image registry. Detail: Jenkins pushes, host pulls. Example: build number tag.
45. **Is SSM used?** Short: no in current Jenkinsfile. Detail: can be future remote command channel. Example: no send-command stage.
46. **Is bucket privacy proved?** Short: no live policy proof. Detail: code avoids public ACL and uses signed/API access. Example: verify Block Public Access in AWS.
47. **What is instance profile?** Short: role attachment for EC2. Detail: supplies temporary credentials. Example: app avoids permanent keys.

### Docker

48. **Image vs container?** Short: package vs running instance. Detail: tag tracks image release. Example: ECR backend image becomes Compose service.
49. **Why DB volume?** Short: survive container replacement. Detail: container writable layer is disposable. Example: `/var/lib/mysql` named volume.
50. **Which host ports?** Short: only 80 in prod Compose. Detail: backend/DB internal. Example: Nginx reaches backend by DNS.
51. **Healthy dependency means?** Short: startup waits for probe. Detail: not runtime self-healing. Example: frontend waits for Actuator.
52. **Why multi-stage build?** Short: smaller runtime without build toolchain. Detail: compile in Maven/Node, run in JRE/Nginx. Example: backend non-root runtime.

### Jenkins and CI/CD

53. **What pipeline stages?** Short: checkout, checks, builds/tests, Docker, ECR push. Detail: backend test uses ephemeral MySQL. Example: stage order in Jenkinsfile.
54. **Does pipeline deploy?** Short: no. Detail: ECR push is final delivery step. Example: Compose rollout separate.
55. **What is agent?** Short: worker executing stages. Detail: controller schedules, agent has workspace/tools. Example: label `ayush`.
56. **How tagged?** Short: Jenkins build number. Detail: tag both backend/frontend pair. Example: `PROD_IMAGE_TAG` selects pair.
57. **How tests isolate DB?** Short: random credentials and temporary MySQL. Detail: loopback port, health wait, cleanup trap, dummy AWS. Example: E2E profile variables.
58. **How add safe CD?** Short: gated deploy and health/rollback. Detail: role, immutable tag, schema compatibility and audit. Example: future SSM stage.

### Security

59. **Anonymous endpoints?** Short: auth routes and health. Detail: rest require authentication; manager paths manager. Example: `/auth/register`.
60. **Why CORS not auth?** Short: browser policy only. Detail: curl/non-browser can still call; server auth required. Example: bearer filter.
61. **Presigned URL risk?** Short: possession grants temporary access. Detail: expires after configured 10 minutes. Example: avoid logging it.
62. **File checks?** Short: size, suffix, MIME, signature. Detail: server validates beyond UI. Example: MP4 `ftyp` check.
63. **Why separate CI/runtime IAM roles?** Short: different permissions reduce blast radius. Detail: push vs pull/S3. Example: scoped ECR repos.
64. **Priority security improvement?** Short: TLS and localStorage/XSS. Detail: TLS edge plus safer token design. Example: Compose currently HTTP port 80.

### Production troubleshooting

65. **Backend unhealthy?** Short: check DB, env, Flyway, schema and logs. Detail: startup needs valid config and migrations. Example: Compose logs.
66. **413 upload?** Short: one of proxy, servlet or type limit. Detail: transport cap differs from PDF/video limit. Example: 10 MB training PDF.
67. **ECR pull denied?** Short: identity, region, repo permission, login, tag. Detail: token is region-specific and temporary. Example: `aws sts get-caller-identity`.
68. **Nginx upstream fails?** Short: DNS/network/port/health. Detail: names resolve only on shared network. Example: `wtp-backend:8080`.

### Scalability and future improvements

69. **Why RDS?** Short: managed DB operations/backup/HA. Detail: separate persistence from EC2. Example: migrate data to private RDS.
70. **Can backend scale horizontally?** Short: yes with shared key and compatible schema. Detail: stateless sessions help; DB still queried each request. Example: ALB to replicas.
71. **What monitoring add?** Short: logs, metrics, traces, alarms. Detail: latency, errors, disk/DB/S3/health. Example: CloudWatch not configured in repo.
72. **How improve file safety?** Short: scanning/quarantine. Detail: signature check is not malware detection. Example: release only after clean scan.
73. **Where cache?** Short: stable catalog metadata. Detail: define invalidation; do not leak personalized data. Example: active domains.
74. **What beyond ECR push for CD?** Short: controlled rollout, verify, rollback. Detail: approval, backup/schema plan, health gates. Example: Compose deploy stage absent now.

## 22. How to explain WTP in an interview

### Two-minute version

“Webkorps Training Platform is a role-based employee learning and task portal. Employees register in pending state and managers approve them. Approved employees log in and receive a JWT. React and TypeScript render role-specific screens. Spring Boot exposes the REST API, Spring Security checks tokens and roles, BCrypt protects password storage, MySQL holds identity/training/task metadata, and Flyway versions the schema. PDF and MP4 bytes are stored in S3 while MySQL stores object references. Nginx serves the compiled SPA, supports React deep-link refresh, and proxies `/api/` to Spring. Docker Compose connects frontend, backend and MySQL; Jenkins builds/tests and publishes build-tagged images to ECR. The current pipeline does not deploy to EC2; that rollout is separate. Some dashboard and Project Tool taxonomy state is fixture-backed, which is important to distinguish from persisted features.”

### Five-minute architecture version

Start at the browser: Nginx returns static React files; React Router selects manager/employee routes; Axios sends same-origin `/api/v1` requests. Nginx proxies `/api/` to Spring. Spring's JWT filter loads the current user and role, then route rules authorize. Controllers bind DTOs and delegate. Services enforce workflow rules and call Spring Data/Hibernate for MySQL; file services validate and call S3. MySQL contains accounts, profile, modules/files metadata, tasks/assignments/remarks and Project Tool resources. Flyway applies migrations; Hibernate validates schema. Explain training download vs Project Tools presigned links. Compose keeps DB/backend internal, publishes port 80 and persists volumes. Jenkins stops after pushing to ECR; no SSM/CD rollout exists. Mention local fixtures and next steps.

### Ten-minute technical walkthrough

1. Business need, roles and pending approval.
2. `main.tsx`, providers, route tree and local-vs-server state.
3. Login path: controller → AuthenticationManager → DAO provider → UserDetailsService → BCrypt → approval → JWT → localStorage.
4. Later request: filter → DB reload → SecurityContext → role check → controller/service.
5. Choose concrete task or module upload and follow controller/service/repository/DTO.
6. Explain ERD, constraints, V1–V8 Flyway and validation.
7. Explain S3 prefixes, IAM default chain, metadata vs bytes, presigned URL.
8. Explain Dockerfiles, Compose network/health/volume and Nginx routes.
9. Explain Jenkins test isolation and ECR image tags; call out no deploy stage.
10. Discuss security/availability gaps and prioritized future design.

### Presentation order

Business → users/journey → architecture diagram → one real workflow → security/login → data model → S3 → Docker/Nginx → Jenkins and manual deployment boundary → gaps and roadmap. This gives the audience context before implementation detail.

## 23. Verification limits

Reviewed actual controllers, DTOs, services, entities, repositories, security/S3 configuration, profile-property keys, Maven/frontend dependencies, frontend router/providers/API helpers/pages, Flyway V1–V8, Dockerfiles, both Compose files, Nginx config, Jenkinsfile and deployment docs. No application source file was changed for this documentation task.

Source cannot prove that a role is attached to an EC2 instance, a bucket is private, a VPC/security group exists, an endpoint is reachable, Jenkins uses GitHub, or a production deploy succeeded. Verify those in AWS/Jenkins operational tooling. API status descriptions marked “likely” follow code/framework behavior; only explicit status annotations/returns are directly declared. Where source did not prove behavior, this guide says **Not verified in the codebase** rather than inventing it.
