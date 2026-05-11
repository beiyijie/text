# ApiTestForge MVP Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the ApiTestForge MVP loop: login, project, environment, OpenAPI import, interface browsing, case generation/management, case execution, and reports.

**Architecture:** A monorepo with `backend/` for Spring Boot 3 REST APIs and `frontend/` for a React TypeScript Ant Design console. MySQL stores all project assets and execution history; the backend owns import parsing, case generation, request execution, and report aggregation.

**Tech Stack:** Java 17, Spring Boot 3, Spring Security, JWT, MySQL 8, MyBatis-Plus, Maven, React, TypeScript, Vite, Ant Design, React Query, Axios.

---

## File Structure

Create:

- `backend/pom.xml` - Maven project definition and dependencies.
- `backend/src/main/java/com/apitestforge/ApiTestForgeApplication.java` - backend entry point.
- `backend/src/main/resources/application.yml` - local backend configuration.
- `backend/src/main/resources/db/schema.sql` - MySQL schema.
- `backend/src/main/resources/db/seed.sql` - seed user and demo data.
- `backend/src/main/java/com/apitestforge/common/*` - common response, errors, pagination.
- `backend/src/main/java/com/apitestforge/security/*` - JWT and Spring Security configuration.
- `backend/src/main/java/com/apitestforge/modules/**` - auth, project, environment, import, endpoint, testcase, generation, execution, report modules.
- `backend/src/test/java/com/apitestforge/**` - backend unit and API tests.
- `frontend/package.json` - frontend scripts and dependencies.
- `frontend/vite.config.ts` - Vite configuration.
- `frontend/src/main.tsx` - React entry.
- `frontend/src/App.tsx` - routes and providers.
- `frontend/src/api/**` - Axios client and typed API functions.
- `frontend/src/components/**` - reusable layout, forms, status tags, JSON viewers.
- `frontend/src/pages/**` - login, dashboard, project, environment, import, endpoint, case, run, report pages.
- `frontend/src/styles/global.css` - global layout polish.
- `README.md` - local startup and MVP demo flow.

Modify:

- `.gitignore` - add generated backend/frontend outputs as needed.

---

## Task 1: Monorepo Foundation

**Files:**

- Create: `README.md`
- Create: `backend/pom.xml`
- Create: `backend/src/main/java/com/apitestforge/ApiTestForgeApplication.java`
- Create: `backend/src/main/resources/application.yml`
- Create: `frontend/package.json`
- Create: `frontend/index.html`
- Create: `frontend/vite.config.ts`
- Create: `frontend/tsconfig.json`
- Create: `frontend/src/main.tsx`
- Create: `frontend/src/App.tsx`

- [ ] **Step 1: Create backend Maven project**

Create `backend/pom.xml`:

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.3.5</version>
        <relativePath/>
    </parent>
    <groupId>com.apitestforge</groupId>
    <artifactId>apitestforge-backend</artifactId>
    <version>0.1.0</version>
    <name>ApiTestForge Backend</name>
    <properties>
        <java.version>17</java.version>
        <mybatis-plus.version>3.5.7</mybatis-plus.version>
        <jjwt.version>0.12.6</jjwt.version>
        <knife4j.version>4.5.0</knife4j.version>
        <swagger-parser.version>2.1.22</swagger-parser.version>
    </properties>
    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-security</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>
        <dependency>
            <groupId>com.baomidou</groupId>
            <artifactId>mybatis-plus-spring-boot3-starter</artifactId>
            <version>${mybatis-plus.version}</version>
        </dependency>
        <dependency>
            <groupId>com.mysql</groupId>
            <artifactId>mysql-connector-j</artifactId>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-api</artifactId>
            <version>${jjwt.version}</version>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-impl</artifactId>
            <version>${jjwt.version}</version>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-jackson</artifactId>
            <version>${jjwt.version}</version>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>com.github.xiaoymin</groupId>
            <artifactId>knife4j-openapi3-jakarta-spring-boot-starter</artifactId>
            <version>${knife4j.version}</version>
        </dependency>
        <dependency>
            <groupId>io.swagger.parser.v3</groupId>
            <artifactId>swagger-parser</artifactId>
            <version>${swagger-parser.version}</version>
        </dependency>
        <dependency>
            <groupId>com.jayway.jsonpath</groupId>
            <artifactId>json-path</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>
        <dependency>
            <groupId>org.springframework.security</groupId>
            <artifactId>spring-security-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 2: Create backend entry point**

