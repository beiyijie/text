# Endpoint Performance Test Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build first-version endpoint performance testing for existing APIs.

**Architecture:** Add a Spring Boot `performance` module with synchronous single-node load execution, aggregate metrics persistence, and a React modal plus records tab on endpoint detail pages.

**Tech Stack:** Spring Boot, MyBatis-Plus, MySQL, RestClient, React, Ant Design, React Query.

---

### Task 1: Database And Backend Model

**Files:**
- Modify: `backend/src/main/resources/db/schema.sql`
- Create: `backend/src/main/resources/db/migrations/20260511_add_performance_test.sql`
- Create: `backend/src/main/java/com/apitestforge/modules/performance/PerformanceTest.java`
- Create: `backend/src/main/java/com/apitestforge/modules/performance/PerformanceTestError.java`
- Create: `backend/src/main/java/com/apitestforge/modules/performance/PerformanceTestMapper.java`
- Create: `backend/src/main/java/com/apitestforge/modules/performance/PerformanceTestErrorMapper.java`

- [ ] Add tables for `performance_test` and `performance_test_error`.
- [ ] Add entity and mapper classes matching existing MyBatis-Plus style.
- [ ] Run backend compilation through Maven test.

### Task 2: Backend Execution Service

**Files:**
- Create: `backend/src/main/java/com/apitestforge/modules/performance/PerformanceTestRequest.java`
- Create: `backend/src/main/java/com/apitestforge/modules/performance/PerformanceTestResponse.java`
- Create: `backend/src/main/java/com/apitestforge/modules/performance/PerformanceSample.java`
- Create: `backend/src/main/java/com/apitestforge/modules/performance/PerformanceMetrics.java`
- Create: `backend/src/main/java/com/apitestforge/modules/performance/PerformanceTestService.java`
- Create: `backend/src/main/java/com/apitestforge/modules/performance/PerformanceTestController.java`
- Test: `backend/src/test/java/com/apitestforge/modules/performance/PerformanceMetricsTest.java`

- [ ] Write metrics test for total, success, failed, min, max, average, P95 and QPS.
- [ ] Implement metrics calculator.
- [ ] Implement service validation, request assembly and thread-pool execution.
- [ ] Implement controller endpoints.
- [ ] Run backend tests.

### Task 3: Frontend API And UI

**Files:**
- Create: `frontend/src/api/performance.ts`
- Create: `frontend/src/pages/endpoints/components/PerformanceTestModal.tsx`
- Modify: `frontend/src/pages/endpoints/EndpointDetailPage.tsx`

- [ ] Add performance API client types and methods.
- [ ] Add configuration modal with environment, case, concurrency and duration fields.
- [ ] Add endpoint detail button and performance records tab.
- [ ] Run TypeScript and Vite build.

### Task 4: Integration Verification

**Files:**
- Modify if needed: touched backend/frontend files only.

- [ ] Run full backend tests.
- [ ] Run frontend build.
- [ ] Restart backend if code changed while server is running.
- [ ] Commit the completed feature.

## Self-Review

The plan covers backend persistence, synchronous load execution, frontend launch UI, records display, validation, and verification. Scope is limited to single-node endpoint pressure testing and intentionally excludes distributed execution, live charts, and imported JMeter/k6 scripts.
