"""AI Testing Router"""

import asyncio
from fastapi import APIRouter, BackgroundTasks, HTTPException, Depends
from sqlalchemy import text
from sqlalchemy.orm import Session
from typing import List, Dict, Any, Optional
import json
import time
import logging

from database.connection import get_db
from database.repositories import (
    AiTaskRepository,
    AiAgentLogRepository,
    AiConfigRepository,
    ApiEndpointRepository,
    TestCaseRepository,
    TestDataRepository,
    TestResultRepository,
    EnvironmentRepository,
)
from models.schemas import (
    TestCaseGenerationRequest,
    TestDataGenerationRequest,
    ExecutionAnalysisRequest,
    AiExecutionRequest,
    SmartTestRequest,
    BatchGenerateCasesRequest,
    BatchExecuteRequest,
    BatchTasksResponse,
    BatchTaskItem,
    AiTaskResponse,
    AiAgentLogResponse,
    ExecuteResponse,
)
from agents.testing_agent import create_testing_agent
from agents.deepseek_model import DeepSeekChatModel
from agents.reviewer_agent import (
    TEST_CASE_REVIEWER_PROMPT,
    TEST_DATA_REVIEWER_PROMPT
)
from agents.executor_agent import execute_cases_batch, execute_cases_batch_async

router = APIRouter(prefix="/api/ai", tags=["AI Testing"])

logger = logging.getLogger(__name__)

MAX_REVIEW_RETRIES = 4

# ── 并发控制 ──────────────────────────────────
# 限制同时运行的 AI 任务数（每个任务会占用线程和 AI 模型调用）
_task_semaphore = asyncio.Semaphore(5)


async def _run_task_in_thread(fn, *args):
    """在后台线程中执行同步任务函数，受并发数限制。"""
    async with _task_semaphore:
        await asyncio.to_thread(fn, *args)


def _format_failure_context(review_result: dict, agent_type: str = "test_case") -> str:
    """将审核结果格式化为生成层的改进建议"""
    reasons = review_result.get("reasons", [])
    suggestions = review_result.get("suggestions", [])
    lines = ["【上轮审核失败原因，请避免这些问题】"]
    for i, reason in enumerate(reasons, 1):
        lines.append(f"{i}. {reason}")
    if suggestions:
        lines.append("\n改进建议：")
        for i, suggestion in enumerate(suggestions, 1):
            lines.append(f"{i}. {suggestion}")
    if agent_type == "test_data":
        lines.append("\n生成测试数据时，请确保：")
        lines.append("- 每个 case_id 对应正确的数据")
        lines.append("- input_data 包含 headers/params/body 三个部分")
        lines.append("- 数据类型与测试用例的请求结构匹配")
    return "\n".join(lines)


def _get_model_and_prompts():
    """获取模型实例和相关 prompts（支持生成模型与审核模型分离）"""
    from database.connection import get_db_session
    from agents.testing_agent import create_test_case_agent, create_test_data_agent

    with get_db_session() as db:
        _cfg = AiConfigRepository(db).get_config()

    if not _cfg or not _cfg.get("api_key"):
        raise Exception("AI 配置未设置或 API Key 为空，请先在设置页面配置 AI")

    # 生成模型（始终使用主配置）
    gen_model = _create_direct_model(
        api_key=_cfg["api_key"],
        model_name=_cfg.get("model", "claude-sonnet-4-6"),
        base_url=_cfg.get("base_url", ""),
        provider=_cfg.get("provider", "ANTHROPIC"),
    )

    # 审核模型 — 如果配置了 reviewer_model 且与生成模型不同，则创建独立的审核模型
    review_model_name = _cfg.get("reviewer_model", "") or ""
    if review_model_name and review_model_name != _cfg.get("model", ""):
        review_model = _create_direct_model(
            api_key=_cfg.get("reviewer_api_key") or _cfg["api_key"],
            model_name=review_model_name,
            base_url=_cfg.get("reviewer_base_url") or _cfg.get("base_url", ""),
            provider=_cfg.get("reviewer_provider") or _cfg.get("provider", "ANTHROPIC"),
        )
    else:
        review_model = gen_model

    case_sub = create_test_case_agent("")
    data_sub = create_test_data_agent("")

    return gen_model, review_model, case_sub["system_prompt"], data_sub["system_prompt"]


def _review_with_retry(model, system_prompt: str, review_content: str, max_retries: int = 0):
    """执行审核，返回: (pass: bool, content: str)"""
    from langchain_core.messages import SystemMessage, HumanMessage

    result = model.invoke([
        SystemMessage(content=system_prompt),
        HumanMessage(content=review_content),
    ])
    content = result.content if hasattr(result, 'content') else result["messages"][-1].content

    parsed = _extract_json_from_content(content)
    if parsed is None:
        return False, content

    if isinstance(parsed, dict):
        pass_value = parsed.get("pass")
        if pass_value is not None:
            return bool(pass_value), content

    if parsed and (parsed.get("reasons") or parsed.get("suggestions")):
        return bool(parsed.get("pass", False)), content

    return False, content


def _create_direct_model(api_key: str, model_name: str, base_url: str, provider: str):
    """创建直连模型（不经过 DeepAgents），用于直接调用子 agent 生成 JSON"""
    from langchain_anthropic import ChatAnthropic
    from langchain_openai import ChatOpenAI

    provider_upper = provider.upper()
    is_deepseek = "deepseek" in model_name.lower()

    if provider_upper == "ANTHROPIC":
        kwargs = {"model_name": model_name, "api_key": api_key}
        if base_url:
            kwargs["base_url"] = base_url
        return ChatAnthropic(**kwargs)
    else:
        kwargs = {"model": model_name, "api_key": api_key}
        if base_url:
            kwargs["base_url"] = base_url
        if is_deepseek:
            return DeepSeekChatModel(**kwargs)
        else:
            return ChatOpenAI(**kwargs)


def _try_parse_json(text: str):
    """尝试解析 JSON，遇到常见语法错误时自动修复"""
    import re

    # 直接尝试
    try:
        return json.loads(text)
    except json.JSONDecodeError:
        pass

    # 修复 JS 表达式: "A".repeat(N) → "A"
    text = re.sub(r'"[^"]*"\s*\.\s*\w+\s*\([^)]*\)', '"<repeated>"', text)

    # 修复尾随逗号
    text = re.sub(r',\s*}', '}', text)
    text = re.sub(r',\s*\]', ']', text)

    # 再次尝试
    try:
        return json.loads(text)
    except json.JSONDecodeError:
        pass

    return None


def _extract_json_from_content(content: str):
    """从 agent 响应中提取 JSON，兼容 markdown 代码块、纯 JSON 和常见语法错误"""
    import re

    # 1. 尝试 ```json ... ``` 代码块
    match = re.search(r'```json\s*(.*?)\s*```', content, re.DOTALL)
    if match:
        result = _try_parse_json(match.group(1))
        if result is not None:
            return result

    # 2. 尝试 ``` ... ``` 代码块
    match = re.search(r'```\s*(.*?)\s*```', content, re.DOTALL)
    if match:
        result = _try_parse_json(match.group(1))
        if result is not None:
            return result

    # 3. 尝试直接解析整个内容
    result = _try_parse_json(content)
    if result is not None:
        return result

    # 4. 尝试找到第一个 { ... } 或 [ ... ] 块
    for start_char, end_char in [('{', '}'), ('[', ']')]:
        start = content.find(start_char)
        if start == -1:
            continue
        depth = 0
        for i in range(start, len(content)):
            if content[i] == start_char:
                depth += 1
            elif content[i] == end_char:
                depth -= 1
            if depth == 0:
                result = _try_parse_json(content[start:i + 1])
                if result is not None:
                    return result
                    break
    return None


