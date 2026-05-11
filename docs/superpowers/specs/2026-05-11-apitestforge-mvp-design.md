# ApiTestForge MVP Design

## 1. Goal

Build the first usable MVP of ApiTestForge: a web-based interface testing platform that lets a user log in, create a project, configure environments, import Swagger/OpenAPI definitions, manage interfaces and test cases, generate cases through AI-or-rule fallback, execute saved cases, and view execution reports.

The MVP focuses on one stable product loop:

`Login -> Project -> Environment -> Import API docs -> Interface list -> Generate/Edit cases -> Execute -> Report`

## 2. Confirmed Scope

### In Scope

- Account/password login with JWT authentication.
- Project CRUD owned by the current user.
- Project environment management: base URL, headers, variables, timeout, environment type.
- Swagger/OpenAPI import from uploaded JSON/YAML file and remote URL.
- Module/interface list generated from OpenAPI tags and paths.
- Interface detail view with request parameters, body schema, response schema, cases, and recent execution records.
- Test case management: create, edit, copy, delete, enable/disable, priority, case type, request data, and assertion rules.
- Case generation:
  - If AI configuration exists, call an AI client to generate cases.
  - If AI is not configured or fails, generate cases from local rule templates.
- Execution:
  - Single case execution.
  - Single interface execution for all enabled cases.
- Execution records and report overview:
  - Total, passed, failed, pass rate.
  - Response time.
  - Failure reason.
  - Request and response details.

### Out of Scope for MVP

- End-to-end flow orchestration.
- Single-interface pressure testing.
- Fine-grained role permission matrix.
- Operation audit log.
- CI/CD scheduled execution.
- Distributed execution queue.
- Full Excel/HTML export polish. Basic report pages are in scope; exports can be added after the loop is stable.

## 3. Technology Stack

### Backend

- Java 17
- Spring Boot 3
- Spring Security + JWT
- MySQL 8
- MyBatis-Plus
- Maven
- Knife4j / OpenAPI documentation
- Jackson for JSON processing
- Swagger/OpenAPI parser library for import

### Frontend

- React
- TypeScript
- Vite
- Ant Design
- React Router
- Axios
- React Query for server state and API cache.

## 4. System Architecture

The app is a standard frontend/backend web system.

- React provides the management console UI.
- Spring Boot exposes REST APIs and handles authentication, business logic, import parsing, test execution, and report aggregation.
- MySQL stores users, projects, environments, imported interfaces, test cases, execution runs, and execution results.
- The test execution engine is part of the backend service in MVP. It sends HTTP requests using saved case data and selected environment configuration, then evaluates assertion rules and writes execution results.
- The AI generation service is behind an interface. MVP supports a configurable AI provider later, but always includes local rule generation as a deterministic fallback.

## 5. Backend Module Boundaries

### auth

Handles login, password hashing, JWT issue/validation, and current-user lookup.

Public API:

- `POST /api/auth/login`
- `GET /api/auth/me`
- `POST /api/auth/logout`

### project

Owns project CRUD and the basic user/project relationship. MVP can treat the creator as project owner and only show owned projects.

Public API:

- `GET /api/projects`
- `POST /api/projects`
- `GET /api/projects/{projectId}`
- `PUT /api/projects/{projectId}`
- `DELETE /api/projects/{projectId}`
- `GET /api/projects/{projectId}/overview`

### environment

Stores request base URLs, global headers, variables, timeouts, and environment type.

Public API:

- `GET /api/projects/{projectId}/environments`
- `POST /api/projects/{projectId}/environments`
- `PUT /api/environments/{envId}`
- `DELETE /api/environments/{envId}`

### api-import

Imports OpenAPI definitions from file or URL. It normalizes tags into modules and paths into API endpoint records.

Public API:

- `POST /api/projects/{projectId}/imports/file`
- `POST /api/projects/{projectId}/imports/url`
- `GET /api/projects/{projectId}/imports`

### endpoint

Provides module and interface browsing.

Public API:

- `GET /api/projects/{projectId}/modules`
- `POST /api/projects/{projectId}/modules`
- `PUT /api/modules/{moduleId}`
- `DELETE /api/modules/{moduleId}`
- `GET /api/projects/{projectId}/endpoints`
- `GET /api/endpoints/{apiId}`
- `PUT /api/endpoints/{apiId}`