Create `backend/src/main/java/com/apitestforge/ApiTestForgeApplication.java`:

```java
package com.apitestforge;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ApiTestForgeApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApiTestForgeApplication.class, args);
    }
}
```

- [ ] **Step 3: Create backend configuration**

Create `backend/src/main/resources/application.yml`:

```yaml
server:
  port: 8080

spring:
  application:
    name: apitestforge
  datasource:
    url: jdbc:mysql://localhost:3306/apitestforge?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
    username: CHANGE_ME
    password: CHANGE_ME
    driver-class-name: com.mysql.cj.jdbc.Driver
  servlet:
    multipart:
      max-file-size: 10MB
      max-request-size: 10MB

mybatis-plus:
  configuration:
    map-underscore-to-camel-case: true
  global-config:
    db-config:
      id-type: auto

apitestforge:
  jwt:
    secret: "change-this-local-development-secret-change-this"
    ttl-minutes: 1440
  ai:
    enabled: false
    endpoint: ""
    api-key: ""
```

- [ ] **Step 4: Create frontend package**

Create `frontend/package.json`:

```json
{
  "name": "apitestforge-frontend",
  "version": "0.1.0",
  "private": true,
  "type": "module",
  "scripts": {
    "dev": "vite --host 127.0.0.1 --port 5173",
    "build": "tsc -b && vite build",
    "lint": "eslint .",
    "preview": "vite preview --host 127.0.0.1 --port 4173"
  },
  "dependencies": {
    "@ant-design/icons": "^5.5.1",
    "@tanstack/react-query": "^5.59.16",
    "antd": "^5.21.6",
    "axios": "^1.7.7",
    "dayjs": "^1.11.13",
    "react": "^18.3.1",
    "react-dom": "^18.3.1",
    "react-router-dom": "^6.27.0"
  },
  "devDependencies": {
    "@types/react": "^18.3.11",
    "@types/react-dom": "^18.3.1",
    "@vitejs/plugin-react": "^4.3.3",
    "typescript": "^5.6.3",
    "vite": "^5.4.10"
  }
}
```

- [ ] **Step 5: Create frontend shell**

Create `frontend/src/main.tsx`:

```tsx
import React from 'react';
import ReactDOM from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import App from './App';
import './styles/global.css';

const queryClient = new QueryClient();

ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <App />
      </BrowserRouter>
    </QueryClientProvider>
  </React.StrictMode>
);
```

Create `frontend/src/App.tsx`:

```tsx
import { Navigate, Route, Routes } from 'react-router-dom';

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Navigate to="/login" replace />} />
      <Route path="/login" element={<div>ApiTestForge Login</div>} />
    </Routes>
  );
}
```

- [ ] **Step 6: Verify foundation**

Run:

```bash
cd backend
mvn test
cd ../frontend
npm install
npm run build
```

Expected: backend tests pass; frontend build completes.

- [ ] **Step 7: Commit**

```bash
git add README.md backend frontend
git commit -m "chore: scaffold apitestforge monorepo"
```

---

## Task 2: Database Schema and Common Backend Layer

**Files:**

- Create: `backend/src/main/resources/db/schema.sql`
- Create: `backend/src/main/resources/db/seed.sql`
- Create: `backend/src/main/java/com/apitestforge/common/ApiResponse.java`
- Create: `backend/src/main/java/com/apitestforge/common/BusinessException.java`
- Create: `backend/src/main/java/com/apitestforge/common/GlobalExceptionHandler.java`
- Create: `backend/src/main/java/com/apitestforge/common/JsonUtils.java`

- [ ] **Step 1: Create schema**

Create `backend/src/main/resources/db/schema.sql` with tables from the design:

```sql
CREATE DATABASE IF NOT EXISTS apitestforge DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE apitestforge;

CREATE TABLE users (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(64) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  nickname VARCHAR(64) NOT NULL,
  email VARCHAR(128),
  status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE project (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(128) NOT NULL,
  description VARCHAR(512),
  owner_id BIGINT NOT NULL,
  status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_project_owner (owner_id)
);

CREATE TABLE environment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  project_id BIGINT NOT NULL,
  name VARCHAR(128) NOT NULL,
  base_url VARCHAR(512) NOT NULL,
  headers_json JSON,
  variables_json JSON,
  timeout_ms INT NOT NULL DEFAULT 5000,
  env_type VARCHAR(32) NOT NULL DEFAULT 'TEST',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_environment_project (project_id)
);

CREATE TABLE api_module (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  project_id BIGINT NOT NULL,
  name VARCHAR(128) NOT NULL,
  description VARCHAR(512),
  sort_order INT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_module_project (project_id)
);

CREATE TABLE api_doc (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  project_id BIGINT NOT NULL,
  name VARCHAR(128) NOT NULL,
  source_type VARCHAR(32) NOT NULL,
  source_url VARCHAR(512),
  content_json LONGTEXT NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_doc_project (project_id)
);

CREATE TABLE api_endpoint (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  project_id BIGINT NOT NULL,
  module_id BIGINT,
  name VARCHAR(256) NOT NULL,
  method VARCHAR(16) NOT NULL,
  path VARCHAR(512) NOT NULL,
  description TEXT,
  request_schema_json LONGTEXT,
  response_schema_json LONGTEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_endpoint_project (project_id),
  INDEX idx_endpoint_module (module_id),
  INDEX idx_endpoint_method_path (method, path)
);

CREATE TABLE test_case (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  api_id BIGINT NOT NULL,
  name VARCHAR(256) NOT NULL,
  case_type VARCHAR(32) NOT NULL,
  priority VARCHAR(16) NOT NULL DEFAULT 'P1',
  enabled TINYINT(1) NOT NULL DEFAULT 1,
  request_headers_json LONGTEXT,
  request_params_json LONGTEXT,
  request_body_json LONGTEXT,
  expected_status INT NOT NULL DEFAULT 200,
  assert_rules_json LONGTEXT,
  description VARCHAR(1024),
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_case_api (api_id)
);

CREATE TABLE test_run (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  project_id BIGINT NOT NULL,
  env_id BIGINT NOT NULL,
  run_type VARCHAR(32) NOT NULL,
  target_id BIGINT NOT NULL,
  status VARCHAR(32) NOT NULL,
  total INT NOT NULL DEFAULT 0,
  passed INT NOT NULL DEFAULT 0,
  failed INT NOT NULL DEFAULT 0,
  pass_rate DECIMAL(6,2) NOT NULL DEFAULT 0,
  started_at DATETIME,
  finished_at DATETIME,
  created_by BIGINT NOT NULL,
  INDEX idx_run_project (project_id),
  INDEX idx_run_env (env_id)
);

CREATE TABLE test_result (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  run_id BIGINT NOT NULL,
  case_id BIGINT NOT NULL,
  api_id BIGINT NOT NULL,
  request_url VARCHAR(1024) NOT NULL,
  request_method VARCHAR(16) NOT NULL,
  request_headers_json LONGTEXT,
  request_body LONGTEXT,
  response_status INT,
  response_body LONGTEXT,
  response_time_ms BIGINT NOT NULL DEFAULT 0,
  assert_result VARCHAR(32) NOT NULL,
  fail_reason VARCHAR(2048),
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_result_run (run_id),
  INDEX idx_result_case (case_id)
);
```

- [ ] **Step 2: Create common response**

Create `ApiResponse.java`:

```java
package com.apitestforge.common;

public record ApiResponse<T>(int code, String message, T data) {
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(0, "success", data);
    }

    public static ApiResponse<Void> ok() {
        return new ApiResponse<>(0, "success", null);
    }

    public static ApiResponse<Void> error(int code, String message) {
        return new ApiResponse<>(code, message, null);
    }
}
```

- [ ] **Step 3: Create business exception and global handler**

Create `BusinessException.java`:

```java
package com.apitestforge.common;

public class BusinessException extends RuntimeException {
    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
```

