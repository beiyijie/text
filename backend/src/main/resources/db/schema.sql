CREATE DATABASE IF NOT EXISTS apitestforge DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE apitestforge;

CREATE TABLE users (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(64) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  nickname VARCHAR(64) NOT NULL,
  email VARCHAR(128),
  status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE project (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(128) NOT NULL,
  description VARCHAR(512),
  owner_id BIGINT NOT NULL,
  status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_project_owner (owner_id)
);

CREATE TABLE environment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  project_id BIGINT NOT NULL,
  name VARCHAR(128) NOT NULL,
  base_url VARCHAR(512) NOT NULL,
  headers_json JSON,
  variables_json JSON,
  timeout_ms INT NOT NULL DEFAULT 5000,
  env_type VARCHAR(32) NOT NULL DEFAULT 'TEST',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_environment_project (project_id)
);

CREATE TABLE api_module (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  project_id BIGINT NOT NULL,
  name VARCHAR(128) NOT NULL,
  description VARCHAR(512),
  sort_order INT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_module_project (project_id)
);

CREATE TABLE api_doc (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  project_id BIGINT NOT NULL,
  name VARCHAR(128) NOT NULL,
  source_type VARCHAR(32) NOT NULL,
  source_url VARCHAR(512),
  content_json LONGTEXT NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_doc_project (project_id)
);

CREATE TABLE api_endpoint (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  project_id BIGINT NOT NULL,
  module_id BIGINT,
  name VARCHAR(256) NOT NULL,
  method VARCHAR(16) NOT NULL,
  path VARCHAR(512) NOT NULL,
  description TEXT,
  request_schema_json LONGTEXT,
  response_schema_json LONGTEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_endpoint_project (project_id),
  INDEX idx_endpoint_module (module_id),
  INDEX idx_endpoint_method_path (method, path)
);

CREATE TABLE test_case (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  api_id BIGINT NOT NULL,
  name VARCHAR(256) NOT NULL,
  case_type VARCHAR(32) NOT NULL,
  priority VARCHAR(16) NOT NULL DEFAULT 'P1',
  enabled TINYINT(1) NOT NULL DEFAULT 1,
  request_headers_json LONGTEXT,
  request_params_json LONGTEXT,
  request_body_json LONGTEXT,
  expected_status INT NOT NULL DEFAULT 200,
  assert_rules_json LONGTEXT,
  description VARCHAR(1024),
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_case_api (api_id)
);

CREATE TABLE test_run (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  project_id BIGINT NOT NULL,
  env_id BIGINT NOT NULL,
  run_type VARCHAR(32) NOT NULL,
  target_id BIGINT NOT NULL,
  status VARCHAR(32) NOT NULL,
  total INT NOT NULL DEFAULT 0,
  passed INT NOT NULL DEFAULT 0,
  failed INT NOT NULL DEFAULT 0,
  pass_rate DECIMAL(6,2) NOT NULL DEFAULT 0,
  started_at DATETIME,
  finished_at DATETIME,
  created_by BIGINT NOT NULL,
  INDEX idx_run_project (project_id),
  INDEX idx_run_env (env_id)
);

CREATE TABLE test_result (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  run_id BIGINT NOT NULL,
  case_id BIGINT NOT NULL,
  api_id BIGINT NOT NULL,
  request_url VARCHAR(1024) NOT NULL,
  request_method VARCHAR(16) NOT NULL,
  request_headers_json LONGTEXT,
  request_body LONGTEXT,
  response_status INT,
  response_body LONGTEXT,
  response_time_ms BIGINT NOT NULL DEFAULT 0,
  assert_result VARCHAR(32) NOT NULL,
  fail_reason VARCHAR(2048),
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_result_run (run_id),
  INDEX idx_result_case (case_id)
);
