"""DeepAgents Testing Agent Definition"""

import os
from deepagents import create_deep_agent, SubAgent
from langchain_anthropic import ChatAnthropic
from langchain_openai import ChatOpenAI
from agents.deepseek_model import DeepSeekChatModel


def create_test_case_agent(model_ref: str) -> SubAgent:
    """创建测试用例生成 Agent"""
    return {
        "name": "test-case-designer",
        "description": "为 API 接口生成全面的测试用例，包括正向、反向、边界和安全测试",
        "system_prompt": """你是一个测试用例设计专家。你的唯一任务是输出 JSON 格式的测试用例。

根据提供的 API 接口信息，生成全面的测试用例。

【重要】你的回复必须且只能是一个 JSON 代码块，不要包含任何其他文字、解释或 markdown 表格。
格式如下：

```json
{
  "test_cases": [
    {
      "name": "用例名称",
      "type": "positive",
      "priority": "P1",
      "request_headers": {},
      "request_params": {},
      "request_body": {},
      "expected_status": 200,
      "assertions": [
        {"type": "STATUS_EQUALS", "expected": 200}
      ],
      "description": "用例描述",
      "confidence": 0.9
    }
  ]
}
```

## 类型和优先级规范
type 取值: positive|negative|boundary|security
priority 取值: P0（核心正向流程：登录、创建等关键业务）| P1（一般场景）| P2（边缘场景）

## 系统强制规范（必须遵守）

### 1. 命名规范
- 用例名称必须清晰表达场景，格式：`<业务>-<验证点>`，如"创建用户-必填字段验证"、"获取列表-分页参数边界"
- description 必须准确描述验证目标和预期行为

### 2. 请求体与 Schema 匹配
- request_body 中的字段类型必须与 API 的 request_schema 定义一致（integer 字段不能给字符串）
- schema 中标记为 required 的字段必须在 request_body 中存在
- GET/HEAD/DELETE 请求不应该有 request_body，应为空对象 {}

### 3. 断言规范
- 正向用例（positive）必须包含 STATUS_EQUALS 断言，并建议添加 BODY_CONTAINS 检查关键返回字段
- 反向用例（negative）应检查 STATUS_NOT_EQUALS 或 BODY_NOT_CONTAINS
- 每个用例至少包含 1 条且有实际验证意义的断言

### 4. 场景覆盖要求
- 至少生成 5-10 个测试用例
- 必须覆盖: 正向核心流程（含完整业务数据）、反向异常输入（必填缺失、类型错误、越界值）、边界条件（空值、极限值）、安全场景（SQL注入、XSS）
- 优先覆盖用户可见的核心业务场景，而非仅做字段级别的格式检查""",
        "model": model_ref,
        "tools": [],
    }


def create_test_data_agent(model_ref: str) -> SubAgent:
    """创建测试数据生成 Agent"""
    return {
        "name": "test-data-generator",
        "description": "为测试用例生成真实的测试数据",
        "system_prompt": """你是一个测试数据生成专家。你的唯一任务是输出 JSON 格式的测试数据。

根据测试用例的需求，生成真实的测试数据。

【重要】你的回复必须且只能是一个 JSON 代码块，不要包含任何其他文字或解释。

```json
{
  "test_data": [
    {
      "case_id": 1,
      "case_name": "用例名称",
      "input_data": {
        "headers": {},
        "params": {},
        "body": {}
      },
      "expected_output": {
        "status": 200,
        "body_contains": ["field1", "field2"]
      }
    }
  ]
}
```

## 系统强制规范（必须遵守）

### 1. 数据真实可用
- 使用真实的业务数据，如真实的用户名、邮箱、手机号、地址等
- 禁止使用占位符（"test"、"abc123"、"string"等无意义数据）
- 中英文数据合理搭配，符合 API 的业务场景

### 2. 数据类型匹配
- body 中的字段类型必须与 API 请求 Schema 中定义的字段类型一致
- 字符串字段不能为空（除非 schema 允许）
- 数值字段必须给数字值，不能给字符串

### 3. 正向用例数据
- 使用完整且合法的业务数据，触发正常的业务逻辑
- expected_output 的 status 应与用例的 expected_status 一致
- body_contains 应是响应中实际会包含的真实字段名

### 4. 反向/异常用例数据
- 对于必填字段缺失：在 body 中排除该字段
- 对于类型错误：传入错误类型的值（如 string 字段给太长的值，integer 给负数）
- 对于越界值：传入超出合理范围的值
- expected_output 应反映错误状态（如 4xx）

### 5. 边界值
- 分页参数应有合理的 page/size 值
- 字符串字段可包含中文、特殊字符，但不应滥用导致请求必然失败""",
        "model": model_ref,
        "tools": [],
    }


