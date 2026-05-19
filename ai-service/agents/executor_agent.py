"""AI-driven test execution agent.

Handles: reading test cases & environment config -> making HTTP requests ->
evaluating assertions -> writing results -> generating AI analysis.
"""

import asyncio
import json
import time
import logging
from typing import Any, Dict, List, Optional, Tuple

import httpx

logger = logging.getLogger(__name__)


def resolve_variables(
    template: Any,
    variables: Dict[str, Any]
) -> Any:
    """Resolve {{var}} placeholders in a value using provided variables dict."""
    if isinstance(template, str):
        result = template
        for key, val in variables.items():
            placeholder = "{{" + key + "}}"
            if placeholder in result:
                result = result.replace(placeholder, str(val))
        return result
    elif isinstance(template, dict):
        return {k: resolve_variables(v, variables) for k, v in template.items()}
    elif isinstance(template, list):
        return [resolve_variables(item, variables) for item in template]
    return template


def evaluate_assertions(
    actual_status: int,
    response_body: str,
    response_headers: Dict[str, str],
    response_time_ms: int,
    expected_status: int,
    assert_rules: List[Dict[str, Any]],
) -> Tuple[bool, Optional[str]]:
    """Evaluate assertion rules against the actual response.

    Returns (passed: bool, fail_reason: Optional[str]).
    """
    # 1. Check expected status
    if actual_status != expected_status:
        return False, f"状态码不匹配: 期望 {expected_status}, 实际 {actual_status}"

    # 2. Evaluate assert rules
    for rule in assert_rules:
        rule_type = rule.get("type", "STATUS_EQUALS")
        expected = rule.get("expected")

        if rule_type == "STATUS_EQUALS":
            if actual_status != int(expected):
                return False, f"状态码断言失败: 期望 {expected}, 实际 {actual_status}"

        elif rule_type == "BODY_CONTAINS":
            if str(expected) not in response_body:
                return False, f"响应体不包含预期内容: {expected}"

        elif rule_type == "BODY_NOT_CONTAINS":
            if str(expected) in response_body:
                return False, f"响应体包含不应出现的内容: {expected}"

        elif rule_type == "HEADER_EXISTS":
            header_key = expected
            if header_key not in response_headers:
                return False, f"缺少响应头: {header_key}"

        elif rule_type == "JSON_PATH":
            path = rule.get("path", "")
            expected_val = rule.get("expected")
            try:
                body_json = json.loads(response_body)
                actual_val = body_json
                for part in path.split("."):
                    if isinstance(actual_val, dict):
                        actual_val = actual_val.get(part)
                    elif isinstance(actual_val, list):
                        try:
                            actual_val = actual_val[int(part)]
                        except (ValueError, IndexError):
                            actual_val = None
                    else:
                        actual_val = None
                        break
                if actual_val != expected_val:
                    return False, f"JSON 路径 '{path}' 断言失败: 期望 {expected_val}, 实际 {actual_val}"
            except (json.JSONDecodeError, KeyError, IndexError, TypeError) as e:
                return False, f"JSON 路径断言解析失败: {e}"

        elif rule_type == "RESPONSE_TIME_LT":
            threshold = int(expected)
            if response_time_ms >= threshold:
                return False, f"响应时间超限: {response_time_ms}ms >= {threshold}ms"

        elif rule_type == "RESPONSE_TIME_GT":
            threshold = int(expected)
            if response_time_ms <= threshold:
                return False, f"响应时间低于预期: {response_time_ms}ms <= {threshold}ms"

    return True, None


