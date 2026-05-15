"""Database repositories for data access"""

from sqlalchemy.orm import Session
from sqlalchemy import text
from typing import Optional, List, Dict, Any
from datetime import datetime
import json


class AiTaskRepository:
    """AI 任务仓库"""

    def __init__(self, db: Session):
        self.db = db

    def create_task(
        self,
        task_type: str,
        input_json: Dict[str, Any],
        project_id: Optional[int] = None,
        api_id: Optional[int] = None,
        created_by: Optional[int] = None
    ) -> int:
        """创建 AI 任务"""
        sql = text("""
            INSERT INTO ai_agent_task (task_type, status, input_json, project_id, api_id, created_by, created_at, updated_at)
            VALUES (:task_type, 'pending', :input_json, :project_id, :api_id, :created_by, NOW(), NOW())
        """)
        result = self.db.execute(sql, {
            "task_type": task_type,
            "input_json": json.dumps(input_json, ensure_ascii=False),
            "project_id": project_id,
            "api_id": api_id,
            "created_by": created_by
        })
        self.db.commit()
        return result.lastrowid

    def update_status(
        self,
        task_id: int,
        status: str,
        output_json: Optional[Dict[str, Any]] = None,
        error_message: Optional[str] = None
    ):
        """更新任务状态"""
        sql = text("""
            UPDATE ai_agent_task
            SET status = :status,
                output_json = :output_json,
                error_message = :error_message,
                started_at = CASE WHEN :status = 'running' THEN NOW() ELSE started_at END,
                finished_at = CASE WHEN :status IN ('completed', 'failed') THEN NOW() ELSE finished_at END,
                updated_at = NOW()
            WHERE id = :task_id
        """)
        self.db.execute(sql, {
            "task_id": task_id,
            "status": status,
            "output_json": json.dumps(output_json, ensure_ascii=False) if output_json else None,
            "error_message": error_message
        })
        self.db.commit()

    def update_output(self, task_id: int, output_json: Dict[str, Any]):
        """更新任务的 output_json（不改变状态）"""
        sql = text("""
            UPDATE ai_agent_task
            SET output_json = :output_json, updated_at = NOW()
            WHERE id = :task_id
        """)
        self.db.execute(sql, {
            "task_id": task_id,
            "output_json": json.dumps(output_json, ensure_ascii=False),
        })
        self.db.commit()

    def get_task(self, task_id: int) -> Optional[Dict[str, Any]]:
        """获取任务"""
        sql = text("SELECT * FROM ai_agent_task WHERE id = :task_id")
        result = self.db.execute(sql, {"task_id": task_id}).fetchone()
        if result:
            return dict(result._mapping)
        return None

    def get_tasks_by_api(self, api_id: int, limit: int = 10) -> List[Dict[str, Any]]:
        """获取 API 相关的任务"""
        sql = text("""
            SELECT * FROM ai_agent_task
            WHERE api_id = :api_id
            ORDER BY created_at DESC
            LIMIT :limit
        """)
        results = self.db.execute(sql, {"api_id": api_id, "limit": limit}).fetchall()
        return [dict(row._mapping) for row in results]


class AiAgentLogRepository:
    """AI Agent 日志仓库"""

    def __init__(self, db: Session):
        self.db = db

    def create_log(
        self,
        task_id: int,
        agent_name: str,
        action: str,
        input_text: Optional[str] = None,
        output_text: Optional[str] = None,
        duration_ms: Optional[int] = None,
        status: Optional[str] = None
    ) -> int:
        """创建日志"""
        sql = text("""
            INSERT INTO ai_agent_log (task_id, agent_name, action, input_text, output_text, duration_ms, status, created_at)
            VALUES (:task_id, :agent_name, :action, :input_text, :output_text, :duration_ms, :status, NOW())
        """)
        result = self.db.execute(sql, {
            "task_id": task_id,
            "agent_name": agent_name,
            "action": action,
            "input_text": input_text,
            "output_text": output_text,
            "duration_ms": duration_ms,
            "status": status
        })
        self.db.commit()
        return result.lastrowid

    def get_logs_by_task(self, task_id: int) -> List[Dict[str, Any]]:
        """获取任务的所有日志"""
        sql = text("""
            SELECT * FROM ai_agent_log
            WHERE task_id = :task_id
            ORDER BY created_at ASC
        """)
        results = self.db.execute(sql, {"task_id": task_id}).fetchall()
        return [dict(row._mapping) for row in results]


class ApiEndpointRepository:
    """API 接口仓库"""

    def __init__(self, db: Session):
        self.db = db

    def get_endpoint(self, api_id: int) -> Optional[Dict[str, Any]]:
        """获取 API 接口"""
        sql = text("SELECT * FROM api_endpoint WHERE id = :api_id")
        result = self.db.execute(sql, {"api_id": api_id}).fetchone()
        if result:
            return dict(result._mapping)
        return None

    def get_endpoints_by_project(self, project_id: int) -> List[Dict[str, Any]]:
        """获取项目的所有接口"""
        sql = text("SELECT * FROM api_endpoint WHERE project_id = :project_id")
        results = self.db.execute(sql, {"project_id": project_id}).fetchall()
        return [dict(row._mapping) for row in results]