# 全局 Agent 实例（延迟初始化）
_testing_agent = None


def get_testing_agent():
    """获取或创建 testing agent（从数据库读取 AI 配置）"""
    global _testing_agent
    if _testing_agent is None:
        from database.connection import get_db_session
        with get_db_session() as db:
            config_repo = AiConfigRepository(db)
            ai_config = config_repo.get_config()
            if not ai_config or not ai_config.get("api_key"):
                raise Exception("AI 配置未设置或 API Key 为空，请先在设置页面配置 AI")
            _testing_agent = create_testing_agent(
                api_key=ai_config["api_key"],
                model_name=ai_config.get("model", "claude-sonnet-4-6"),
                base_url=ai_config.get("base_url", ""),
                provider=ai_config.get("provider", "ANTHROPIC"),
            )
    return _testing_agent


def execute_test_case_generation(task_id: int, api_id: int, project_id: int):
    """后台执行测试用例生成（带审核-重试循环）"""
    from langchain_core.messages import SystemMessage, HumanMessage
    from database.connection import get_db_session

    with get_db_session() as db:
        task_repo = AiTaskRepository(db)
        log_repo = AiAgentLogRepository(db)
        endpoint_repo = ApiEndpointRepository(db)
        case_repo = TestCaseRepository(db)

        try:
            task_repo.update_status(task_id, "running")

            log_repo.create_log(
                task_id=task_id,
                agent_name="orchestrator",
                action="开始生成测试用例",
                input_text=f"api_id={api_id}, project_id={project_id}",
                status="running"
            )

            start_time = time.time()
            endpoint = endpoint_repo.get_endpoint(api_id)
            if not endpoint:
                raise Exception(f"API 接口不存在: {api_id}")

            log_repo.create_log(
                task_id=task_id,
                agent_name="orchestrator",
                action="获取 API 接口信息",
                input_text=json.dumps(endpoint, ensure_ascii=False, default=str),
                duration_ms=int((time.time() - start_time) * 1000),
                status="completed"
            )

            gen_model, review_model, case_prompt, _ = _get_model_and_prompts()
            review_prompt_template = TEST_CASE_REVIEWER_PROMPT

            # 获取项目上下文，让 Agent 更理解业务背景
            project_context = ""
            try:
                from database.connection import get_db_session as _proj_db
                with _proj_db() as __db:
                    _proj = __db.execute(
                        text("SELECT name, description FROM project WHERE id = :pid"),
                        {"pid": project_id}
                    ).fetchone()
                    if _proj:
                        _d = dict(_proj._mapping)
                        project_context = f"- 所属项目: {_d.get('name', '')}"
                        if _d.get('description'):
                            project_context += f"（{_d['description']}）"
            except Exception:
                pass

            # 获取该 API 已有的测试用例作为参考（最多取5个，帮助 Agent 理解已生成的风格）
            existing_cases = case_repo.get_cases_by_api(api_id)
            existing_examples = ""
            if existing_cases:
                examples = []
                for c in existing_cases[:5]:
                    examples.append(f"- {c.get('name', '')} (类型: {c.get('case_type', '')}, 优先级: {c.get('priority', '')})")
                if examples:
                    existing_examples = "\n已有测试用例参考:\n" + "\n".join(examples)

            generation_attempt = 0
            last_generated_cases = None
            last_error = None
            previous_failures = None
            pass_result = False

            while generation_attempt <= MAX_REVIEW_RETRIES:
                generation_attempt += 1

                log_repo.create_log(
                    task_id=task_id,
                    agent_name="orchestrator",
                    action=f"第 {generation_attempt} 轮生成开始",
                    status="running"
                )

                generation_content = f"""请为以下 API 接口生成测试用例：

接口信息：
- ID: {endpoint['id']}
- 名称: {endpoint['name']}
- 方法: {endpoint['method']}
- 路径: {endpoint['path']}
- 描述: {endpoint.get('description', '无')}
- 请求Schema: {endpoint.get('request_schema_json', '{}')}
- 响应Schema: {endpoint.get('response_schema_json', '{}')}
{project_context}
{existing_examples}"""

                if previous_failures:
                    generation_content += f"\n\n{previous_failures}"

                start_time = time.time()
                result = gen_model.invoke([
                    SystemMessage(content=case_prompt),
                    HumanMessage(content=generation_content),
                ])
                content = result.content if hasattr(result, 'content') else result["messages"][-1].content
                duration_ms = int((time.time() - start_time) * 1000)

                log_repo.create_log(
                    task_id=task_id,
                    agent_name="test-case-designer",
                    action=f"第 {generation_attempt} 轮生成完成",
                    output_text=content[:500],
                    duration_ms=duration_ms,
                    status="completed"
                )

                parsed = _extract_json_from_content(content)
                if not parsed or not isinstance(parsed, dict) or not parsed.get("test_cases"):
                    last_error = "AI 响应格式不符合预期"
                    log_repo.create_log(
                        task_id=task_id,
                        agent_name="orchestrator",
                        action=f"第 {generation_attempt} 轮：JSON 解析失败",
                        output_text=last_error,
                        status="failed"
                    )
                    if generation_attempt <= MAX_REVIEW_RETRIES:
                        previous_failures = f"【上轮生成失败】{last_error}\n请重新生成测试用例。"
                        continue
                    else:
                        break

                test_cases = parsed["test_cases"]
                last_generated_cases = test_cases

                log_repo.create_log(
                    task_id=task_id,
                    agent_name="test-case-reviewer",
                    action=f"第 {generation_attempt} 轮审核开始",
                    status="running"
                )

                reviewer_start = time.time()
                test_cases_json = json.dumps(test_cases, ensure_ascii=False, indent=2)

                review_content = f"""API 接口信息:
- method: {endpoint['method']}
- path: {endpoint['path']}
- request_schema: {endpoint.get('request_schema_json', '{}')}

测试用例:
```json
{test_cases_json}
```"""

                pass_result, review_content_result = _review_with_retry(
                    review_model,
                    review_prompt_template,
                    review_content
                )

                reviewer_duration_ms = int((time.time() - reviewer_start) * 1000)

                log_repo.create_log(
                    task_id=task_id,
                    agent_name="test-case-reviewer",
                    action=f"第 {generation_attempt} 轮审核完成",
                    output_text=review_content_result[:500],
                    duration_ms=reviewer_duration_ms,
                    status="completed" if pass_result else "failed"
                )

                if pass_result:
                    log_repo.create_log(
                        task_id=task_id,
                        agent_name="orchestrator",
                        action=f"第 {generation_attempt} 轮审核通过",
                        status="completed"
                    )
                    break
                else:
                    parsed_review = _extract_json_from_content(review_content_result)
                    reasons = parsed_review.get("reasons", []) if parsed_review else []
                    suggestions = parsed_review.get("suggestions", []) if parsed_review else []

                    if not reasons:
                        reasons = ["审核未通过"]

                    previous_failures = _format_failure_context({
                        "reasons": reasons,
                        "suggestions": suggestions
                    }, "test_case")

                    log_repo.create_log(
                        task_id=task_id,
                        agent_name="orchestrator",
                        action=f"第 {generation_attempt} 轮审核不通过",
                        input_text=json.dumps({"reasons": reasons, "suggestions": suggestions}, ensure_ascii=False),
                        status="failed"
                    )

                    if generation_attempt <= MAX_REVIEW_RETRIES:
                        continue
                    else:
                        last_error = "; ".join(reasons)
                        break

            if last_generated_cases and generation_attempt <= MAX_REVIEW_RETRIES + 1 and pass_result:
                saved_cases = []
                for case in last_generated_cases:
                    case_id = case_repo.create_case(
                        api_id=api_id,
                        name=case.get("name", "未命名用例"),
                        case_type=case.get("type", "positive").upper(),
                        priority=case.get("priority", "P1"),
                        request_headers_json=json.dumps(case.get("request_headers", {}), ensure_ascii=False),
                        request_params_json=json.dumps(case.get("request_params", {}), ensure_ascii=False),
                        request_body_json=json.dumps(case.get("request_body", {}), ensure_ascii=False),
                        expected_status=case.get("expected_status", 200),
                        assert_rules_json=json.dumps(case.get("assertions", []), ensure_ascii=False),
                        description=case.get("description", ""),
                        ai_generated=True,
                        ai_task_id=task_id,
                        confidence_score=case.get("confidence", 0.8)
                    )
                    saved_cases.append({"id": case_id, **case})

                task_repo.update_status(task_id, "completed", {
                    "test_cases": saved_cases,
                    "total_count": len(saved_cases),
                    "generation_attempts": generation_attempt
                })

                log_repo.create_log(
                    task_id=task_id,
                    agent_name="orchestrator",
                    action=f"成功保存 {len(saved_cases)} 个测试用例（耗时 {generation_attempt} 轮）",
                    status="completed"
                )
            else:
                task_repo.update_status(task_id, "failed", error_message=f"审核未通过: {last_error}")
                log_repo.create_log(
                    task_id=task_id,
                    agent_name="orchestrator",
                    action=f"任务失败：{MAX_REVIEW_RETRIES + 1} 轮审核都不通过",
                    output_text=last_error or "未知错误",
                    status="failed"
                )

        except Exception as e:
            logger.error(f"测试用例生成失败: {e}", exc_info=True)
            task_repo.update_status(task_id, "failed", error_message=str(e))
            log_repo.create_log(
                task_id=task_id,
                agent_name="orchestrator",
                action="任务执行失败",
                output_text=str(e),
                status="failed"
            )


