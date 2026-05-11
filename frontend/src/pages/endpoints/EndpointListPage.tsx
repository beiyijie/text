import { useMutation, useQuery } from '@tanstack/react-query';
import { Button, Card, Input, Select, Space, Table, Tree, Typography, message } from 'antd';
import { useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { listEnvironments } from '../../api/environments';
import { listEndpoints, listModules } from '../../api/endpoints';
import { executeModule, executeProject } from '../../api/execution';
import MethodTag from '../../components/MethodTag';

export default function EndpointListPage() {
  const projectId = Number(useParams().projectId);
  const navigate = useNavigate();
  const [moduleId, setModuleId] = useState<number | undefined>();
  const [method, setMethod] = useState<string | undefined>();
  const [keyword, setKeyword] = useState('');
  const [envId, setEnvId] = useState<number>();

  const { data: modules = [] } = useQuery({ queryKey: ['modules', projectId], queryFn: () => listModules(projectId) });
  const { data: environments = [] } = useQuery({ queryKey: ['environments', projectId], queryFn: () => listEnvironments(projectId) });
  const { data: endpoints = [], isLoading } = useQuery({
    queryKey: ['endpoints', projectId, moduleId, method, keyword],
    queryFn: () => listEndpoints(projectId, { moduleId, method, keyword }),
  });

  const executeModuleMutation = useMutation({
    mutationFn: () => {
      if (!moduleId) {
        throw new Error('请先选择模块');
      }
      if (!envId) {
        throw new Error('请先选择运行环境');
      }
      return executeModule(moduleId, envId);
    },
    onSuccess: (result) => {
      message.success(`模块执行完成：${result.passed}/${result.total} 通过`);
      navigate(`/projects/${projectId}/runs/${result.runId}`);
    },
    onError: (error) => message.error(error.message),
  });

  const executeProjectMutation = useMutation({
    mutationFn: () => {
      if (!envId) {
        throw new Error('请先选择运行环境');
      }
      return executeProject(projectId, envId);
    },
    onSuccess: (result) => {
      message.success(`项目执行完成：${result.passed}/${result.total} 通过`);
      navigate(`/projects/${projectId}/runs/${result.runId}`);
    },
    onError: (error) => message.error(error.message),
  });

  return (
    <Space direction="vertical" size={16} className="page-stack">
      <div className="page-heading">
        <div>
          <Typography.Title level={3}>接口列表</Typography.Title>
          <Typography.Text type="secondary">按模块、请求方法和关键字筛选接口。</Typography.Text>
        </div>
        <Space>
          <Select
            placeholder="选择运行环境"
            value={envId}
            style={{ width: 180 }}
            onChange={setEnvId}
            options={environments.map((env) => ({ label: env.name, value: env.id }))}
          />
          <Button disabled={!moduleId} loading={executeModuleMutation.isPending} onClick={() => executeModuleMutation.mutate()}>
            执行模块
          </Button>
          <Button type="primary" loading={executeProjectMutation.isPending} onClick={() => executeProjectMutation.mutate()}>
            执行项目
          </Button>
        </Space>
      </div>
      <div className="endpoint-layout">
        <Card title="模块" className="endpoint-module-panel">
          <Tree
            selectedKeys={moduleId ? [String(moduleId)] : []}
            onSelect={(keys) => setModuleId(keys[0] ? Number(keys[0]) : undefined)}
            treeData={modules.map((item) => ({ key: String(item.id), title: item.name }))}
          />
        </Card>
        <Card>
          <Space className="table-toolbar">
            <Input.Search placeholder="搜索名称或路径" allowClear onSearch={setKeyword} />
            <Select
              allowClear
              placeholder="请求方法"
              style={{ width: 140 }}
              value={method}
              onChange={setMethod}
              options={['GET', 'POST', 'PUT', 'PATCH', 'DELETE'].map((value) => ({ label: value, value }))}
            />
            <Button onClick={() => setModuleId(undefined)}>全部模块</Button>
          </Space>
          <Table
            rowKey="id"
            loading={isLoading}
            dataSource={endpoints}
            columns={[
              { title: '方法', dataIndex: 'method', width: 100, render: (value) => <MethodTag method={value} /> },
              { title: '接口名称', dataIndex: 'name' },
              { title: '路径', dataIndex: 'path' },
              {
                title: '操作',
                width: 120,
                render: (_, record) => (
                  <Button type="link" onClick={() => navigate(`/projects/${projectId}/endpoints/${record.id}`)}>
                    详情
                  </Button>
                ),
              },
            ]}
          />
        </Card>
      </div>
    </Space>
  );
}
