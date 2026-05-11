# Endpoint Performance Test Design

## Goal

让已有接口可以直接发起第一版压测，复用当前项目里的环境、接口路径和可选测试用例，请求完成后展示总请求数、成功失败数、QPS、平均耗时、最小耗时、最大耗时、P95 和错误摘要。

## Scope

第一版做单机同步压测，由 Spring Boot 后端在一次请求内启动固定大小线程池并循环请求目标接口。它不引入 JMeter、k6 或分布式调度，不做后台队列和实时曲线，先保证已有接口可以压起来、结果能落库、前端能查看。

## User Flow

用户在接口详情页点击“压测”，选择运行环境，设置并发数和持续秒数，可选择一个已有测试用例作为请求头、参数和请求体来源。提交后后端执行压测并返回结果，前端展示压测摘要，并可在接口详情页查看近期压测记录。

## Backend Design

新增 `performance_test` 表保存一次压测任务和聚合指标。新增 `performance_test_error` 表保存少量错误摘要，避免大量请求结果撑爆数据库。

后端新增 `performance` 模块：

- `PerformanceTestController` 暴露创建、详情和列表接口。
- `PerformanceTestService` 负责校验项目权限、环境归属、组装请求、执行线程池、计算指标并落库。
- `PerformanceTest` / `PerformanceTestError` 是 MyBatis-Plus 实体。
- `PerformanceTestRequest` 接收 `envId`、`caseId`、`concurrency`、`durationSeconds`。
- `PerformanceTestResponse` 返回聚合指标和错误列表。

成功判断规则：HTTP 状态码在 `200-399` 之间算成功，其余或请求异常算失败。第一版不执行测试用例断言，因为压测关注稳定性和吞吐，功能断言已有接口测试覆盖。

## Frontend Design

前端新增 `src/api/performance.ts`。接口详情页增加“压测”按钮和“压测记录”Tab。压测按钮打开配置弹窗，提交后展示结果并刷新记录。

界面字段：

- 环境
- 请求来源：直接接口 / 指定测试用例
- 并发数
- 持续时间

结果展示：

- 状态
- 总请求数
- 成功数 / 失败数
- QPS
- 平均耗时
- P95
- 最大耗时
- 错误摘要

## Error Handling

后端限制并发数 `1-200`，持续时间 `1-600` 秒。环境不存在、接口不存在、用例不属于接口时返回业务错误。压测请求过程中发生网络异常时，记录为失败样本，并把异常消息聚合到错误摘要。

## Testing

后端增加聚合指标单元测试，验证 P95、平均耗时、成功失败数计算。保留现有后端测试全量通过。前端通过 TypeScript 构建和 Vite 构建验证。