def execute_test_data_generation(task_id: int, case_ids: List[int], project_id: int):
    """后台执行测试数据生成（含审核重试）"""
    from database.connection import get_db_session

    with get_db_session() as db:
        task_repo = AiTaskRepository(db)
        log_repo = AiAgentLogRepository(db)
        case_repo = TestCaseRepository(db)
        data_repo = TestDataRepository(db)

        try:
            task_repo.update_status(task_id, "running")

            log_repo.create_log(
                task_id=task_id,
                agent_name="orchestrator",
                action="开始生成测试数据",
                input_text=f"case_ids={case_ids}",
                status="running"
            )

            # 获取测试用例
            start_time = time.time()
            cases = case_repo.get_cases_by_ids(case_ids)
            if not cases:
                raise Exception("测试用例不存在")

            log_repo.create_log(
                task_id=task_id,
                agent_name="orchestrator",
                action=f"获取 {len(cases)} 个测试用例",
                duration_ms=int((time.time() - start_time) * 1000),
                status="completed"
            )

            # 获取模型和审核 prompts
            from database.connection import get_db_session as _get_db
            with _get_db() as _db:
                _cfg = AiConfigRepository(_db).get_config()
            if not _cfg or not _cfg.get("api_key"):
                raise Exception("AI 配置未设置或 API Key 为空，请先在设置页面配置 AI")
            gen_model = _create_direct_model(
                api_key=_cfg["api_key"],
                model_name=_cfg.get("model", "claude-sonnet-4-6"),
                base_url=_cfg.get("base_url", ""),
                provider=_cfg.get("provider", "ANTHROPIC"),
            )
            # 审核模型（支持独立配置）
            _review_model_name = _cfg.get("reviewer_model", "") or ""
            if _review_model_name and _review_model_name != _cfg.get("model", ""):
                review_model = _create_direct_model(
                    api_key=_cfg.get("reviewer_api_key") or _cfg["api_key"],
                    model_name=_review_model_name,
                    base_url=_cfg.get("reviewer_base_url") or _cfg.get("base_url", ""),
                    provider=_cfg.get("reviewer_provider") or _cfg.get("provider", "ANTHROPIC"),
                )
            else:
                review_model = gen_model
            from agents.testing_agent import create_test_data_agent
            from agents.reviewer_agent import create_test_data_reviewer_agent
            _gen_sub = create_test_data_agent("")
            _rev_sub = create_test_data_reviewer_agent("")
            gen_system_prompt = _gen_sub["system_prompt"]
            rev_prompt = _rev_sub["description"] + "\n" + _rev_sub["system_prompt"]

            cases_info = "\n".join([
                f"- ID: {c['id']}, 名称: {c['name']}, 类型: {c['case_type']}, 请求体: {c.get('request_body_json', '{}')}"
                for c in cases
            ])

            # 审核重试循环
            generation_attempt = 0
            previous_failures: str | None = None
            all_failed = False

            while generation_attempt <= MAX_REVIEW_RETRIES:
                generation_attempt += 1

                log_repo.create_log(
                    task_id=task_id,
                    agent_name="orchestrator",
                    action=f"第 {generation_attempt} 轮生成开始",
                    input_text=f"case_ids={case_ids}",
                    status="running"
                )

                # 构建生成提示词
                if previous_failures:
                    prompt_context = f"""请为以下测试用例生成测试数据：

{cases_info}

【上轮审核失败原因，请避免这些问题】
{previous_failures}"""
                else:
                    prompt_context = f"请为以下测试用例生成测试数据：\n\n{cases_info}"

                from langchain_core.messages import SystemMessage, HumanMessage
                gen_message = HumanMessage(content=prompt_context)

                start_time = time.time()
                log_repo.create_log(
                    task_id=task_id,
                    agent_name="test-data-generator",
                    action=f"第 {generation_attempt} 轮生成开始",
                    status="running"
                )

                gen_result = gen_model.invoke([SystemMessage(content=gen_system_prompt), gen_message])
                duration_ms = int((time.time() - start_time) * 1000)

                log_repo.create_log(
                    task_id=task_id,
                    agent_name="test-data-generator",
                    action=f"第 {generation_attempt} 轮生成完成",
                    output_text=gen_result.content[:500],
                    duration_ms=duration_ms,
                    status="completed"
                )

                # 解析生成结果
                content = gen_result.content
                parsed = _extract_json_from_content(content)

                if not parsed or not isinstance(parsed, dict) or not parsed.get("test_data"):
                    logger.error("JSON 解析失败: 响应中未找到有效的 test_data JSON")
                    if generation_attempt <= MAX_REVIEW_RETRIES:
                        previous_failures = "JSON 解析失败，响应格式不符合预期"
                        continue
                    else:
                        task_repo.update_status(task_id, "failed", error_message="AI 响应格式不符合预期")
                        log_repo.create_log(
                            task_id=task_id,
                            agent_name="orchestrator",
                            action=f"测试数据生成失败：{MAX_REVIEW_RETRIES + 1}轮审核都不通过",
                            output_text=content[:500],
                            status="failed"
                        )
                        return

                test_data_list = parsed["test_data"]

                # 审核测试数据
                review_passed, review_content = _review_with_retry(review_model, rev_prompt, json.dumps(test_data_list, ensure_ascii=False))

                if review_passed:
                    # 审核通过，保存测试数据
                    saved_data = []
                    for td in test_data_list:
                        data_id = data_repo.create_test_data(
                            case_id=td.get("case_id"),
                            data_type=td.get("type", "input").lower(),
                            data_json={
                                "input_data": td.get("input_data", {}),
                                "expected_output": td.get("expected_output", {})
                            },
                            generated_by="ai",
                            ai_task_id=task_id
                        )
                        saved_data.append({"id": data_id, **td})

                    task_repo.update_status(task_id, "completed", {
                        "test_data": saved_data,
                        "total_count": len(saved_data)
                    })

                    log_repo.create_log(
                        task_id=task_id,
                        agent_name="orchestrator",
                        action=f"第 {generation_attempt} 轮审核通过",
                        status="completed"
                    )
                    log_repo.create_log(
                        task_id=task_id,
                        agent_name="orchestrator",
                        action=f"成功保存 {len(saved_data)} 条测试数据",
                        status="completed"
                    )
                    return
                else:
                    # 解析审核结果获取具体原因
                    parsed_review = _extract_json_from_content(review_content)
                    reasons = parsed_review.get("reasons", []) if parsed_review else ["审核未通过"]
                    suggestions = parsed_review.get("suggestions", []) if parsed_review else []

                    previous_failures = _format_failure_context({
                        "reasons": reasons,
                        "suggestions": suggestions
                    }, "test_data")
                    log_repo.create_log(
                        task_id=task_id,
                        agent_name="test-data-reviewer",
                        action=f"第 {generation_attempt} 轮审核不通过",
                        output_text=str(reasons),
                        status="failed"
                    )
                    log_repo.create_log(
                        task_id=task_id,
                        agent_name="orchestrator",
                        action=f"第 {generation_attempt} 轮审核不通过，准备重试",
                        status="failed"
                    )
                    continue

            # 3 轮都不通过
            task_repo.update_status(task_id, "failed", error_message=f"测试数据生成失败：{MAX_REVIEW_RETRIES + 1}轮审核都不通过")
            log_repo.create_log(
                task_id=task_id,
                agent_name="orchestrator",
                action=f"测试数据生成失败：{MAX_REVIEW_RETRIES + 1}轮审核都不通过",
                status="failed"
            )

        except Exception as e:
            logger.error(f"测试数据生成失败: {e}", exc_info=True)
            task_repo.update_status(task_id, "failed", error_message=str(e))