def execute_single_case(
    case: Dict[str, Any],
    base_url: str,
    env_headers: Dict[str, str],
    variables: Dict[str, Any],
    timeout_ms: int,
) -> Dict[str, Any]:
    """Execute a single test case and return the result.

    Returns:
        dict with keys: case_id, passed, actual_status, response_body,
                        response_headers, response_time_ms, fail_reason
    """
    path = case.get("api_path", "")
    method = case.get("api_method", "GET")
    case_id = case["id"]

    # Load raw request data first
    case_headers_raw = _safe_load_json(case.get("request_headers_json"), {})
    params_raw = _safe_load_json(case.get("request_params_json"), {})
    body_raw = case.get("request_body_json")

    # Resolve path params like {id} from params, then remove from query params
    import re
    path_template = path.lstrip("/")
    path_params_keys = set(m.group(1) for m in re.finditer(r"\{(\w+)\}", path_template))
    resolved_path = path_template
    if isinstance(params_raw, dict):
        for key in list(path_params_keys):
            val = params_raw.pop(key, None)
            if val is None:
                val = variables.get(key)
            if val is not None:
                import urllib.parse
                resolved_path = resolved_path.replace("{" + key + "}", urllib.parse.quote(str(val), safe=""))

    url = base_url.rstrip("/") + "/" + resolved_path

    # Resolve query params (path params already removed)
    params = resolve_variables(params_raw, variables)

    # Resolve headers (case headers override env headers)
    merged_headers = {**env_headers}
    for k, v in case_headers_raw.items():
        merged_headers[k] = resolve_variables(str(v), variables)
    merged_headers = resolve_variables(merged_headers, variables)

    # Resolve body
    body = None
    if body_raw:
        parsed_body = _safe_load_json(body_raw, body_raw)
        body = resolve_variables(parsed_body, variables)

    expected_status = case.get("expected_status", 200)
    assert_rules_raw = case.get("assert_rules_json")
    assert_rules = _safe_load_json(assert_rules_raw, [])

    # Determine content-type header
    content_type = merged_headers.get("Content-Type", merged_headers.get("content-type", "application/json"))

    # Execute
    start_time = time.time()
    fail_reason = None
    actual_status = 0
    response_body_str = ""
    response_headers_dict: Dict[str, str] = {}
    response_time = 0

    try:
        with httpx.Client(timeout=httpx.Timeout(timeout_ms / 1000.0)) as client:
            response = client.request(
                method=method,
                url=url,
                headers=merged_headers,
                params=params,
                json=body if content_type.startswith("application/json") else None,
                content=json.dumps(body, ensure_ascii=False).encode() if body and not content_type.startswith("application/json") else None,
            )
            actual_status = response.status_code
            response_headers_dict = dict(response.headers)
            response_body_str = response.text
            response_time = int((time.time() - start_time) * 1000)

            passed, fail_reason = evaluate_assertions(
                actual_status=actual_status,
                response_body=response_body_str,
                response_headers=response_headers_dict,
                response_time_ms=response_time,
                expected_status=expected_status,
                assert_rules=assert_rules,
            )
    except httpx.TimeoutException:
        actual_status = 0
        response_time = int((time.time() - start_time) * 1000)
        passed = False
        fail_reason = f"请求超时 (>{timeout_ms}ms)"
    except httpx.ConnectError as e:
        actual_status = 0
        response_time = int((time.time() - start_time) * 1000)
        passed = False
        fail_reason = f"连接失败: {e}"
    except Exception as e:
        actual_status = 0
        response_time = int((time.time() - start_time) * 1000)
        passed = False
        fail_reason = f"请求异常: {e}"

    return {
        "case_id": case_id,
        "case_name": case.get("name", "未知"),
        "passed": passed,
        "actual_status": actual_status,
        "response_body": response_body_str[:10000],  # truncate large bodies
        "response_headers_json": json.dumps(response_headers_dict, ensure_ascii=False),
        "response_time_ms": response_time,
        "fail_reason": fail_reason,
        "expected_status": expected_status,
        "assert_rules_json": json.dumps(assert_rules, ensure_ascii=False),
        "request_headers_json": json.dumps(merged_headers, ensure_ascii=False),
        "request_body": json.dumps(body, ensure_ascii=False) if body else None,
    }


def execute_cases_batch(
    cases: List[Dict[str, Any]],
    base_url: str,
    env_headers: Dict[str, str],
    variables: Dict[str, Any],
    timeout_ms: int = 5000,
) -> List[Dict[str, Any]]:
    """Execute a batch of test cases sequentially.

    Returns list of result dicts (same format as execute_single_case).
    """
    results = []
    for case in cases:
        logger.info(f"Executing case #{case['id']}: {case.get('name', '')}")
        result = execute_single_case(case, base_url, env_headers, variables, timeout_ms)
        results.append(result)
        logger.info(f"  -> {'PASS' if result['passed'] else 'FAIL'} ({result['response_time_ms']}ms)")
    return results


def _safe_load_json(raw: Any, default: Any = None) -> Any:
    """Safely parse a JSON string, returning default on failure."""
    if raw is None:
        return default if default is not None else {}
    if isinstance(raw, (dict, list)):
        return raw
    if isinstance(raw, str):
        try:
            return json.loads(raw)
        except (json.JSONDecodeError, TypeError):
            return default if default is not None else raw
    return default if default is not None else {}


# ──────────────────────────────────────────────
# Async / concurrent versions for parallel execution
# ──────────────────────────────────────────────


