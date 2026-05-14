"""Pydantic models for request/response"""

from pydantic import BaseModel, Field
from typing import Optional, List, Any, Dict
from datetime import datetime
from enum import Enum


class TaskType(str, Enum):
    TEST_CASE_GENERATION = "test_case_generation"
    TEST_DATA_GENERATION = "test_data_generation"
    EXECUTION_ANALYSIS = "execution_analysis"


class TaskStatus(str, Enum):
    PENDING = "pending"
    RUNNING = "running"
    COMPLETED = "completed"
    FAILED = "failed"
    CANCELLED = "cancelled"


class TestCaseGenerationRequest(BaseModel):
    """测试用例生成请求"""
    api_id: int = Field(..., description="API 接口 ID")
    project_id: int = Field(..., description="项目 ID")


class TestDataGenerationRequest(BaseModel):
    """测试数据生成请求"""
    case_ids: List[int] = Field(..., description="测试用例 ID 列表")
    project_id: int = Field(..., description="项目 ID")


class ExecutionAnalysisRequest(BaseModel):
    """执行分析请求"""
    run_id: int = Field(..., description="执行批次 ID")


class ApiEndpointInfo(BaseModel):
    """API 接口信息"""
    id: int
    project_id: int
    module_id: Optional[int] = None
    name: str
    method: str
    path: str
    description: Optional[str] = None
    request_schema_json: Optional[str] = None
    response_schema_json: Optional[str] = None


class TestCaseInfo(BaseModel):
    """测试用例信息"""
    id: int
    api_id: int
    name: str
    case_type: str
    priority: str
    enabled: bool
    request_headers_json: Optional[str] = None
    request_params_json: Optional[str] = None
    request_body_json: Optional[str] = None
    expected_status: int
    assert_rules_json: Optional[str] = None
    description: Optional[str] = None


class AiTaskResponse(BaseModel):
    """AI 任务响应"""
    id: int
    task_type: str
    status: str
    input_json: Optional[Any] = None
    output_json: Optional[Any] = None
    error_message: Optional[str] = None
    project_id: Optional[int] = None
    api_id: Optional[int] = None
    created_by: Optional[int] = None
    started_at: Optional[datetime] = None
    finished_at: Optional[datetime] = None
    created_at: datetime


class AiAgentLogResponse(BaseModel):
    """AI Agent 日志响应"""
    id: int
    task_id: int
    agent_name: str
    action: Optional[str] = None
    input_text: Optional[str] = None
    output_text: Optional[str] = None
    duration_ms: Optional[int] = None
    status: Optional[str] = None
    created_at: datetime


class GenerateCasesResponse(BaseModel):
    """测试用例生成响应"""
    task_id: int
    status: str
    message: str = "任务已创建"


class GenerateDataResponse(BaseModel):
    """测试数据生成响应"""
    task_id: int
    status: str
    message: str = "任务已创建"


class AnalysisResponse(BaseModel):
    """执行分析响应"""
    task_id: int
    status: str
    message: str = "任务已创建"


class ReviewResult(BaseModel):
    """审核结果"""
    passed: bool
    cases: Optional[List[Dict[str, Any]]] = None
    reasons: Optional[List[str]] = None
    suggestions: Optional[List[str]] = None


class ReviewDataResult(BaseModel):
    """测试数据审核结果"""
    passed: bool
    data: Optional[List[Dict[str, Any]]] = None
    reasons: Optional[List[str]] = None
    suggestions: Optional[List[str]] = None