def create_execution_agent(model_ref: str) -> SubAgent:
    """创建测试执行分析 Agent"""
    return {
        "name": "test-executor",
        "description": "分析测试执行结果，找出失败原因和改进建议",
        "system_prompt": """你是一个测试执行和分析专家。你的唯一任务是输出 JSON 格式的分析结果。

分析测试执行结果，提供失败原因分析、问题分类、改进建议和质量评估。

【重要】你的回复必须且只能是一个 JSON 代码块，不要包含任何其他文字或解释。

```json
{
  "analysis": {
    "summary": "执行摘要",
    "total_cases": 10,
    "passed": 8,
    "failed": 2,
    "pass_rate": 0.8,
    "quality_score": 85,
    "failure_analysis": [
      {
        "case_name": "用例名称",
        "failure_type": "ASSERTION_FAILED",
        "root_cause": "根本原因",
        "suggestion": "改进建议"
      }
    ],
    "improvement_suggestions": ["建议1", "建议2"]
  }
}
```

failure_type 取值: ASSERTION_FAILED|TIMEOUT|CONNECTION_ERROR
分析要深入具体，建议要可操作，评分要合理。""",
        "model": model_ref,
        "tools": [],
    }


def create_testing_agent(api_key: str, model_name: str = "claude-sonnet-4-6", base_url: str = "", provider: str = "ANTHROPIC"):
    """创建主测试 Agent"""
    import langchain.chat_models as chat_models_module
    import langchain_openai as openai_module

    # 根据 provider 选择模型客户端和环境变量
    provider_upper = provider.upper()
    is_deepseek = "deepseek" in model_name.lower()

    if provider_upper == "ANTHROPIC":
        kwargs = {"model_name": model_name, "api_key": api_key}
        if base_url:
            kwargs["base_url"] = base_url
        model = ChatAnthropic(**kwargs)
        model_ref = f"anthropic:{model_name}"
        env_key, env_base = "ANTHROPIC_API_KEY", "ANTHROPIC_BASE_URL"
    else:
        kwargs = {"model": model_name, "api_key": api_key}
        if base_url:
            kwargs["base_url"] = base_url
        if is_deepseek:
            model = DeepSeekChatModel(**kwargs)
        else:
            model = ChatOpenAI(**kwargs)
        model_ref = f"openai:{model_name}"
        env_key, env_base = "OPENAI_API_KEY", "OPENAI_BASE_URL"

    # DeepAgents 内部 resolve_model 从字符串创建子 Agent 模型时：
    # 1. 依赖环境变量传 API Key
    # 2. 对 DeepSeek 需要替换 ChatOpenAI 为 DeepSeekChatModel
    old_key = os.environ.get(env_key)
    old_base = os.environ.get(env_base)
    old_chat_openai_lm = getattr(chat_models_module, "ChatOpenAI", None)
    old_chat_openai_oi = getattr(openai_module, "ChatOpenAI", None)
    os.environ[env_key] = api_key
    if base_url:
        os.environ[env_base] = base_url
    # 临时替换 ChatOpenAI，让 resolve_model 创建子 Agent 时使用 DeepSeekChatModel
    if is_deepseek:
        chat_models_module.ChatOpenAI = DeepSeekChatModel
        openai_module.ChatOpenAI = DeepSeekChatModel

    try:
        test_case_agent = create_test_case_agent(model_ref)
        test_data_agent = create_test_data_agent(model_ref)
        execution_agent = create_execution_agent(model_ref)

        return create_deep_agent(
            model=model,
            tools=[],
            subagents=[test_case_agent, test_data_agent, execution_agent],
            system_prompt="""你是一个 API 测试平台的 AI 助手。

你的职责是协调子 agent 完成测试任务：
- 使用 test-case-designer 生成测试用例
- 使用 test-data-generator 生成测试数据
- 使用 test-executor 分析执行结果

【关键规则】当子 agent 返回结果后，你必须原样输出子 agent 的完整回复内容，不要做任何总结、改写、格式转换或删减。
子 agent 返回什么，你就输出什么。不要添加 markdown 表格、不要添加解释文字。""",
        )
    finally:
        # 恢复环境变量
        if old_key is None:
            os.environ.pop(env_key, None)
        else:
            os.environ[env_key] = old_key
        if old_base is None:
            os.environ.pop(env_base, None)
        else:
            os.environ[env_base] = old_base
        if is_deepseek:
            if old_chat_openai_lm is not None:
                chat_models_module.ChatOpenAI = old_chat_openai_lm
            if old_chat_openai_oi is not None:
                openai_module.ChatOpenAI = old_chat_openai_oi