def execute_execution_analysis(task_id: int, run_id: int):
    """后台执行执行分析"""
    from database.connection import get_db_session

    with get_db_session() as db:
        task_repo = AiTaskRepository(db)
        log_repo = AiAgentLogRepository(db)
        result_repo = TestResultRepository(db)

        try:
            task_repo.update_status(task_id, "running")

            log_repo.create_log(
                task_id=task_id,
                agent_name="orchestrator",
                action="开始分析执行结果",
                input_text=f"run_id={run_id}",
                status="running"
            )

            # 获取执行结果
            start_time = time.time()
            run = result_repo.get_run(run_id)
            if not run:
                raise Exception(f"执行批次不存在: {run_id}")

            results = result_repo.get_results_by_run(run_id)
            if not results:
                raise Exception(f"执行结果不存在: {run_id}")

            log_repo.create_log(
                task_id=task_id,
                agent_name="orchestrator",
                action=f"获取 {len(results)} 条执行结果",
                duration_ms=int((time.time() - start_time) * 1000),
                status="completed"
            )

            # 直接调用模型分析执行结果
            start_time = time.time()
            log_repo.create_log(
                task_id=task_id,
                agent_name="test-executor",
                action="开始分析执行结果",
                status="running"
            )

            from database.connection import get_db_session as _get_db
            with _get_db() as _db:
                _cfg = AiConfigRepository(_db).get_config()
            if not _cfg or not _cfg.get("api_key"):
                raise Exception("AI 配置未设置或 API Key 为空，请先在设置页面配置 AI")
            model = _create_direct_model(
                api_key=_cfg["api_key"],
                model_name=_cfg.get("model", "claude-sonnet-4-6"),
                base_url=_cfg.get("base_url", ""),
                provider=_cfg.get("provider", "ANTHROPIC"),
            )
            from langchain_core.messages import SystemMessage, HumanMessage
            from agents.testing_agent import create_execution_agent
            _sub = create_execution_agent("")
            system_prompt = _sub["system_prompt"]

            results_info = "\n".join([
                f"- 用例: {r.get('case_name', '未知')}, 状态: {r['assert_result']}, 失败原因: {r.get('fail_reason', '无')}, 响应时间: {r['response_time_ms']}ms"
                for r in results[:20]
            ])

            message = HumanMessage(
                content=f"""请分析以下测试执行结果：

执行批次信息：
- ID: {run['id']}
- 总数: {run['total']}
- 通过: {run['passed']}
- 失败: {run['failed']}
- 通过率: {run['pass_rate']}%

执行结果详情：
{results_info}"""
            )

            result = model.invoke([
                SystemMessage(content=system_prompt),
                message,
            ])
            result = {"messages": [message, result]}
            duration_ms = int((time.time() - start_time) * 1000)

            log_repo.create_log(
                task_id=task_id,
                agent_name="test-executor",
                action="执行分析完成",
                output_text=result["messages"][-1].content[:500],
                duration_ms=duration_ms,
                status="completed"
            )

            # 解析结果
            content = result["messages"][-1].content
            parsed = _extract_json_from_content(content)

            if parsed and isinstance(parsed, dict) and parsed.get("analysis"):
                task_repo.update_status(task_id, "completed", parsed)

                log_repo.create_log(
                    task_id=task_id,
                    agent_name="orchestrator",
                    action="分析完成",
                    status="completed"
                )
            else:
                logger.error("JSON 解析失败: 响应中未找到有效的 analysis JSON")
                task_repo.update_status(task_id, "failed", error_message="AI 响应格式不符合预期")
                log_repo.create_log(
                    task_id=task_id,
                    agent_name="orchestrator",
                    action="JSON 解析失败",
                    output_text=content[:500],
                    status="failed"
                )

        except Exception as e:
            logger.error(f"执行分析失败: {e}", exc_info=True)
            task_repo.update_status(task_id, "failed", error_message=str(e))


def _get_cases_with_api_info(case_ids: List[int], db: Session) -> List[Dict[str, Any]]:
    """Get cases with their API endpoint info (path, method)."""
    case_repo = TestCaseRepository(db)
    endpoint_repo = ApiEndpointRepository(db)

    cases = case_repo.get_cases_by_ids(case_ids)
    if not cases:
        return []

    # Enrich cases with API path/method
    api_cache = {}
    for case in cases:
        api_id = case.get("api_id")
        if api_id and api_id not in api_cache:
            endpoint = endpoint_repo.get_endpoint(api_id)
            api_cache[api_id] = endpoint or {}
        endpoint_info = api_cache.get(api_id, {})
        case["api_path"] = endpoint_info.get("path", "")
        case["api_method"] = endpoint_info.get("method", "GET")
        case["api_url"] = endpoint_info.get("path", "")

    return cases