### testcase

Stores reusable test cases under an interface. Execution always uses saved cases, not fresh AI output.

Public API:

- `GET /api/endpoints/{apiId}/cases`
- `POST /api/endpoints/{apiId}/cases`
- `PUT /api/cases/{caseId}`
- `POST /api/cases/{caseId}/copy`
- `PATCH /api/cases/{caseId}/enabled`
- `DELETE /api/cases/{caseId}`

### case-generation

Generates case drafts from interface metadata. It returns drafts that the user can edit and save.

Public API:

- `POST /api/endpoints/{apiId}/case-generations`
- `POST /api/endpoints/{apiId}/case-generations/save`

Generation behavior:

- Build a normalized interface context from endpoint schemas.
- Try configured AI provider when enabled.
- Validate generated output against the case draft schema.
- Fall back to local templates when AI is unavailable or invalid.

### execution

Executes saved cases against a selected environment and writes run/result records.

Public API:

- `POST /api/cases/{caseId}/execute`
- `POST /api/endpoints/{apiId}/execute`
- `GET /api/projects/{projectId}/runs`
- `GET /api/runs/{runId}`

### report

Aggregates execution data for project and run reports.

Public API:

- `GET /api/projects/{projectId}/reports/overview`
- `GET /api/runs/{runId}/report`

## 6. Core Data Model

Use snake_case database columns and Java entity classes with clear domain names.

### user

- `id`
- `username`
- `password_hash`
- `nickname`
- `email`
- `status`
- `created_at`
- `updated_at`

### project

- `id`
- `name`
- `description`
- `owner_id`
- `status`
- `created_at`
- `updated_at`

### environment

- `id`
- `project_id`
- `name`
- `base_url`
- `headers_json`
- `variables_json`
- `timeout_ms`
- `env_type`
- `created_at`
- `updated_at`

### api_module

- `id`
- `project_id`
- `name`
- `description`
- `sort_order`
- `created_at`
- `updated_at`

### api_doc

- `id`
- `project_id`
- `name`
- `source_type`
- `source_url`
- `content_json`
- `created_at`

### api_endpoint

- `id`
- `project_id`
- `module_id`
- `name`
- `method`
- `path`
- `description`
- `request_schema_json`
- `response_schema_json`
- `created_at`
- `updated_at`

### test_case

- `id`
- `api_id`
- `name`
- `case_type`
- `priority`
- `enabled`
- `request_headers_json`
- `request_params_json`
- `request_body_json`
- `expected_status`
- `assert_rules_json`
- `description`
- `created_at`
- `updated_at`

### test_run

- `id`
- `project_id`
- `env_id`
- `run_type`
- `target_id`
- `status`
- `total`
- `passed`
- `failed`
- `pass_rate`
- `started_at`
- `finished_at`
- `created_by`

### test_result

- `id`
- `run_id`
- `case_id`
- `api_id`
- `request_url`
- `request_method`
- `request_headers_json`
- `request_body`
- `response_status`
- `response_body`
- `response_time_ms`
- `assert_result`
- `fail_reason`
- `created_at`

## 7. Assertion Model

MVP supports a small deterministic assertion set:

- HTTP status equals expected status.
- JSON field exists by simple JSONPath.
- JSON field equals expected value.
- Response time less than configured milliseconds.

Assertion rules are stored as JSON:

```json
[
  { "type": "STATUS_EQUALS", "expected": 200 },
  { "type": "JSON_PATH_EXISTS", "path": "$.data" },
  { "type": "JSON_PATH_EQUALS", "path": "$.code", "expected": 0 },
  { "type": "RESPONSE_TIME_LT", "expected": 3000 }
]
```

## 8. Request Assembly

Execution builds the final request in this order:

1. Load selected environment.
2. Load endpoint method/path.
3. Load test case headers, params, and body.
4. Merge global environment headers with case headers. Case headers override environment headers.
5. Replace variables in headers, path, query, and body using environment variables.
6. Send request to `environment.base_url + endpoint.path`.
7. Evaluate assertions.
8. Save result.

Sensitive header values such as `Authorization`, `Cookie`, and `Token` are masked in UI displays.

