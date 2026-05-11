CREATE TABLE IF NOT EXISTS performance_test (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  project_id BIGINT NOT NULL,
  api_id BIGINT NOT NULL,
  env_id BIGINT NOT NULL,
  case_id BIGINT,
  status VARCHAR(32) NOT NULL,
  concurrency INT NOT NULL,
  duration_seconds INT NOT NULL,
  total_requests INT NOT NULL DEFAULT 0,
  success_requests INT NOT NULL DEFAULT 0,
  failed_requests INT NOT NULL DEFAULT 0,
  qps DECIMAL(10,2) NOT NULL DEFAULT 0,
  avg_response_time_ms DECIMAL(10,2) NOT NULL DEFAULT 0,
  min_response_time_ms BIGINT NOT NULL DEFAULT 0,
  max_response_time_ms BIGINT NOT NULL DEFAULT 0,
  p95_response_time_ms BIGINT NOT NULL DEFAULT 0,
  started_at DATETIME,
  finished_at DATETIME,
  created_by BIGINT NOT NULL,
  INDEX idx_perf_project (project_id),
  INDEX idx_perf_api (api_id),
  INDEX idx_perf_env (env_id)
);

CREATE TABLE IF NOT EXISTS performance_test_error (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  performance_test_id BIGINT NOT NULL,
  error_message VARCHAR(2048) NOT NULL,
  count INT NOT NULL DEFAULT 0,
  INDEX idx_perf_error_test (performance_test_id)
);