def execute_test_run(task_id: int, request: AiExecutionRequest):
    """后台执行 AI 驱动测试执行"""
    from database.connection import get_db_session

    with get_db_session() as db:
        task_repo = AiTaskRepository(db)
        log_repo = AiAgentLogRepository(db)
        env_repo = EnvironmentRepository(db)
        result_repo = TestResultRepository(db)

        try:
            task_repo.update_status(task_id, "running")

            log_repo.create_log(
                task_id=task_id,
                agent_name="orchestrator",
                action="开始 AI 测试执行",
                input_text=request.model_dump_json(),
                status="running"
            )

            # Step 1: Get test cases with API info
            start_time = time.time()
            cases = _get_cases_with_api_info(request.case_ids, db)
            if not cases:
                raise Exception("测试用例不存在")

            log_repo.create_log(
                task_id=task_id,
                agent_name="orchestrator",
                action=f"获取 {len(cases)} 个测试用例",
                duration_ms=int((time.time() - start_time) * 1000),
                status="completed"
            )

            # Step 2: Get environment config
            start_time = time.time()
            env = env_repo.get_environment(request.env_id)
            if not env:
                raise Exception(f"环境不存在: {request.env_id}")

            base_url = env["base_url"]
            env_headers = _safe_load_json_from_str(env.get("headers_json"), {})
            variables = _safe_load_json_from_str(env.get("variables_json"), {})
            timeout_ms = env.get("timeout_ms", 5000)

            log_repo.create_log(
                task_id=task_id,
                agent_name="orchestrator",
                action=f"获取环境配置: {env['name']} ({base_url})",
                duration_ms=int((time.time() - start_time) * 1000),
                status="completed"
            )

            # Step 3: Create test run record
            run_id = result_repo.create_run(
                project_id=request.project_id,
                api_id=request.api_id or 0,
                total=len(cases),
                env_id=request.env_id,
                trigger_mode="ai_agent"
            )

            log_repo.create_log(
                task_id=task_id,
                agent_name="executor",
                action=f"创建执行批次 #{run_id}，开始执行 {len(cases)} 个用例",
                status="running"
            )

            # Step 4: Execute all cases in parallel
            start_time = time.time()
            execution_results = asyncio.run(execute_cases_batch_async(
                cases=cases,
                base_url=base_url,
                env_headers=env_headers,
                variables=variables,
                timeout_ms=timeout_ms,
                max_concurrency=20,
            ))
            execution_duration = int((time.time() - start_time) * 1000)

            # Step 5: Write results to DB
            passed_count = 0
            failed_count = 0
            case_lookup = {c["id"]: c for c in cases}
            for result in execution_results:
                is_passed = result["passed"]
                if is_passed:
                    passed_count += 1
                else:
                    failed_count += 1

                matched_case = case_lookup.get(result["case_id"], {})
                result_repo.create_execution_result(
                    run_id=run_id,
                    case_id=result["case_id"],
                    api_id=request.api_id or 0,
                    actual_status=result["actual_status"],
                    response_body=result.get("response_body"),
                    assert_result="PASSED" if is_passed else "FAILED",
                    fail_reason=result.get("fail_reason"),
                    response_time_ms=result["response_time_ms"],
                    request_headers_json=result.get("request_headers_json"),
                    request_body=result.get("request_body"),
                    request_url=matched_case.get("api_url"),
                    request_method=matched_case.get("api_method"),
                )

            # Step 6: Update run stats
            result_repo.update_run_stats(
                run_id=run_id,
                total=len(execution_results),
                passed=passed_count,
                failed=failed_count,
            )

            log_repo.create_log(
                task_id=task_id,
                agent_name="executor",
                action=f"执行完成: {passed_count} 通过, {failed_count} 失败 (耗时 {execution_duration}ms)",
                duration_ms=execution_duration,
                status="completed"
            )

            # Step 7: Generate AI analysis report
            log_repo.create_log(
                task_id=task_id,
                agent_name="result-analyzer",
                action="AI 分析执行结果",
                status="running"
            )

            analysis_start = time.time()
            analysis_result = _generate_ai_analysis(task_id, run_id, execution_results, db)
            analysis_duration = int((time.time() - analysis_start) * 1000)

            output = {
                "run_id": run_id,
                "summary": {
                    "total": len(execution_results),
                    "passed": passed_count,
                    "failed": failed_count,
                    "pass_rate": round(passed_count / len(execution_results) * 100, 1) if execution_results else 0,
                    "execution_time_ms": execution_duration,
                },
                "results": [
                    {
                        "case_id": r["case_id"],
                        "case_name": r["case_name"],
                        "passed": r["passed"],
                        "actual_status": r["actual_status"],
                        "response_time_ms": r["response_time_ms"],
                        "fail_reason": r.get("fail_reason"),
                    }
                    for r in execution_results
                ],
                "analysis": analysis_result,
            }

            task_repo.update_status(task_id, "completed", output)

            log_repo.create_log(
                task_id=task_id,
                agent_name="result-analyzer",
                action="AI 分析完成",
                duration_ms=analysis_duration,
                status="completed"
            )
            log_repo.create_log(
                task_id=task_id,
                agent_name="orchestrator",
                action="AI 测试执行全部完成",
                status="completed"
            )

        except Exception as e:
            logger.error(f"AI 测试执行失败: {e}", exc_info=True)
            task_repo.update_status(task_id, "failed", error_message=str(e))
            log_repo.create_log(
                task_id=task_id,
                agent_name="orchestrator",
                action="任务执行失败",
                output_text=str(e),
                status="failed"
            )


def _generate_ai_analysis(
    task_id: int,
    run_id: int,
    execution_results: List[Dict[str, Any]],
    db: Session,
) -> Dict[str, Any]:
    """Use AI model to generate analysis of execution results."""
    from database.connection import get_db_session as _get_db_session
    from langchain_core.messages import SystemMessage, HumanMessage
    from agents.testing_agent import create_execution_agent

    try:
        with _get_db_session() as _db:
            _cfg = AiConfigRepository(_db).get_config()

        if not _cfg or not _cfg.get("api_key"):
            return {"error": "AI 配置未设置"}

        model = _create_direct_model(
            api_key=_cfg["api_key"],
            model_name=_cfg.get("model", "claude-sonnet-4-6"),
            base_url=_cfg.get("base_url", ""),
            provider=_cfg.get("provider", "ANTHROPIC"),
        )

        _sub = create_execution_agent("")
        system_prompt = _sub["system_prompt"]

        passed = [r for r in execution_results if r["passed"]]
        failed = [r for r in execution_results if not r["passed"]]

        results_summary = f"""执行批次 #{run_id} 结果：
- 总数: {len(execution_results)}
- 通过: {len(passed)}
- 失败: {len(failed)}
- 通过率: {round(len(passed) / len(execution_results) * 100, 1) if execution_results else 0}%

失败详情：
""" + "\n".join([
            f"- 用例: {r['case_name']}, 状态码: {r['actual_status']}, 失败原因: {r.get('fail_reason', '未知')}, 响应时间: {r['response_time_ms']}ms"
            for r in failed
        ]) if failed else "无失败用例，全部通过。"

        message = HumanMessage(content=f"请分析以下测试执行结果：\n\n{results_summary}")
        result = model.invoke([SystemMessage(content=system_prompt), message])
        content = result.content if hasattr(result, 'content') else result["messages"][-1].content

        parsed = _extract_json_from_content(content)
        if parsed and isinstance(parsed, dict) and parsed.get("analysis"):
            return parsed["analysis"]

        return {"summary": "分析完成", "quality_score": 100 if not failed else 50}
    except Exception as e:
        logger.warning(f"AI 分析生成失败: {e}")
        return {"summary": "AI 分析不可用", "quality_score": 0}


