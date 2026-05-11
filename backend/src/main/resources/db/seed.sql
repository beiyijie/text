USE apitestforge;

INSERT INTO users (id, username, password_hash, nickname, email, status)
VALUES (1, 'admin', '$2a$10$ynV3T6wy1lAlIvf0EsGuAeDI3fV6bGtUuCL8.TI8wIKIL6R80gFBO', '管理员', 'admin@apitestforge.local', 'ACTIVE')
ON DUPLICATE KEY UPDATE
  password_hash = VALUES(password_hash),
  nickname = VALUES(nickname),
  email = VALUES(email),
  status = VALUES(status);

INSERT INTO project (id, name, description, owner_id, status)
VALUES (1, '演示项目', 'ApiTestForge MVP 演示项目', 1, 'ACTIVE')
ON DUPLICATE KEY UPDATE
  name = VALUES(name),
  description = VALUES(description),
  owner_id = VALUES(owner_id),
  status = VALUES(status);

INSERT INTO environment (id, project_id, name, base_url, headers_json, variables_json, timeout_ms, env_type)
VALUES (1, 1, '本地测试环境', 'http://localhost:8080', '{"Content-Type":"application/json"}', '{"token":"demo-token","userId":"1"}', 5000, 'TEST')
ON DUPLICATE KEY UPDATE
  project_id = VALUES(project_id),
  name = VALUES(name),
  base_url = VALUES(base_url),
  headers_json = VALUES(headers_json),
  variables_json = VALUES(variables_json),
  timeout_ms = VALUES(timeout_ms),
  env_type = VALUES(env_type);

INSERT INTO ai_config (id, enabled, provider, base_url, api_key, model)
VALUES (1, 0, 'OPENAI_COMPATIBLE', '', '', '')
ON DUPLICATE KEY UPDATE
  enabled = VALUES(enabled),
  provider = VALUES(provider),
  base_url = VALUES(base_url),
  api_key = VALUES(api_key),
  model = VALUES(model);