class TestCaseRepository:
    """测试用例仓库"""

    def __init__(self, db: Session):
        self.db = db

    def get_case(self, case_id: int) -> Optional[Dict[str, Any]]:
        """获取测试用例"""
        sql = text("SELECT * FROM test_case WHERE id = :case_id")
        result = self.db.execute(sql, {"case_id": case_id}).fetchone()
        if result:
            return dict(result._mapping)
        return None

    def get_cases_by_api(self, api_id: int) -> List[Dict[str, Any]]:
        """获取接口的所有用例"""
        sql = text("SELECT * FROM test_case WHERE api_id = :api_id")
        results = self.db.execute(sql, {"api_id": api_id}).fetchall()
        return [dict(row._mapping) for row in results]

    def get_cases_by_ids(self, case_ids: List[int]) -> List[Dict[str, Any]]:
        """批量获取用例"""
        if not case_ids:
            return []
        placeholders = ",".join([f":id_{i}" for i in range(len(case_ids))])
        sql = text(f"SELECT * FROM test_case WHERE id IN ({placeholders})")
        params = {f"id_{i}": cid for i, cid in enumerate(case_ids)}
        results = self.db.execute(sql, params).fetchall()
        return [dict(row._mapping) for row in results]

    def create_case(
        self,
        api_id: int,
        name: str,
        case_type: str,
        priority: str,
        request_headers_json: Optional[str] = None,
        request_params_json: Optional[str] = None,
        request_body_json: Optional[str] = None,
        expected_status: int = 200,
        assert_rules_json: Optional[str] = None,
        description: Optional[str] = None,
        ai_generated: bool = True,
        ai_task_id: Optional[int] = None,
        confidence_score: Optional[float] = None
    ) -> int:
        """创建测试用例"""
        sql = text("""
            INSERT INTO test_case (
                api_id, name, case_type, priority, enabled,
                request_headers_json, request_params_json, request_body_json,
                expected_status, assert_rules_json, description,
                ai_generated, ai_task_id, confidence_score,
                created_at, updated_at
            ) VALUES (
                :api_id, :name, :case_type, :priority, 1,
                :request_headers_json, :request_params_json, :request_body_json,
                :expected_status, :assert_rules_json, :description,
                :ai_generated, :ai_task_id, :confidence_score,
                NOW(), NOW()
            )
        """)
        result = self.db.execute(sql, {
            "api_id": api_id,
            "name": name,
            "case_type": case_type,
            "priority": priority,
            "request_headers_json": request_headers_json,
            "request_params_json": request_params_json,
            "request_body_json": request_body_json,
            "expected_status": expected_status,
            "assert_rules_json": assert_rules_json,
            "description": description,
            "ai_generated": 1 if ai_generated else 0,
            "ai_task_id": ai_task_id,
            "confidence_score": confidence_score
        })
        self.db.commit()
        return result.lastrowid

    def update_case(self, case_id: int, **kwargs):
        """更新测试用例"""
        if not kwargs:
            return
        set_clauses = [f"{k} = :{k}" for k in kwargs.keys()]
        sql = text(f"UPDATE test_case SET {', '.join(set_clauses)}, updated_at = NOW() WHERE id = :case_id")
        kwargs["case_id"] = case_id
        self.db.execute(sql, kwargs)
        self.db.commit()


class TestDataRepository:
    """测试数据仓库"""

    def __init__(self, db: Session):
        self.db = db

    def create_test_data(
        self,
        case_id: int,
        data_type: str,
        data_json: Dict[str, Any],
        generated_by: str = "ai",
        ai_task_id: Optional[int] = None
    ) -> int:
        """创建测试数据"""
        sql = text("""
            INSERT INTO ai_test_data (case_id, data_type, data_json, generated_by, ai_task_id, created_at)
            VALUES (:case_id, :data_type, :data_json, :generated_by, :ai_task_id, NOW())
        """)
        result = self.db.execute(sql, {
            "case_id": case_id,
            "data_type": data_type,
            "data_json": json.dumps(data_json, ensure_ascii=False),
            "generated_by": generated_by,
            "ai_task_id": ai_task_id
        })
        self.db.commit()
        return result.lastrowid

    def get_test_data_by_case(self, case_id: int) -> List[Dict[str, Any]]:
        """获取用例的测试数据"""
        sql = text("SELECT * FROM ai_test_data WHERE case_id = :case_id ORDER BY created_at DESC")
        results = self.db.execute(sql, {"case_id": case_id}).fetchall()
        return [dict(row._mapping) for row in results]

    def get_test_data_by_task(self, task_id: int) -> List[Dict[str, Any]]:
        """获取任务的测试数据"""
        sql = text("SELECT * FROM ai_test_data WHERE ai_task_id = :task_id ORDER BY created_at DESC")
        results = self.db.execute(sql, {"task_id": task_id}).fetchall()
        return [dict(row._mapping) for row in results]


