# ApiTestForge 接口测试平台

[![Java](https://img.shields.io/badge/Java-17-orange)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.5-brightgreen)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-18-blue)](https://react.dev)
[![TypeScript](https://img.shields.io/badge/TypeScript-5-blue)](https://www.typescriptlang.org/)
[![Python](https://img.shields.io/badge/Python-3.11-blue)](https://www.python.org/)
[![FastAPI](https://img.shields.io/badge/FastAPI-0.100+-green)](https://fastapi.tiangolo.com/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-blue)](https://www.mysql.com/)
[![License](https://img.shields.io/badge/License-MIT-yellow)](LICENSE)

---

**ApiTestForge** 是一个面向接口测试场景的全栈平台，覆盖接口导入、用例管理、AI 智能生成、批量执行、压测与报告分析的全流程。同时集成 AI Agent 服务，支持基于 DeepAgents / LangChain 的多 Agent 测试工作流，实现测试用例与测试数据的自动生成、智能审核与执行分析。

---

## 目录

- [架构概览](#架构概览)
- [核心功能](#核心功能)
- [技术栈](#技术栈)
- [项目结构](#项目结构)
- [快速开始](#快速开始)
- [配置说明](#配置说明)
- [API 概览](#api-概览)
- [AI Agent 系统](#ai-agent-系统)
- [开发指南](#开发指南)
- [常见问题](#常见问题)
- [后续规划](#后续规划)

---

## 架构概览

```text
┌─────────────────────────────────────────────────────────────────────┐
│                        Frontend (React + Ant Design)                │
│  项目管理 │ 接口管理 │ 用例管理 │ 执行报告 │ AI 配置 │ 压测入口     │
└──────────────────────────┬──────────────────────────────────────────┘
                           │ HTTP / REST
              ┌────────────┴────────────┐
              ▼                         ▼
┌─────────────────────────┐  ┌─────────────────────────┐
│   Backend (Java)        │  │  AI Service (Python)    │
│   Spring Boot 3.3.5     │  │  FastAPI + DeepAgents   │
│                         │  │                         │
│  ├─ JWT 认证            │  │  ├─ 测试用例自动生成    │
│  ├─ OpenAPI 导入        │  │  ├─ 测试数据生成       │
│  ├─ 接口执行引擎        │  │  ├─ AI 审核与重试循环  │
│  ├─ 压测引擎            │  │  ├─ 智能工作流编排     │
│  ├─ 报告统计            │  │  ├─ 测试执行分析       │
│  └─ MyBatis-Plus ORM    │  │  └─ 综合报告生成       │
└───────────┬─────────────┘  └──────────┬──────────────┘
            │                            │
            └──────────┬─────────────────┘
                       ▼
              ┌─────────────────┐
              │    MySQL 8.0    │
              └─────────────────┘
```

### 模块关系

- **backend/** — Java Spring Boot 后端，提供核心业务 REST API
- **frontend/** — React + TypeScript 前端，负责 UI 交互
- **ai-service/** — Python FastAPI 微服务，提供 AI 驱动的测试智能能力

---

## 核心功能

| 模块 | 功能 |
|------|------|
| 用户登录 | JWT 登录认证、当前用户信息获取 |
| 项目管理 | 项目创建、编辑、项目概览仪表盘 |
| 环境管理 | 多环境 Base URL、请求头、变量、超时时间配置 |
| 接口导入 | 支持 Swagger 2.0 / OpenAPI 3.0 文档一键导入 |
| 接口管理 | 按项目、模块、方法、路径查看与管理接口 |
| 测试用例 | 用例新增、编辑、复制、启停、删除 |
| AI 生成用例 | 对接 Anthropic / OpenAI 兼容 API，基于接口 Schema 智能生成用例草稿 |
| AI 生成测试数据 | 为测试用例自动生成多组测试数据（含预期输出） |
| AI 审核与重试 | 生成式审核机制，对不合格结果自动重试改进 |
| 智能测试工作流 | 一键触发"生成用例 → 生成数据 → 执行 → 分析 → 报告"全流程 |
| 接口执行 | 单用例执行、单接口批量执行、模块/项目批量执行 |
| 测试报告 | 执行历史、通过率、失败原因、请求响应明细 |
| AI 分析报告 | 对执行结果进行 AI 分析，提供质量评分和改进建议 |
| 接口压测 | 对已有接口直接发起压测，统计 QPS、P95、平均耗时、错误摘要 |
| 批量并发 | 多接口同时生成用例或执行测试，并发控制 |

---

## 技术栈

### 后端 (backend)

| 技术 | 版本 |
|------|------|
| Java | 17 |
| Spring Boot | 3.3.5 |
| Spring Security | 6.x |
| MyBatis-Plus | 3.5.7 |
| MySQL Connector | 8.x |
| JJWT (JWT 库) | 0.12.6 |
| Knife4j (API 文档) | 4.5.0 |
| Swagger Parser | 2.1.22 |
| JsonPath | 2.x |
| Lombok | 最新 |

### 前端 (frontend)

| 技术 | 版本 |
|------|------|
| React | 18.3.1 |
| TypeScript | 5.6.3 |
| Vite | 5.4.10 |
| Ant Design | 5.21.6 |
| React Router | 6.27.0 |
| TanStack React Query | 5.59.16 |
| Axios | 1.7.7 |
| React Flow | 12.x |

### AI 服务 (ai-service)

| 技术 | 版本 |
|------|------|
| Python | 3.11+ |
| FastAPI | 0.100+ |
| DeepAgents | 0.6.0+ |
| LangChain | 1.3.0+ |
| LangChain-Anthropic | 1.4.0+ |
| LangChain-OpenAI | 1.0.0+ |
| LangGraph | 1.2.0+ |
| SQLAlchemy | 2.0+ |
| PyMySQL | 1.1.0+ |
| Pydantic | 2.0+ |

---

## 项目结构

```text
ApiTestForge
├── backend                            # Java Spring Boot 后端
│   ├── src/main/java/com/apitestforge
│   │   ├── ApiTestForgeApplication.java
│   │   ├── common/                    # 通用响应、异常、JSON 工具
│   │   ├── modules/
│   │   │   ├── ai/                    # AI 配置管理
│   │   │   ├── aiagent/               # AI Agent 任务管理
│   │   │   ├── auth/                  # JWT 登录认证
│   │   │   ├── endpoint/              # 接口与模块管理
│   │   │   ├── environment/           # 环境管理
│   │   │   ├── execution/             # 接口执行引擎
│   │   │   ├── generation/            # 测试用例生成
│   │   │   ├── importer/              # OpenAPI/Swagger 导入
│   │   │   ├── performance/           # 接口压测
│   │   │   ├── project/               # 项目管理
│   │   │   ├── report/                # 测试报告
│   │   │   ├── testcase/              # 测试用例
│   │   │   └── workflow/              # 智能测试工作流
│   │   └── security/                  # JWT 安全配置
│   └── src/main/resources/
│       ├── application.yml            # 后端配置
│       └── db/
│           ├── schema.sql             # 数据库建表脚本
│           ├── seed.sql               # 初始数据
│           └── migrations/            # 数据库迁移脚本
│
├── frontend                           # React 前端
│   └── src/
│       ├── api/                       # 前端接口请求封装
│       ├── components/                # 公共组件
│       ├── pages/                     # 页面组件
│       └── router/                    # 路由入口
│
├── ai-service                         # Python AI 微服务
│   ├── agents/
│   │   ├── testing_agent.py           # 测试 Agent 定义与 Prompt
│   │   ├── reviewer_agent.py          # 审核 Agent 定义与 Prompt
│   │   ├── executor_agent.py          # 执行 Agent 定义
│   │   └── deepseek_model.py          # DeepSeek 模型适配
│   ├── database/
│   │   ├── connection.py              # 数据库连接管理
│   │   ├── repositories.py            # 数据仓库层
│   │   └── migrate_reviewer_config.py # 数据库迁移
│   ├── models/
│   │   └── schemas.py                 # Pydantic 数据模型
│   ├── routers/
│   │   └── ai.py                      # AI API 路由（含业务逻辑）
│   ├── main.py                        # 应用入口
│   ├── config.py                      # 环境配置加载
│   ├── .env                           # 环境变量（勿提交）
│   ├── .env.example                   # 环境变量模板
│   └── requirements.txt               # Python 依赖
│
├── docs/                              # 文档
│   └── 开发困难记录.md                # 开发过程记录
│
├── README.md                          # 本文件
└── config.template.yml                # 配置模板
```

---

## 快速开始

### 前置依赖

- JDK 17+
- Maven 3.8+
- Node.js 18+
- Python 3.11+
- MySQL 8.0+
- （可选）Anthropic 或 OpenAI API Key（用于 AI 功能）

### 1. 初始化数据库

```bash
# 创建数据库
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS apitestforge DEFAULT CHARSET utf8mb4;"

# 导入表结构
mysql -u root -p apitestforge < backend/src/main/resources/db/schema.sql

# 导入初始数据
mysql -u root -p apitestforge < backend/src/main/resources/db/seed.sql

# 导入迁移（如需要）
mysql -u root -p apitestforge < backend/src/main/resources/db/migrations/20260511_add_ai_config.sql
mysql -u root -p apitestforge < backend/src/main/resources/db/migrations/20260511_add_performance_test.sql
```

### 2. 启动后端

```bash
cd backend

# 确保 application.yml 中数据库连接信息正确
# 然后启动
mvn spring-boot:run
```

后端默认地址：`http://localhost:8081`  
API 文档（Knife4j）：`http://localhost:8081/doc.html`

### 3. 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端默认地址：`http://localhost:5173`

### 4. 启动 AI 服务（可选）

```bash
cd ai-service

# 创建虚拟环境
python -m venv .venv
source .venv/bin/activate  # Windows: .venv\Scripts\activate

# 安装依赖
pip install -r requirements.txt

# 配置环境变量（复制模板并编辑）
cp .env.example .env
# 编辑 .env 填入数据库连接和 API Key

# 启动服务
python main.py
```

AI 服务默认地址：`http://localhost:8000`

### 5. 默认账号

```
用户名: admin
密码:   admin123
```

---

## 配置说明

### 后端配置

后端主配置文件位于 `backend/src/main/resources/application.yml`。

```yaml
server:
  port: 8081

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/apitestforge?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
    username: root
    password: your_password_here

apitestforge:
  jwt:
    secret: "your-jwt-secret-at-least-256-bits"
    ttl-minutes: 1440
  ai:
    enabled: false
    endpoint: ""
    api-key: ""
  ai-agent:
    service-url: http://localhost:8000
```

> **生产环境建议：** 使用环境变量或外部配置中心管理敏感信息，勿将真实密码提交到仓库。

### AI 服务配置

配置位于 `ai-service/.env`：

```ini
# Database
DB_HOST=localhost
DB_PORT=3306
DB_USER=root
DB_PASSWORD=your_password_here
DB_NAME=apitestforge

# AI Model (Anthropic / OpenAI)
ANTHROPIC_API_KEY=sk-ant-xxx

# Service
SERVICE_HOST=0.0.0.0
SERVICE_PORT=8000
```

### 配置模板

项目根目录提供 `config.template.yml` 作为后端配置模板，复制并修改即可使用：

```bash
cp config.template.yml backend/src/main/resources/application.yml
```

---

## API 概览

### 后端 API

| 端点 | 说明 |
|------|------|
| `POST /api/auth/login` | 用户登录 |
| `GET /api/auth/me` | 获取当前用户信息 |
| `GET/POST /api/projects` | 项目列表 / 创建 |
| `GET/PUT/DELETE /api/projects/{id}` | 项目详情 / 编辑 / 删除 |
| `GET /api/projects/{id}/overview` | 项目概览 |
| `GET/POST /api/endpoints` | 接口列表 / 创建 |
| `GET/PUT/DELETE /api/endpoints/{id}` | 接口详情 / 编辑 / 删除 |
| `POST /api/endpoints/import` | OpenAPI/Swagger 导入 |
| `GET/POST /api/testcases` | 用例列表 / 创建 |
| `PUT/DELETE /api/testcases/{id}` | 用例编辑 / 删除 |
| `POST /api/testcases/copy/{id}` | 复制用例 |
| `POST /api/execution/execute` | 执行测试用例 |
| `POST /api/execution/batch-execute` | 批量执行 |
| `GET /api/reports` | 测试报告列表 |
| `GET /api/reports/{runId}` | 报告详情（含结果） |
| `GET/POST /api/environments` | 环境管理 |
| `POST /api/performance/start` | 发起压测 |
| `GET /api/performance/records` | 压测记录 |
| `GET/POST /api/ai/config` | AI 配置管理 |

### AI 服务 API

| 端点 | 说明 |
|------|------|
| `POST /api/ai/generate-cases` | 生成测试用例 |
| `POST /api/ai/generate-data` | 生成测试数据 |
| `POST /api/ai/analyze/{runId}` | 分析执行结果 |
| `POST /api/ai/execute` | AI 驱动测试执行 |
| `POST /api/ai/smart-test` | 一键智能测试工作流 |
| `POST /api/ai/batch/generate-cases` | 批量生成用例 |
| `POST /api/ai/batch/execute` | 批量执行 |
| `GET /api/ai/tasks/{taskId}` | 查询任务状态 |
| `GET /api/ai/tasks/{taskId}/logs` | 查看任务日志 |
| `GET /` | 健康检查 |
| `GET /health` | 健康检查 |

---

## AI Agent 系统

### 架构

AI Agent 系统基于 **DeepAgents + LangChain** 框架，采用多 Agent 协作架构：

```text
                    ┌──────────────────────┐
                    │   Orchestrator Agent  │
                    │   (工作流编排调度)    │
                    └────┬──────┬──────┬───┘
                         │      │      │
              ┌──────────┘   ┌──┘      └──────────┐
              ▼              ▼                     ▼
    ┌─────────────────┐ ┌────────────────┐ ┌──────────────┐
    │ Test Case       │ │ Test Data      │ │ Test         │
    │ Designer Agent  │ │ Generator Agent│ │ Executor     │
    │  (生成用例)     │ │  (生成数据)    │ │  (执行测试)  │
    └────────┬────────┘ └───────┬────────┘ └──────┬───────┘
             │                  │                  │
             ▼                  ▼                  ▼
    ┌─────────────────┐ ┌────────────────┐ ┌──────────────┐
    │ Test Case       │ │ Test Data      │ │ Result       │
    │ Reviewer Agent  │ │ Reviewer Agent │ │ Analyzer     │
    │  (审核用例)     │ │  (审核数据)    │ │  (分析结果)  │
    └─────────────────┘ └────────────────┘ └──────────────┘
```

### 工作流

1. **生成测试用例** — 根据接口 Schema、已有用例风格、项目上下文生成测试用例
2. **AI 审核** — 审核 Agent 检查用例质量，不通过则带反馈重试（最多 4 轮）
3. **生成测试数据** — 为通过审核的用例生成多组测试入参与预期输出
4. **执行测试** — 使用生成的用例和数据自动执行接口测试
5. **分析结果** — AI 分析执行结果，生成质量评分与改进建议
6. **生成报告** — 汇总全流程输出，生成综合测试报告

### 模型配置

支持配置独立的**生成模型**和**审核模型**，满足不同质量要求：

| 配置项 | 说明 |
|--------|------|
| `model` | 主模型（生成用），默认 `claude-sonnet-4-6` |
| `reviewer_model` | 审核模型（可选），可与生成模型不同 |
| `provider` | 模型供应商（ANTHROPIC / OPENAI） |
| `base_url` | 自定义 API 地址（支持 OpenAI 兼容接口） |

---

## 开发指南

### 开发环境

```bash
# 后端热重载
cd backend
mvn spring-boot:run -Dspring-boot.run.jvmArguments="-Dspring.devtools.restart.enabled=true"

# 前端热重载
cd frontend
npm run dev

# AI 服务热重载（uvicorn 已默认启用 reload）
cd ai-service
python main.py
```

### 代码风格

- **Java** — 遵循阿里巴巴 Java 规范，使用 Lombok 简化代码
- **TypeScript / React** — ESLint + TypeScript 严格模式
- **Python** — 遵循 PEP 8，使用类型注解

### 测试

```bash
# 后端
cd backend
mvn test

# 前端
cd frontend
npm run lint

# AI 服务（暂无测试框架，推荐 pytest）
cd ai-service
pytest
```

---

## 常见问题

### 数据库连接失败

确保 MySQL 服务已启动，并检查 `application.yml` 中的连接信息。MySQL 8.0 需注意 `allowPublicKeyRetrieval=true` 参数。

### AI 功能不可用

1. 检查 AI 服务是否已启动（`http://localhost:8000/health`）
2. 在系统设置页面配置正确的 API Key 和模型名
3. 检查 `.env` 中的 `ANTHROPIC_API_KEY` 是否填写

### 前端请求跨域

后端已配置 CORS，前端开发服务器默认通过 Vite 代理请求。若需独立部署，确保后端 `application.yml` 中的 CORS 配置正确。

### 接口导入失败

支持 Swagger 2.0 和 OpenAPI 3.0 格式。确保文档 URL 可公开访问，或上传 JSON/YAML 文件。

---

## 后续规划

- [ ] AI 生成用例适配项目响应规范
- [ ] 更丰富的断言类型兼容
- [ ] 压测任务后台异步执行与实时曲线
- [ ] JMeter / k6 脚本导入
- [ ] CI/CD 定时回归测试
- [ ] 更细粒度的权限控制
- [ ] 测试数据管理增强
- [ ] 国际化支持

---

## 许可证

本项目基于 MIT 许可证开源。详见 [LICENSE](LICENSE) 文件。