Create `GlobalExceptionHandler.java`:

```java
package com.apitestforge.common;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleBusiness(BusinessException ex) {
        return ApiResponse.error(ex.getCode(), ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + " " + error.getDefaultMessage())
                .orElse("Invalid request");
        return ApiResponse.error(400, message);
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiResponse<Void> handleUnexpected(Exception ex) {
        return ApiResponse.error(500, "Internal server error");
    }
}
```

- [ ] **Step 4: Verify common layer**

Run:

```bash
cd backend
mvn test
```

Expected: build passes.

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/resources/db backend/src/main/java/com/apitestforge/common
git commit -m "feat: add database schema and common api layer"
```

---

## Task 3: Authentication Backend

**Files:**

- Create: `backend/src/main/java/com/apitestforge/security/JwtProperties.java`
- Create: `backend/src/main/java/com/apitestforge/security/JwtService.java`
- Create: `backend/src/main/java/com/apitestforge/security/JwtAuthenticationFilter.java`
- Create: `backend/src/main/java/com/apitestforge/security/SecurityConfig.java`
- Create: `backend/src/main/java/com/apitestforge/modules/auth/**`
- Test: `backend/src/test/java/com/apitestforge/modules/auth/AuthControllerTest.java`

- [ ] **Step 1: Write failing auth API test**

Create `AuthControllerTest.java`:

```java
package com.apitestforge.modules.auth;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {
    private final MockMvc mockMvc;

    AuthControllerTest(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    @Test
    void loginRejectsInvalidCredentials() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"missing\",\"password\":\"bad\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(401));
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
cd backend
mvn -Dtest=AuthControllerTest test
```

Expected: FAIL because auth classes are not implemented.

- [ ] **Step 3: Implement JWT and auth controller**

Create entities, mapper, service, and controller:

```java
// backend/src/main/java/com/apitestforge/modules/auth/User.java
package com.apitestforge.modules.auth;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("users")
public class User {
    private Long id;
    private String username;
    private String passwordHash;
    private String nickname;
    private String email;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

```java
// backend/src/main/java/com/apitestforge/modules/auth/LoginRequest.java
package com.apitestforge.modules.auth;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank String username, @NotBlank String password) {
}
```

```java
// backend/src/main/java/com/apitestforge/modules/auth/LoginResponse.java
package com.apitestforge.modules.auth;

public record LoginResponse(String token, UserProfile user) {
}
```

```java
// backend/src/main/java/com/apitestforge/modules/auth/UserProfile.java
package com.apitestforge.modules.auth;

public record UserProfile(Long id, String username, String nickname, String email) {
    public static UserProfile from(User user) {
        return new UserProfile(user.getId(), user.getUsername(), user.getNickname(), user.getEmail());
    }
}
```

```java
// backend/src/main/java/com/apitestforge/modules/auth/UserMapper.java
package com.apitestforge.modules.auth;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
```

```java
// backend/src/main/java/com/apitestforge/modules/auth/AuthController.java
package com.apitestforge.modules.auth;

import com.apitestforge.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @GetMapping("/me")
    public ApiResponse<UserProfile> me() {
        return ApiResponse.ok(authService.currentUser());
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        return ApiResponse.ok();
    }
}
```

- [ ] **Step 4: Run auth tests**

Run:

```bash
cd backend
mvn -Dtest=AuthControllerTest test
```

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/java/com/apitestforge/security backend/src/main/java/com/apitestforge/modules/auth backend/src/test/java/com/apitestforge/modules/auth
git commit -m "feat: add jwt authentication"
```

---

## Task 4: Frontend Auth and App Layout

**Files:**

- Create: `frontend/src/api/http.ts`
- Create: `frontend/src/api/auth.ts`
- Create: `frontend/src/components/AppLayout.tsx`
- Create: `frontend/src/components/ProtectedRoute.tsx`
- Create: `frontend/src/pages/login/LoginPage.tsx`
- Modify: `frontend/src/App.tsx`
- Create: `frontend/src/styles/global.css`

- [ ] **Step 1: Create API client**

Create `frontend/src/api/http.ts`:

```tsx
import axios from 'axios';

export const http = axios.create({
  baseURL: '/api',
  timeout: 15000,
});

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('apitestforge.token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

http.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const message = error.response?.data?.message || error.message || 'Request failed';
    return Promise.reject(new Error(message));
  }
);
```

- [ ] **Step 2: Create login page**

Create `LoginPage.tsx`:

```tsx
import { Button, Card, Form, Input, Typography, message } from 'antd';
import { useNavigate } from 'react-router-dom';
import { login } from '../../api/auth';

export default function LoginPage() {
  const navigate = useNavigate();

  async function onFinish(values: { username: string; password: string }) {
    const result = await login(values);
    localStorage.setItem('apitestforge.token', result.token);
    message.success('登录成功');
    navigate('/dashboard');
  }

  return (
    <div className="login-page">
      <Card className="login-card">
        <Typography.Title level={3}>ApiTestForge</Typography.Title>
        <Form layout="vertical" onFinish={onFinish}>
          <Form.Item name="username" label="账号" rules={[{ required: true }]}>
            <Input autoComplete="username" />
          </Form.Item>
          <Form.Item name="password" label="密码" rules={[{ required: true }]}>
            <Input.Password autoComplete="current-password" />
          </Form.Item>
          <Button type="primary" htmlType="submit" block>
            登录
          </Button>
        </Form>
      </Card>
    </div>
  );
}
```

- [ ] **Step 3: Wire routes**

Update `App.tsx` with `/login`, `/dashboard`, and protected app routes.

- [ ] **Step 4: Verify frontend build**

Run:

```bash
cd frontend
npm run build
```

Expected: build passes.

- [ ] **Step 5: Commit**

```bash
git add frontend/src
git commit -m "feat: add frontend auth shell"
```

---

## Task 5: Project and Environment Modules

**Files:**

- Create: `backend/src/main/java/com/apitestforge/modules/project/**`
- Create: `backend/src/main/java/com/apitestforge/modules/environment/**`
- Create: `frontend/src/api/projects.ts`
- Create: `frontend/src/api/environments.ts`
- Create: `frontend/src/pages/projects/ProjectListPage.tsx`
- Create: `frontend/src/pages/projects/ProjectDetailPage.tsx`
- Create: `frontend/src/pages/environments/EnvironmentPage.tsx`

- [ ] **Step 1: Write backend API tests**

Create tests that verify:

```java
// Project API acceptance cases
// 1. authenticated user can create project
// 2. authenticated user can list own projects
// 3. unauthenticated request is rejected
// 4. environment can be created under owned project
```

- [ ] **Step 2: Implement project backend**

Implement:

- `Project` entity mapped to `project`.
- `ProjectMapper`.
- `ProjectCreateRequest`, `ProjectUpdateRequest`, `ProjectResponse`, `ProjectOverviewResponse`.
- `ProjectService` with owner filtering.
- `ProjectController`.

The service must always filter by current user owner ID for MVP.

- [ ] **Step 3: Implement environment backend**

Implement:

- `Environment` entity mapped to `environment`.
- `EnvironmentMapper`.
- `EnvironmentRequest`, `EnvironmentResponse`.
- `EnvironmentService`.
- `EnvironmentController`.

Validate:

- `baseUrl` is required.
- `timeoutMs` defaults to `5000`.
- headers and variables are valid JSON object maps.

- [ ] **Step 4: Build frontend project pages**

Create:

- project table with create/edit/delete modal.
- project detail page with overview cards.
- environment table and drawer form.

- [ ] **Step 5: Verify**

Run:

```bash
cd backend
mvn test
cd ../frontend
npm run build
```

Expected: all pass.

- [ ] **Step 6: Commit**

```bash
git add backend/src/main/java/com/apitestforge/modules/project backend/src/main/java/com/apitestforge/modules/environment frontend/src
git commit -m "feat: add project and environment management"
```

---

## Task 6: OpenAPI Import and Endpoint Browsing

**Files:**

- Create: `backend/src/main/java/com/apitestforge/modules/importer/**`
- Create: `backend/src/main/java/com/apitestforge/modules/endpoint/**`
- Test: `backend/src/test/java/com/apitestforge/modules/importer/OpenApiImportServiceTest.java`
- Create: `frontend/src/api/imports.ts`
- Create: `frontend/src/api/endpoints.ts`
- Create: `frontend/src/pages/imports/ImportPage.tsx`
- Create: `frontend/src/pages/endpoints/EndpointListPage.tsx`
- Create: `frontend/src/pages/endpoints/EndpointDetailPage.tsx`

- [ ] **Step 1: Write import normalization test**

Use a minimal OpenAPI JSON string:

```json
{
  "openapi": "3.0.1",
  "info": { "title": "Demo", "version": "1.0" },
  "paths": {
    "/api/users": {
      "get": {
        "tags": ["User"],
        "summary": "List users",
        "responses": { "200": { "description": "ok" } }
      }
    }
  }
}
```

Expected:

- one module named `User`.
- one endpoint with method `GET`, path `/api/users`, name `List users`.

- [ ] **Step 2: Implement importer service**

Implement:

- file upload import.
- URL import with optional headers.
- OpenAPI parser call.
- module upsert by project and tag name.
- endpoint creation from paths and operations.
- raw document saved to `api_doc`.

- [ ] **Step 3: Implement endpoint APIs**

Implement:

- module list and CRUD.
- endpoint list filters by keyword, method, module.
- endpoint detail response includes schema JSON and recent execution summary.

- [ ] **Step 4: Build frontend import and endpoint pages**

Import page:

- tabs for file import and URL import.
- import result summary.

Endpoint list:

- left module tree.
- method colored tags.
- search by path/name.
- click row to detail.

Endpoint detail:

- tabs for overview, schema, cases, execution records.

- [ ] **Step 5: Verify**

Run backend import tests and frontend build:

```bash
cd backend
mvn -Dtest=OpenApiImportServiceTest test
cd ../frontend
npm run build
```

Expected: tests and build pass.

- [ ] **Step 6: Commit**

```bash
git add backend/src/main/java/com/apitestforge/modules/importer backend/src/main/java/com/apitestforge/modules/endpoint backend/src/test/java/com/apitestforge/modules/importer frontend/src
git commit -m "feat: import openapi docs and browse endpoints"
```

---

## Task 7: Test Case CRUD

**Files:**

- Create: `backend/src/main/java/com/apitestforge/modules/testcase/**`
- Test: `backend/src/test/java/com/apitestforge/modules/testcase/TestCaseControllerTest.java`
- Create: `frontend/src/api/testCases.ts`
- Create: `frontend/src/pages/cases/CaseListPage.tsx`
- Create: `frontend/src/pages/endpoints/components/EndpointCasesTab.tsx`

- [ ] **Step 1: Write test case API tests**

Cover:

- create case under endpoint.
- list cases under endpoint.
- update assertion rules.
- copy case.
- enable/disable case.
- delete case.

- [ ] **Step 2: Implement backend testcase module**

Implement:

- `TestCase` entity.
- mapper.
- request/response records.
- service with endpoint ownership validation.
- controller endpoints from the design.

Validation:

- `name` required.
- `caseType` one of `POSITIVE`, `NEGATIVE`, `BOUNDARY`, `AUTH`, `SECURITY`.
- `priority` one of `P0`, `P1`, `P2`.
- `expectedStatus` between `100` and `599`.
- assertion rules must be valid JSON array.

- [ ] **Step 3: Build frontend case UI**

Implement:

- endpoint cases tab table.
- create/edit drawer.
- copy, enable/disable, delete actions.
- JSON editor text areas for headers, params, body, assertions.

- [ ] **Step 4: Verify**

Run:

```bash
cd backend
mvn -Dtest=TestCaseControllerTest test
cd ../frontend
npm run build
```

Expected: tests and build pass.

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/java/com/apitestforge/modules/testcase backend/src/test/java/com/apitestforge/modules/testcase frontend/src
git commit -m "feat: manage reusable test cases"
```

---

## Task 8: Rule-Based and AI-Ready Case Generation

**Files:**

- Create: `backend/src/main/java/com/apitestforge/modules/generation/**`
- Test: `backend/src/test/java/com/apitestforge/modules/generation/RuleCaseGeneratorTest.java`
- Create: `frontend/src/api/generation.ts`
- Create: `frontend/src/pages/endpoints/components/CaseGenerationModal.tsx`

- [ ] **Step 1: Write rule generator tests**

Cover:

```java
// Given an endpoint with required username/password fields
// generator returns:
// - a POSITIVE case
// - a missing required field case
// - a type mismatch case
// - an auth missing case when Authorization appears in headers
```

- [ ] **Step 2: Implement generator interfaces**

Create:

- `CaseDraft`.
- `CaseGenerationRequest`.
- `CaseGenerationResponse`.
- `CaseGenerator` interface.
- `RuleBasedCaseGenerator`.
- `AiCaseGenerator` stub that returns empty when disabled.
- `CaseGenerationService` that tries AI then falls back to rules.

- [ ] **Step 3: Implement generation APIs**

Endpoints:

- `POST /api/endpoints/{apiId}/case-generations` returns drafts.
- `POST /api/endpoints/{apiId}/case-generations/save` saves selected drafts as test cases.

- [ ] **Step 4: Build frontend generation modal**

UI behavior:

- "生成用例" button on endpoint detail.
- modal table with editable name, type, priority, expected status, request data, assertions.
- save selected drafts.

- [ ] **Step 5: Verify**

Run:

```bash
cd backend
mvn -Dtest=RuleCaseGeneratorTest test
cd ../frontend
npm run build
```

Expected: tests and build pass.

- [ ] **Step 6: Commit**

```bash
git add backend/src/main/java/com/apitestforge/modules/generation backend/src/test/java/com/apitestforge/modules/generation frontend/src
git commit -m "feat: generate test case drafts with rule fallback"
```

---

## Task 9: Execution Engine

**Files:**

- Create: `backend/src/main/java/com/apitestforge/modules/execution/**`
- Test: `backend/src/test/java/com/apitestforge/modules/execution/AssertionEvaluatorTest.java`
- Test: `backend/src/test/java/com/apitestforge/modules/execution/VariableResolverTest.java`
- Create: `frontend/src/api/execution.ts`
- Modify: `frontend/src/pages/endpoints/components/EndpointCasesTab.tsx`

- [ ] **Step 1: Write variable resolver tests**

Test:

```java
// input: "/users/{{userId}}" with variables {"userId": "42"}
// output: "/users/42"
// input: header "Bearer {{token}}" with variables {"token":"abc"}
// output: "Bearer abc"
```

- [ ] **Step 2: Write assertion evaluator tests**

Test:

```java
// STATUS_EQUALS passes for expected 200 and actual 200
// JSON_PATH_EXISTS passes for "$.data.id"
// JSON_PATH_EQUALS passes for "$.code" expected 0
// RESPONSE_TIME_LT fails when response time is above threshold
```

- [ ] **Step 3: Implement execution backend**

Implement:

- `VariableResolver`.
- `AssertionEvaluator`.
- `HttpExecutionClient` using Spring `RestClient`.
- `ExecutionService`.
- `ExecutionController`.
- `TestRun` and `TestResult` entities and mappers.

Execution behavior:

- Create run with status `RUNNING`.
- Execute one or many enabled cases.
- Record request URL, method, headers, body, response status/body/time.
- Mark result `PASSED` or `FAILED`.
- Update run totals and status `FINISHED`.

- [ ] **Step 4: Add frontend execution actions**

Add:

- execute one case button.
- execute all enabled cases under endpoint button.
- environment selector before execution.
- result notification linking to run report.

- [ ] **Step 5: Verify**

Run:

```bash
cd backend
mvn -Dtest=AssertionEvaluatorTest,VariableResolverTest test
cd ../frontend
npm run build
```

Expected: tests and build pass.

- [ ] **Step 6: Commit**

```bash
git add backend/src/main/java/com/apitestforge/modules/execution backend/src/test/java/com/apitestforge/modules/execution frontend/src
git commit -m "feat: execute saved interface test cases"
```

---

## Task 10: Run History and Reports

**Files:**

- Create: `backend/src/main/java/com/apitestforge/modules/report/**`
- Test: `backend/src/test/java/com/apitestforge/modules/report/ReportServiceTest.java`
- Create: `frontend/src/api/reports.ts`
- Create: `frontend/src/pages/runs/RunListPage.tsx`
- Create: `frontend/src/pages/runs/RunReportPage.tsx`
- Create: `frontend/src/pages/reports/ProjectReportPage.tsx`
- Create: `frontend/src/components/StatusTag.tsx`
- Create: `frontend/src/components/JsonViewer.tsx`

- [ ] **Step 1: Write report aggregation test**

Given one run with two passed and one failed result, report returns:

- total `3`.
- passed `2`.
- failed `1`.
- pass rate `66.67`.
- failure list contains the failed case.

- [ ] **Step 2: Implement report backend**

Implement:

- run list endpoint.
- run detail endpoint.
- run report aggregation.
- project overview aggregation.
- sensitive header masking before returning request details.

- [ ] **Step 3: Build report pages**

Run list:

- table of runs with status, type, totals, pass rate, start/end time.

Run report:

- summary cards.
- result table.
- drawer for request/response/failure details.

Project report:

- recent pass rate.
- recent failures.
- slowest interfaces.

- [ ] **Step 4: Verify**

Run:

```bash
cd backend
mvn -Dtest=ReportServiceTest test
cd ../frontend
npm run build
```

Expected: tests and build pass.

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/java/com/apitestforge/modules/report backend/src/test/java/com/apitestforge/modules/report frontend/src
git commit -m "feat: add execution reports"
```

---

## Task 11: End-to-End MVP Polish

**Files:**

- Modify: `README.md`
- Modify: `frontend/src/App.tsx`
- Modify: `frontend/src/components/AppLayout.tsx`
- Modify: `backend/src/main/resources/db/seed.sql`
- Create: `docs/mvp-demo-flow.md`

- [ ] **Step 1: Create seed data**

Seed:

- admin user: `admin / admin123`.
- demo project.
- demo test environment.

Use BCrypt hash for the password, not plain text.

- [ ] **Step 2: Finish navigation**

Ensure app navigation includes:

- Dashboard.
- Projects.
- Environments.
- Imports.
- Endpoints.
- Cases.
- Runs.
- Reports.

- [ ] **Step 3: Write README startup**

Document:

```bash
mysql -uroot -proot < backend/src/main/resources/db/schema.sql
mysql -uroot -proot < backend/src/main/resources/db/seed.sql
cd backend && mvn spring-boot:run
cd frontend && npm install && npm run dev
```

Document default login:

```text
username: admin
password: admin123
```

- [ ] **Step 4: Write demo flow**

Create `docs/mvp-demo-flow.md` with:

1. Login.
2. Create or open demo project.
3. Create environment.
4. Import OpenAPI file or URL.
5. Open endpoint.
6. Generate cases.
7. Save cases.
8. Execute one case.
9. Execute endpoint.
10. View report.

- [ ] **Step 5: Full verification**

Run:

```bash
cd backend
mvn test
cd ../frontend
npm run build
```

Expected: all tests pass and frontend builds.

- [ ] **Step 6: Manual browser verification**

Start services:

```bash
cd backend
mvn spring-boot:run
cd frontend
npm run dev
```

Open `http://localhost:5173` and complete the MVP acceptance flow from the design.

- [ ] **Step 7: Commit**

```bash
git add README.md docs backend frontend
git commit -m "docs: add mvp startup and demo flow"
```

---

## Self-Review

Spec coverage:

- Login/authentication is covered by Tasks 3 and 4.
- Project management is covered by Task 5.
- Environment management is covered by Task 5.
- Swagger/OpenAPI import is covered by Task 6.
- Module/interface browsing is covered by Task 6.
- Test case CRUD is covered by Task 7.
- AI-ready/rule fallback case generation is covered by Task 8.
- Single case and single endpoint execution are covered by Task 9.
- Execution records and reports are covered by Task 10.
- README and demo flow are covered by Task 11.

No implementation task includes end-to-end flow orchestration, pressure testing, fine-grained permissions, audit logging, scheduled execution, or export polish because those are explicitly outside MVP scope.