def _update_smart_test_progress(
    task_repo: AiTaskRepository,
    workflow_task_id: int,
    steps: list,
    current_agent: str = "",
    current_action: str = "",
    progress_pct: int = 0,
):
    """更新智能测试工作流的进度到 output_json"""
    task_repo.update_output(workflow_task_id, {
        "steps": steps,
        "current_agent": current_agent,
        "current_action": current_action,
        "progress_pct": progress_pct,
    })


def _step_to_task_type(key: str) -> str:
    mapping = {
        "generate_cases": "test_case_generation",
        "generate_data": "test_data_generation",
        "execute": "execution",
        "analyze": "execution_analysis",
        "report": "smart_test_report",
    }
    return mapping.get(key, key)


def _step_to_input(key: str, api_id: int, project_id: int, env_id: Optional[int]) -> dict:
    if key == "generate_cases":
        return {"api_id": api_id, "project_id": project_id}
    elif key == "generate_data":
        return {"api_id": api_id, "project_id": project_id}
    elif key == "execute":
        return {"api_id": api_id, "project_id": project_id, "env_id": env_id}
    elif key == "analyze":
        return {"api_id": api_id, "project_id": project_id}
    elif key == "report":
        return {"api_id": api_id, "project_id": project_id}
    return {}


def _get_step_result(step: dict) -> dict:
    """获取步骤结果，兼容 DB 存储的 JSON 字符串和已解析的 dict"""
    r = step.get("result")
    if isinstance(r, str):
        try:
            return json.loads(r)
        except (json.JSONDecodeError, TypeError):
            return {}
    return r if isinstance(r, dict) else {}


def _generate_smart_test_report(
    report_task_id: int,
    workflow_task_id: int,
    api_id: int,
    project_id: int,
    env_id: Optional[int],
    pipeline_steps: list,
):
    """生成智能测试综合报告 — 汇总所有步骤的结果并用 AI 生成分析"""
    from database.connection import SessionLocal, get_db_session

    db = SessionLocal()
    try:
        task_repo = AiTaskRepository(db)
        log_repo = AiAgentLogRepository(db)

        task_repo.update_status(report_task_id, "running")
        log_repo.create_log(report_task_id, "result-analyzer", "开始生成综合测试报告", status="running")

        # 收集各步骤结果
        step_results = {}
        for s in pipeline_steps:
            step_results[s["key"]] = {
                "status": s.get("status"),
                "task_id": s.get("task_id"),
                "message": s.get("message"),
                "result": s.get("result"),
            }

        report_data = {
            "workflow_task_id": workflow_task_id,
            "api_id": api_id,
            "project_id": project_id,
            "env_id": env_id,
            "steps": step_results,
        }

        # 如果有执行和分析结果，调用 AI 生成综合分析
        analysis_text = ""
        quality_score = 0
        try:
            with get_db_session() as _db:
                _cfg = AiConfigRepository(_db).get_config()

            if _cfg and _cfg.get("api_key"):
                model = _create_direct_model(
                    api_key=_cfg["api_key"],
                    model_name=_cfg.get("model", "claude-sonnet-4-6"),
                    base_url=_cfg.get("base_url", ""),
                    provider=_cfg.get("provider", "ANTHROPIC"),
                )
                from langchain_core.messages import SystemMessage, HumanMessage

                # 构建报告上下文
                context_parts = [f"# 智能测试报告\n\n## 项目配置\n- API ID: {api_id}\n- 项目 ID: {project_id}\n- 环境 ID: {env_id or '未指定'}\n"]

                # 用例生成结果
                cases_step = step_results.get("generate_cases", {})
                cases_result = _get_step_result(cases_step)
                if cases_step.get("status") == "completed" and cases_result:
                    test_cases = cases_result.get("test_cases", [])
                    context_parts.append(f"\n## 测试用例生成\n- 状态: 完成\n- 生成数量: {len(test_cases)} 个")
                    if test_cases:
                        context_parts.append("- 用例列表:")
                        for tc in test_cases[:10]:
                            context_parts.append(f"  - {tc.get('name', '未命名')} (优先级: {tc.get('priority', 'N/A')})")

                # 数据生成结果
                data_step = step_results.get("generate_data", {})
                data_result = _get_step_result(data_step)
                if data_step.get("status") == "completed" and data_result:
                    test_data = data_result.get("test_data", [])
                    context_parts.append(f"\n## 测试数据生成\n- 状态: 完成\n- 生成数量: {len(test_data)} 条")

                # 执行结果
                execute_step = step_results.get("execute", {})
                execute_result = _get_step_result(execute_step)
                if execute_step.get("status") == "completed" and execute_result:
                    summary = execute_result.get("summary", {})
                    context_parts.append(f"\n## 测试执行\n- 状态: 完成\n- 总数: {summary.get('total', 0)}\n- 通过: {summary.get('passed', 0)}\n- 失败: {summary.get('failed', 0)}\n- 通过率: {summary.get('pass_rate', 0)}%")
                    quality_score = summary.get('pass_rate', 0)

                # 分析结果
                analyze_step = step_results.get("analyze", {})
                analyze_result = _get_step_result(analyze_step)
                if analyze_step.get("status") == "completed" and analyze_result:
                    analysis = analyze_result.get("analysis", analyze_result)
                    if isinstance(analysis, dict):
                        context_parts.append(f"\n## AI 分析\n- 质量评分: {analysis.get('quality_score', 'N/A')}")
                        if analysis.get("summary"):
                            context_parts.append(f"- 总结: {analysis['summary']}")
                    else:
                        context_parts.append(f"\n## AI 分析\n{analysis}")

                context = "\n".join(context_parts)

                prompt = f"""你是一个测试报告生成专家。请根据以下智能测试结果，生成一份结构化的综合测试报告。

{context}

请以 JSON 格式输出报告，包含以下字段：
- title: 报告标题
- summary: 总体概述（2-3句话）
- test_case_summary: 测试用例统计
- execution_summary: 执行结果统计（如果有执行）
- quality_assessment: 质量评估与建议
- conclusion: 总结

请确保 JSON 的字符串使用双引号。"""

                result = model.invoke([
                    SystemMessage(content="你是一个专业的测试报告生成专家，输出简洁、数据驱动的报告。请用中文回复。"),
                    HumanMessage(content=prompt),
                ])
                content = result.content if hasattr(result, 'content') else result["messages"][-1].content
                parsed = _extract_json_from_content(content)
                if parsed:
                    analysis_text = parsed
        except Exception as e:
            logger.warning(f"AI 报告生成失败: {e}")

        report_output = {
            "report_type": "smart_test_comprehensive",
            "generated_at": time.strftime("%Y-%m-%d %H:%M:%S"),
            "project_id": project_id,
            "api_id": api_id,
            "pipeline_summary": {
                "total_steps": len(pipeline_steps),
                "completed": sum(1 for s in pipeline_steps if s["status"] == "completed"),
                "failed": sum(1 for s in pipeline_steps if s["status"] == "failed"),
                "skipped": sum(1 for s in pipeline_steps if s["status"] == "skipped"),
            },
            "quality_score": quality_score,
            "ai_analysis": analysis_text,
        }

        task_repo.update_status(report_task_id, "completed", report_output)
        log_repo.create_log(report_task_id, "result-analyzer", "综合测试报告生成完成", status="completed")
        logger.info(f"智能测试报告生成完成: report_task_id={report_task_id}")
    except Exception as e:
        logger.error(f"报告生成失败: {e}", exc_info=True)
        task_repo.update_status(report_task_id, "failed", error_message=str(e))
    finally:
        db.close()