async def execute_single_case_async(
    case: Dict[str, Any],
    client: httpx.AsyncClient,
    base_url: str,
    env_headers: Dict[str, str],
    variables: Dict[str, Any],
    timeout_ms: int,
    semaphore: asyncio.Semaphore,
) -> Dict[str, Any]:
    """Execute a single test case asynchronously with semaphore concurrency control."""
    path = case.get("api_path", "")
    method = case.get("api_method", "GET")
    case_id = case["id"]

    # Load raw request data
    case_headers_raw = _safe_load_json(case.get("request_headers_json"), {})
    params_raw = _safe_load_json(case.get("request_params_json"), {})
    body_raw = case.get("request_body_json")

    # Resolve path params
    import re
    path_template = path.lstrip("/")
    path_params_keys = set(m.group(1) for m in re.finditer(r"\{(\w+)\}", path_template))
    resolved_path = path_template
    if isinstance(params_raw, dict):
        for key in list(path_params_keys):
            val = params_raw.pop(key, None)
            if val is None:
                val = variables.get(key)
            if val is not None:
                import urllib.parse
                resolved_path = resolved_path.replace("{" + key + "}", urllib.parse.quote(str(val), safe=""))

    url = base_url.rstrip("/") + "/" + resolved_path

    params = resolve_variables(params_raw, variables)

    merged_headers = {**env_headers}
    for k, v in case_headers_raw.items():
        merged_headers[k] = resolve_variables(str(v), variables)
    merged_headers = resolve_variables(merged_headers, variables)

    body = None
    if body_raw:
        parsed_body = _safe_load_json(body_raw, body_raw)
        body = resolve_variables(parsed_body, variables)

    expected_status = case.get("expected_status", 200)
    assert_rules = _safe_load_json(case.get("assert_rules_json"), [])

    content_type = merged_headers.get("Content-Type", merged_headers.get("content-type", "application/json"))

    async with semaphore:
        start_time = time.time()
        fail_reason = None
        actual_status = 0
        response_body_str = ""
        response_headers_dict: Dict[str, str] = {}
        response_time = 0
        passed = False

        try:
            response = await client.request(
                method=method,
                url=url,
                headers=merged_headers,
                params=params,
                json=body if content_type.startswith("application/json") else None,
                content=json.dumps(body, ensure_ascii=False).encode() if body and not content_type.startswith("application/json") else None,
            )
            actual_status = response.status_code
            response_headers_dict = dict(response.headers)
            response_body_str = response.text
            response_time = int((time.time() - start_time) * 1000)

            passed, fail_reason = evaluate_assertions(
                actual_status=actual_status,
                response_body=response_body_str,
                response_headers=response_headers_dict,
                response_time_ms=response_time,
                expected_status=expected_status,
                assert_rules=assert_rules,
            )
        except httpx.TimeoutException:
            response_time = int((time.time() - start_time) * 1000)
            fail_reason = f"请求超时 (>{timeout_ms}ms)"
        except httpx.ConnectError as e:
            response_time = int((time.time() - start_time) * 1000)
            fail_reason = f"连接失败: {e}"
        except Exception as e:
            response_time = int((time.time() - start_time) * 1000)
            fail_reason = f"请求异常: {e}"

    return {
        "case_id": case_id,
        "case_name": case.get("name", "未知"),
        "passed": passed,
        "actual_status": actual_status,
        "response_body": response_body_str[:10000],
        "response_headers_json": json.dumps(response_headers_dict, ensure_ascii=False),
        "response_time_ms": response_time,
        "fail_reason": fail_reason,
        "expected_status": expected_status,
        "assert_rules_json": json.dumps(assert_rules, ensure_ascii=False),
        "request_headers_json": json.dumps(merged_headers, ensure_ascii=False),
        "request_body": json.dumps(body, ensure_ascii=False) if body else None,
    }


async def execute_cases_batch_async(
    cases: List[Dict[str, Any]],
    base_url: str,
    env_headers: Dict[str, str],
    variables: Dict[str, Any],
    timeout_ms: int = 5000,
    max_concurrency: int = 20,
) -> List[Dict[str, Any]]:
    """Execute test cases in parallel with controlled concurrency.

    Uses httpx.AsyncClient and asyncio.gather for concurrent execution.
    max_concurrency controls how many requests run simultaneously.
    """
    semaphore = asyncio.Semaphore(max_concurrency)
    async with httpx.AsyncClient(timeout=httpx.Timeout(timeout_ms / 1000.0)) as client:
        tasks = [
            execute_single_case_async(case, client, base_url, env_headers, variables, timeout_ms, semaphore)
            for case in cases
        ]
        results = await asyncio.gather(*tasks)
    return results
