"""添加审核模型配置字段到 ai_config 表"""
import logging
from sqlalchemy import text

logger = logging.getLogger(__name__)

MIGRATIONS = [
    "ALTER TABLE ai_config ADD COLUMN reviewer_model VARCHAR(128) DEFAULT '' AFTER `model`",
    "ALTER TABLE ai_config ADD COLUMN reviewer_provider VARCHAR(32) DEFAULT '' AFTER `reviewer_model`",
    "ALTER TABLE ai_config ADD COLUMN reviewer_base_url VARCHAR(512) DEFAULT '' AFTER `reviewer_provider`",
    "ALTER TABLE ai_config ADD COLUMN reviewer_api_key VARCHAR(512) DEFAULT '' AFTER `reviewer_base_url`",
]


def run_migration(db_session):
    """执行 ai_config 表结构迁移"""
    for sql in MIGRATIONS:
        try:
            db_session.execute(text(sql))
            db_session.commit()
            logger.info(f"迁移成功: {sql.split('ADD')[1].strip()}")
        except Exception as e:
            # 列已存在时忽略（MySQL 错误代码 1060: Duplicate column name）
            if "1060" in str(e) or "Duplicate column" in str(e):
                pass
            else:
                logger.warning(f"迁移异常 (可能已存在): {e}")