def execute_smart_test(workflow_task_id: int, api_id: int, project_id: int, env_id: Optional[int]):
    """智能编排入口 — 自动检测状态、动态编排 pipeline、逐步骤执行"""
    from database.connection import SessionLocal

    logger.info(f"智能编排开始: workflow_task_id={workflow_task_id}, api_id={api_id}, project_id={project_id}")

    db = SessionLocal()
    try:
        task_repo = AiTaskRepository(db)
        log_repo = AiAgentLogRepository(db)

        task_repo.update_status(workflow_task_id, "running")
        log_repo.create_log(workflow_task_id, "orchestrator", "🧪 开始智能测试全流程编排", status="running")

        # ── 构建全流程 pipeline ──
        # 始终执行：生成用例 → 生成测试数据 → (如果有环境)执行测试 + 分析 → 输出报告
        steps = []
        steps.append({"name": "生成测试用例", "key": "generate_cases", "status": "pending", "agent": "test-case-designer", "task_id": None, "message": ""})
        steps.append({"name": "生成测试数据", "key": "generate_data", "status": "pending", "agent": "test-data-generator", "task_id": None, "message": ""})
        if env_id:
            steps.append({"name": "执行测试", "key": "execute", "status": "pending", "agent": "executor", "task_id": None, "message": ""})
            steps.append({"name": "分析结果", "key": "analyze", "status": "pending", "agent": "result-analyzer", "task_id": None, "message": ""})
        steps.append({"name": "生成测试报告", "key": "report", "status": "pending", "agent": "result-analyzer", "task_id": None, "message": ""})

        _update_smart_test_progress(task_repo, workflow_task_id, steps, "orchestrator", f"编排计划: {len(steps)} 个步骤")
        log_repo.create_log(workflow_task_id, "orchestrator", f"编排计划: {' → '.join(s['name'] for s in steps)}", status="completed")
        db.commit()
    finally:
        db.close()

    # ── Phase 2: 逐步骤执行 ──
    for idx, step in enumerate(steps):
        # 跳过因前置步骤失败而被标记为跳过或已完成的步骤
        if step.get("status") in ("skipped", "completed"):
            continue

        sub_task_id = None
        step["status"] = "running"
        step_pct = int((idx / len(steps)) * 100)

        db = SessionLocal()
        try:
            task_repo = AiTaskRepository(db)
            log_repo = AiAgentLogRepository(db)

            # 创建子任务
            sub_task_type = _step_to_task_type(step["key"])
            input_data = _step_to_input(step["key"], api_id, project_id, env_id)
            sub_task_id = task_repo.create_task(sub_task_type, input_data, project_id, api_id)
            step["task_id"] = sub_task_id

            _update_smart_test_progress(task_repo, workflow_task_id, steps, step["agent"], f"⏳ {step['name']} (任务 #{sub_task_id})", step_pct)
            log_repo.create_log(workflow_task_id, "orchestrator", f"创建工作流步骤: {step['name']} → 子任务 #{sub_task_id}", status="running")
            db.commit()
        finally:
            db.close()

        # 执行子任务（它们各自管理自己的 DB session）
        logger.info(f"执行步骤 [{step['name']}]: sub_task_id={sub_task_id}")
        try:
            if step["key"] == "generate_cases" and sub_task_id:
                execute_test_case_generation(sub_task_id, api_id, project_id)
            elif step["key"] == "generate_data" and sub_task_id:
                # 获取刚生成的用例 ID
                db2 = SessionLocal()
                try:
                    case_repo = TestCaseRepository(db2)
                    fresh_cases = case_repo.get_cases_by_api(api_id)
                    case_ids = [c["id"] for c in fresh_cases if c.get("enabled", True)]
                    logger.info(f"生成测试数据: case_ids={case_ids}")
                finally:
                    db2.close()

                if case_ids:
                    execute_test_data_generation(sub_task_id, case_ids, project_id)
                else:
                    step["status"] = "skipped"
                    step["message"] = "没有可用的测试用例"
            elif step["key"] == "execute" and sub_task_id and env_id:
                # 获取用例（包括刚生成的）
                db2 = SessionLocal()
                try:
                    case_repo = TestCaseRepository(db2)
                    fresh_cases = case_repo.get_cases_by_api(api_id)
                    enabled_ids = [c["id"] for c in fresh_cases if c.get("enabled", True)]
                finally:
                    db2.close()

                if enabled_ids:
                    from models.schemas import AiExecutionRequest
                    req = AiExecutionRequest(case_ids=enabled_ids, env_id=env_id, project_id=project_id, api_id=api_id)
                    execute_test_run(sub_task_id, req)
                else:
                    step["status"] = "skipped"
                    step["message"] = "没有已启用的测试用例"
            elif step["key"] == "analyze" and sub_task_id:
                # 找最近一次执行批次
                db2 = SessionLocal()
                try:
                    result_repo = TestResultRepository(db2)
                    # 查找最近一次 run 记录
                    sql = text("SELECT id FROM test_run WHERE target_id = :api_id ORDER BY id DESC LIMIT 1")
                    row = db2.execute(sql, {"api_id": api_id}).fetchone()
                    last_run_id = dict(row._mapping)["id"] if row else None
                finally:
                    db2.close()

                if last_run_id:
                    execute_execution_analysis(sub_task_id, last_run_id)
                else:
                    step["status"] = "skipped"
                    step["message"] = "没有执行记录可分析"
            elif step["key"] == "report" and sub_task_id:
                _generate_smart_test_report(sub_task_id, workflow_task_id, api_id, project_id, env_id, steps)
        except Exception as e:
            logger.error(f"步骤 [{step['name']}] 执行失败: {e}", exc_info=True)
            step["status"] = "failed"
            step["message"] = str(e)

        # 检查子任务结果
        db = SessionLocal()
        try:
            task_repo = AiTaskRepository(db)
            sub_task = task_repo.get_task(sub_task_id) if sub_task_id else None
            if sub_task and sub_task["status"] == "completed":
                step["status"] = "completed"
                step["result"] = sub_task.get("output_json")
                step["message"] = "完成"
                logger.info(f"步骤 [{step['name']}] 完成")
            elif step["status"] not in ("failed", "skipped"):
                step["status"] = "failed"
                step["message"] = sub_task.get("error_message", "失败") if sub_task else "子任务不存在"
                logger.warning(f"步骤 [{step['name']}] 失败: {step['message']}")

            _update_smart_test_progress(task_repo, workflow_task_id, steps, step["agent"], f"{'✅' if step['status']=='completed' else '❌'} {step['name']}: {step['message']}", step_pct + int(100 / len(steps)))
            log_repo.create_log(workflow_task_id, "orchestrator", f"步骤 [{step['name']}] {'✅ 完成' if step['status']=='completed' else '❌ 失败'}", status="completed" if step['status']=='completed' else "failed")
            db.commit()
        finally:
            db.close()

        if step["status"] == "failed":
            logger.warning(f"步骤 [{step['name']}] 失败")
            if step["key"] != "report":
                # 跳过剩余非报告步骤，但报告步骤仍然执行
                for s in steps[idx+1:]:
                    if s["key"] != "report":
                        s["status"] = "skipped"
                        s["message"] = "前置步骤失败"

    # ── Phase 3: 汇总结果 ──
    db = SessionLocal()
    try:
        task_repo = AiTaskRepository(db)
        all_ok = all(s["status"] == "completed" for s in steps)
        final_status = "completed"
        if all_ok:
            final_message = "全部步骤完成 ✅"
        else:
            completed = sum(1 for s in steps if s["status"] == "completed")
            final_message = f"{completed}/{len(steps)} 步骤完成"

        _update_smart_test_progress(task_repo, workflow_task_id, steps, "orchestrator", final_message, 100)
        task_repo.update_status(workflow_task_id, final_status, {
            "steps": steps,
            "pipeline_status": "all_completed" if all_ok else "partial",
        })
        logger.info(f"智能编排完成: workflow_task_id={workflow_task_id}, status={final_status}")
    finally:
        db.close()