class AiConfigRepository:
    """AI 配置仓库"""

    def __init__(self, db: Session):
        self.db = db

    def get_config(self) -> Optional[Dict[str, Any]]:
        """获取 AI 配置"""
        sql = text("SELECT * FROM ai_config WHERE id = 1")
        result = self.db.execute(sql).fetchone()
        if result:
            return dict(result._mapping)
        return None


class EnvironmentRepository:
    """环境仓库"""

    def __init__(self, db: Session):
        self.db = db

    def get_environment(self, env_id: int) -> Optional[Dict[str, Any]]:
        """获取环境"""
        sql = text("SELECT * FROM environment WHERE id = :env_id")
        result = self.db.execute(sql, {"env_id": env_id}).fetchone()
        if result:
            return dict(result._mapping)
        return None


class TestResultRepository:
    """测试结果仓库"""

    def __init__(self, db: Session):
        self.db = db

    def create_run(
        self,
        project_id: int,
        api_id: int,
        total: int = 0,
        env_id: int = 0,
        trigger_mode: str = "ai_agent"
    ) -> int:
        """创建执行批次"""
        sql = text("""
            INSERT INTO test_run (project_id, total, passed, failed, pass_rate, status, env_id, run_type, target_id, started_at, created_by)
            VALUES (:project_id, :total, 0, 0, 0, 'RUNNING', :env_id, :run_type, :target_id, NOW(), :created_by)
        """)
        result = self.db.execute(sql, {
            "project_id": project_id,
            "total": total,
            "env_id": env_id,
            "run_type": trigger_mode,
            "target_id": api_id or 0,
            "created_by": 0,
        })
        self.db.commit()
        return result.lastrowid

    def update_run_stats(self, run_id: int, total: int, passed: int, failed: int):
        """更新执行批次统计"""
        pass_rate = (passed / total * 100) if total > 0 else 0
        status = "FINISHED"
        sql = text("""
            UPDATE test_run
            SET total = :total, passed = :passed, failed = :failed,
                pass_rate = :pass_rate, status = :status
            WHERE id = :run_id
        """)
        self.db.execute(sql, {
            "run_id": run_id,
            "total": total,
            "passed": passed,
            "failed": failed,
            "pass_rate": pass_rate,
            "status": status
        })
        self.db.commit()

    def create_execution_result(
        self,
        run_id: int,
        case_id: int,
        api_id: int = 0,
        actual_status: int = 0,
        response_body: Optional[str] = None,
        assert_result: str = "PASSED",
        fail_reason: Optional[str] = None,
        response_time_ms: int = 0,
        request_headers_json: Optional[str] = None,
        request_body: Optional[str] = None,
        request_url: Optional[str] = None,
        request_method: Optional[str] = None,
    ) -> int:
        """创建执行结果"""
        sql = text("""
            INSERT INTO test_result (
                run_id, case_id, api_id, request_url, request_method,
                request_headers_json, request_body,
                response_status, response_body, response_time_ms,
                assert_result, fail_reason, created_at
            ) VALUES (
                :run_id, :case_id, :api_id, :request_url, :request_method,
                :request_headers_json, :request_body,
                :response_status, :response_body, :response_time_ms,
                :assert_result, :fail_reason, NOW()
            )
        """)
        result = self.db.execute(sql, {
            "run_id": run_id,
            "case_id": case_id,
            "api_id": api_id,
            "request_url": request_url,
            "request_method": request_method,
            "request_headers_json": request_headers_json,
            "request_body": request_body,
            "response_status": actual_status,
            "response_body": response_body,
            "response_time_ms": response_time_ms,
            "assert_result": assert_result,
            "fail_reason": fail_reason,
        })
        self.db.commit()
        return result.lastrowid

    def get_results_by_run(self, run_id: int) -> List[Dict[str, Any]]:
        """获取执行批次的所有结果"""
        sql = text("""
            SELECT tr.*, tc.name as case_name, tc.case_type, tc.priority
            FROM test_result tr
            LEFT JOIN test_case tc ON tr.case_id = tc.id
            WHERE tr.run_id = :run_id
            ORDER BY tr.id ASC
        """)
        results = self.db.execute(sql, {"run_id": run_id}).fetchall()
        return [dict(row._mapping) for row in results]

    def get_run(self, run_id: int) -> Optional[Dict[str, Any]]:
        """获取执行批次"""
        sql = text("SELECT * FROM test_run WHERE id = :run_id")
        result = self.db.execute(sql, {"run_id": run_id}).fetchone()
        if result:
            return dict(result._mapping)
        return None