## 9. AI and Rule-Based Case Generation

The generation service returns case drafts with this shape:

```json
{
  "name": "Login succeeds with valid username and password",
  "caseType": "POSITIVE",
  "priority": "P0",
  "requestHeaders": {},
  "requestParams": {},
  "requestBody": {},
  "expectedStatus": 200,
  "assertRules": [],
  "description": "Validates the happy path."
}
```

Local rule fallback generates at least:

- Positive case with example or schema-derived values.
- Missing required field case.
- Type mismatch case for one typed field.
- Auth missing case when auth-like headers exist.
- Boundary case for numeric/string fields when available.

The UI must show generated drafts in an editable table before saving them.

## 10. Frontend Pages

### `/login`

Account/password login.

### `/`

Redirects to dashboard after login.

### `/dashboard`

Project count, interface count, case count, recent runs, and recent failure summary.

### `/projects`

Project list, create/edit/delete, enter project.

### `/projects/:projectId`

Project overview and navigation entry.

### `/projects/:projectId/environments`

Environment list and edit form.

### `/projects/:projectId/imports`

Swagger/OpenAPI file upload and URL import.

### `/projects/:projectId/endpoints`

Module tree, filters, and endpoint table.

### `/projects/:projectId/endpoints/:apiId`

Interface detail with schema, cases, generation, execution records.

### `/projects/:projectId/cases`

Cross-interface case table with filters.

### `/projects/:projectId/runs`

Execution run history.

### `/projects/:projectId/runs/:runId`

Run report with result list and failure detail.

### `/projects/:projectId/reports`

Project-level report overview.

## 11. UI Principles

- Use a compact admin layout: top bar, project switch context, left navigation, dense table-first content.
- Prefer Ant Design tables, drawers, modals, tabs, segmented controls, and forms.
- Keep the first screen inside the app, not a marketing landing page.
- Use clear execution states: pending, running, passed, failed, error.
- Avoid hiding failure details. A failed result should show assertion failure reason, request data, response body, and response time.

## 12. Error Handling

Backend returns a consistent response shape:

```json
{
  "code": 0,
  "message": "success",
  "data": {}
}
```

Errors use non-zero codes and specific messages.

Key error cases:

- Invalid login credentials.
- JWT missing or expired.
- Project not found or not owned by current user.
- Invalid OpenAPI document.
- Remote Swagger URL unreachable.
- Environment base URL missing.
- Case request data invalid.
- Request timeout.
- Assertion failed.
- AI provider unavailable, with rule fallback result returned when possible.

## 13. Testing Strategy

Backend:

- Unit tests for OpenAPI import normalization.
- Unit tests for rule-based case generation.
- Unit tests for variable replacement.
- Unit tests for assertion evaluation.
- Integration tests for auth, project, environment, case, and execution APIs.

Frontend:

- Component tests for key forms where practical.
- Route smoke tests for login, project list, endpoint list, case table, and run report.
- Manual browser verification for the main MVP flow.

MVP acceptance flow:

1. Register or seed a user.
2. Log in.
3. Create a project.
4. Create a test environment.
5. Import a Swagger/OpenAPI document.
6. Open one endpoint.
7. Generate case drafts through rule fallback or AI.
8. Save generated cases.
9. Execute one case.
10. Execute all enabled cases under one endpoint.
11. Open the generated run report and inspect pass/fail details.

## 14. Development Order

1. Create monorepo structure with `backend/` and `frontend/`.
2. Build backend foundation: database, common response, exception handling, JWT security.
3. Build frontend foundation: Vite React, Ant Design layout, router, API client, auth state.
4. Implement auth and login UI.
5. Implement project management.
6. Implement environment management.
7. Implement OpenAPI import and endpoint browsing.
8. Implement test case CRUD.
9. Implement rule-based case generation and AI provider interface.
10. Implement single case and single endpoint execution.
11. Implement run history and report pages.
12. Polish the MVP flow and write README startup instructions.

## 15. Approval Status

This design was confirmed by the user on 2026-05-11 for MVP option A:

- Backend: Spring Boot.
- Frontend: React.
- Database: MySQL 8.
- ORM: MyBatis-Plus.
- AI generation: configurable AI client with local rule-template fallback.
