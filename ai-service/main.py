"""AI Testing Service - Main Entry Point"""

import uvicorn
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
import logging
import sys
from contextlib import asynccontextmanager

from routers.ai import router as ai_router
from database.migrate_reviewer_config import run_migration
from database.connection import SessionLocal
import config

# 配置日志
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s - %(name)s - %(levelname)s - %(message)s",
    handlers=[
        logging.StreamHandler(sys.stdout)
    ]
)

logger = logging.getLogger(__name__)


@asynccontextmanager
async def lifespan(application: FastAPI):
    """应用生命周期管理：启动时执行数据库迁移"""
    try:
        db = SessionLocal()
        try:
            run_migration(db)
            logger.info("数据库迁移检查完成")
        finally:
            db.close()
    except Exception as e:
        logger.warning(f"数据库迁移跳过: {e}")
    yield


# 创建 FastAPI 应用
app = FastAPI(
    title="AI Testing Service",
    description="基于 DeepAgents 的多 Agent 测试服务",
    version="1.0.0",
    lifespan=lifespan,
)

# CORS 配置
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


# 注册路由
app.include_router(ai_router)


@app.get("/")
async def root():
    """健康检查"""
    return {
        "service": "AI Testing Service",
        "status": "running",
        "version": "1.0.0"
    }


@app.get("/health")
async def health():
    """健康检查"""
    return {"status": "healthy"}


if __name__ == "__main__":
    logger.info(f"Starting AI Testing Service on {config.SERVICE_HOST}:{config.SERVICE_PORT}")
    uvicorn.run(
        "main:app",
        host=config.SERVICE_HOST,
        port=config.SERVICE_PORT,
        reload=True
    )