def _safe_load_json_from_str(raw: Any, default: Any = None) -> Any:
    """Safely parse a JSON string from DB."""
    if raw is None:
        return default if default is not None else {}
    if isinstance(raw, (dict, list)):
        return raw
    if isinstance(raw, str):
        if not raw.strip():
            return default if default is not None else {}
        try:
            return json.loads(raw)
        except (json.JSONDecodeError, TypeError):
            return default if default is not None else {}
    return default if default is not None else {}


def _to_task_response(task: dict) -> AiTaskResponse:
    """将数据库任务记录转为响应模型"""
    if task.get("input_json") and isinstance(task["input_json"], str):
        task["input_json"] = json.loads(task["input_json"])
    if task.get("output_json") and isinstance(task["output_json"], str):
        task["output_json"] = json.loads(task["output_json"])
    return AiTaskResponse(**task)


@router.post("/generate-cases", response_model=AiTaskResponse)
async def generate_test_cases(
    request: TestCaseGenerationRequest,
    db: Session = Depends(get_db)
):
    """生成测试用例"""
    task_repo = AiTaskRepository(db)

    task_id = task_repo.create_task(
        task_type="test_case_generation",
        input_json=request.model_dump(),
        project_id=request.project_id,
        api_id=request.api_id
    )

    asyncio.create_task(
        _run_task_in_thread(execute_test_case_generation, task_id, request.api_id, request.project_id)
    )

    return _to_task_response(task_repo.get_task(task_id))


@router.post("/generate-data", response_model=AiTaskResponse)
async def generate_test_data(
    request: TestDataGenerationRequest,
    db: Session = Depends(get_db)
):
    """生成测试数据"""
    task_repo = AiTaskRepository(db)

    task_id = task_repo.create_task(
        task_type="test_data_generation",
        input_json=request.model_dump(),
        project_id=request.project_id
    )

    asyncio.create_task(
        _run_task_in_thread(execute_test_data_generation, task_id, request.case_ids, request.project_id)
    )

    return _to_task_response(task_repo.get_task(task_id))


@router.post("/analyze/{run_id}", response_model=AiTaskResponse)
async def analyze_execution(
    run_id: int,
    db: Session = Depends(get_db)
):
    """分析执行结果"""
    task_repo = AiTaskRepository(db)

    task_id = task_repo.create_task(
        task_type="execution_analysis",
        input_json={"run_id": run_id}
    )

    asyncio.create_task(
        _run_task_in_thread(execute_execution_analysis, task_id, run_id)
    )

    return _to_task_response(task_repo.get_task(task_id))


@router.post("/execute", response_model=ExecuteResponse)
async def execute_ai_test(
    request: AiExecutionRequest,
    db: Session = Depends(get_db)
):
    """AI 驱动测试执行"""
    task_repo = AiTaskRepository(db)

    task_id = task_repo.create_task(
        task_type="execution",
        input_json=request.model_dump(),
        project_id=request.project_id,
        api_id=request.api_id
    )

    asyncio.create_task(
        _run_task_in_thread(execute_test_run, task_id, request)
    )

    return ExecuteResponse(
        task_id=task_id,
        status="pending",
        message="AI 测试执行任务已创建"
    )


@router.post("/smart-test", response_model=AiTaskResponse)
async def smart_test(
    request: SmartTestRequest,
    db: Session = Depends(get_db)
):
    """一键智能测试 — 自动编排完整的测试工作流"""
    task_repo = AiTaskRepository(db)

    task_id = task_repo.create_task(
        task_type="smart_test",
        input_json=request.model_dump(),
        project_id=request.project_id,
        api_id=request.api_id
    )

    asyncio.create_task(
        _run_task_in_thread(execute_smart_test, task_id, request.api_id, request.project_id, request.env_id)
    )

    return _to_task_response(task_repo.get_task(task_id))


# ── 批量端点 ──────────────────────────────────


@router.post("/batch/generate-cases", response_model=BatchTasksResponse)
async def batch_generate_cases(
    request: BatchGenerateCasesRequest,
    db: Session = Depends(get_db),
):
    """为多个 API 同时生成测试用例"""
    task_repo = AiTaskRepository(db)
    task_items = []

    for api_id in request.api_ids:
        task_id = task_repo.create_task(
            task_type="test_case_generation",
            input_json={"api_id": api_id, "project_id": request.project_id},
            project_id=request.project_id,
            api_id=api_id,
        )
        asyncio.create_task(
            _run_task_in_thread(execute_test_case_generation, task_id, api_id, request.project_id)
        )
        task_items.append(BatchTaskItem(task_id=task_id, api_id=api_id, status="pending"))

    return BatchTasksResponse(tasks=task_items)


@router.post("/batch/execute", response_model=BatchTasksResponse)
async def batch_execute(
    request: BatchExecuteRequest,
    db: Session = Depends(get_db),
):
    """为多个 API 同时创建 AI 测试执行任务"""
    from database.repositories import TestCaseRepository

    task_repo = AiTaskRepository(db)
    case_repo = TestCaseRepository(db)
    task_items = []

    for api_id in request.api_ids:
        # 获取该 API 下已启用的用例
        cases = case_repo.get_cases_by_api(api_id)
        enabled_ids = [c["id"] for c in cases if c.get("enabled", False)]
        if not enabled_ids:
            continue

        ai_request = AiExecutionRequest(
            case_ids=enabled_ids,
            env_id=request.env_id,
            project_id=request.project_id,
            api_id=api_id,
        )

        task_id = task_repo.create_task(
            task_type="execution",
            input_json=ai_request.model_dump(),
            project_id=request.project_id,
            api_id=api_id,
        )
        asyncio.create_task(
            _run_task_in_thread(execute_test_run, task_id, ai_request)
        )
        task_items.append(BatchTaskItem(task_id=task_id, api_id=api_id, status="pending"))

    return BatchTasksResponse(tasks=task_items)


@router.get("/tasks/{task_id}", response_model=AiTaskResponse)
async def get_task(task_id: int, db: Session = Depends(get_db)):
    """获取任务状态"""
    task_repo = AiTaskRepository(db)
    task = task_repo.get_task(task_id)
    if not task:
        raise HTTPException(status_code=404, detail="任务不存在")
    return _to_task_response(task)


@router.get("/tasks/{task_id}/logs", response_model=List[AiAgentLogResponse])
async def get_task_logs(task_id: int, db: Session = Depends(get_db)):
    """获取任务日志"""
    log_repo = AiAgentLogRepository(db)
    logs = log_repo.get_logs_by_task(task_id)

    return [AiAgentLogResponse(**log) for log in logs]
