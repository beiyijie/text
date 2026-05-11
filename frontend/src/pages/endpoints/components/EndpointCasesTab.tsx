import { PlusOutlined } from '@ant-design/icons';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Button,
  Drawer,
  Form,
  Input,
  InputNumber,
  Popconfirm,
  Select,
  Space,
  Switch,
  Table,
  Tag,
  message,
} from 'antd';
import { useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { executeCase, executeEndpoint, type ExecutionResult } from '../../../api/execution';
import { listEnvironments } from '../../../api/environments';
import {
  copyCase,
  createCase,
  deleteCase,
  listCases,
  setCaseEnabled,
  updateCase,
  type TestCase,
  type TestCasePayload,
} from '../../../api/testCases';
import CaseGenerationModal from './CaseGenerationModal';

export default function EndpointCasesTab({ apiId }: { apiId: number }) {
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const projectId = Number(useParams().projectId);
  const [form] = Form.useForm<TestCasePayload>();
  const [editing, setEditing] = useState<TestCase | null>(null);
  const [open, setOpen] = useState(false);
  const [envId, setEnvId] = useState<number>();
  const queryKey = ['cases', apiId];

  const { data = [], isLoading } = useQuery({ queryKey, queryFn: () => listCases(apiId), enabled: Number.isFinite(apiId) });
  const { data: environments = [] } = useQuery({
    queryKey: ['environments', projectId],
    queryFn: () => listEnvironments(projectId),
    enabled: Number.isFinite(projectId),
  });

  const saveMutation = useMutation({
    mutationFn: (values: TestCasePayload) => (editing ? updateCase(editing.id, values) : createCase(apiId, values)),
    onSuccess: () => {
      message.success('用例已保存');
      queryClient.invalidateQueries({ queryKey });
      setOpen(false);
      setEditing(null);
      form.resetFields();
    },
  });

  const copyMutation = useMutation({
    mutationFn: copyCase,
    onSuccess: () => {
      message.success('用例已复制');
      queryClient.invalidateQueries({ queryKey });
    },
  });

  const enabledMutation = useMutation({
    mutationFn: ({ id, enabled }: { id: number; enabled: boolean }) => setCaseEnabled(id, enabled),
    onSuccess: () => queryClient.invalidateQueries({ queryKey }),
  });

  const deleteMutation = useMutation({
    mutationFn: deleteCase,
    onSuccess: () => {
      message.success('用例已删除');
      queryClient.invalidateQueries({ queryKey });
    },
  });

  function showExecutionResult(result: ExecutionResult) {
    message.success(`执行完成：${result.passed}/${result.total} 通过`);
    navigate(`/projects/${projectId}/runs`, { state: { runId: result.runId } });
  }

  const executeCaseMutation = useMutation({
    mutationFn: (caseId: number) => {
      if (!envId) {
        throw new Error('请先选择运行环境');
      }
      return executeCase(caseId, envId);
    },
    onSuccess: showExecutionResult,
  });

  const executeEndpointMutation = useMutation({
    mutationFn: () => {
      if (!envId) {
        throw new Error('请先选择运行环境');
      }
      return executeEndpoint(apiId, envId);
    },
    onSuccess: showExecutionResult,
  });

  function startCreate() {
    setEditing(null);
    form.setFieldsValue({
      caseType: 'POSITIVE',
      priority: 'P1',
      enabled: true,
      expectedStatus: 200,
      requestHeadersJson: '{}',
      requestParamsJson: '{}',
      requestBodyJson: '{}',
      assertRulesJson: '[]',
    });
    setOpen(true);
  }

  function startEdit(record: TestCase) {
    setEditing(record);
    form.setFieldsValue(record);
    setOpen(true);
  }

  return (
    <Space direction="vertical" size={16} className="page-stack">
      <div className="page-heading">
        <span />
        <Space>
          <Select
            placeholder="选择运行环境"
            value={envId}
            style={{ width: 180 }}
            onChange={setEnvId}
            options={environments.map((env) => ({ label: env.name, value: env.id }))}
          />
          <Button loading={executeEndpointMutation.isPending} onClick={() => executeEndpointMutation.mutate()}>
            执行接口
          </Button>
          <CaseGenerationModal apiId={apiId} />
          <Button type="primary" icon={<PlusOutlined />} onClick={startCreate}>
            新增用例
          </Button>
        </Space>
      </div>
      <Table
        rowKey="id"
        loading={isLoading}
        dataSource={data}
        columns={[
          { title: '用例名称', dataIndex: 'name' },
          { title: '类型', dataIndex: 'caseType', render: (value) => <Tag>{value}</Tag> },
          { title: '优先级', dataIndex: 'priority', render: (value) => <Tag color={value === 'P0' ? 'red' : 'blue'}>{value}</Tag> },
          { title: '预期状态码', dataIndex: 'expectedStatus' },
          {
            title: '启用',
            dataIndex: 'enabled',
            render: (enabled, record) => (
              <Switch checked={enabled} onChange={(checked) => enabledMutation.mutate({ id: record.id, enabled: checked })} />
            ),
          },
          {
            title: '操作',
            width: 240,
            render: (_, record) => (
              <Space>
                <Button type="link" loading={executeCaseMutation.isPending} onClick={() => executeCaseMutation.mutate(record.id)}>
                  执行
                </Button>
                <Button type="link" onClick={() => startEdit(record)}>
                  编辑
                </Button>
                <Button type="link" onClick={() => copyMutation.mutate(record.id)}>
                  复制
                </Button>
                <Popconfirm title="确认删除这个用例？" onConfirm={() => deleteMutation.mutate(record.id)}>
                  <Button type="link" danger>
                    删除
                  </Button>
                </Popconfirm>
              </Space>
            ),
          },
        ]}
      />
      <Drawer
        title={editing ? '编辑用例' : '新增用例'}
        width={680}
        open={open}
        onClose={() => setOpen(false)}
        extra={
          <Button type="primary" loading={saveMutation.isPending} onClick={() => form.submit()}>
            保存
          </Button>
        }
      >
        <Form form={form} layout="vertical" onFinish={(values) => saveMutation.mutate(values)}>
          <Form.Item name="name" label="用例名称" rules={[{ required: true, message: '请输入用例名称' }]}>
            <Input />
          </Form.Item>
          <Space size={16} className="form-row">
            <Form.Item name="caseType" label="用例类型" rules={[{ required: true }]}>
              <Select
                style={{ width: 180 }}
                options={['POSITIVE', 'NEGATIVE', 'BOUNDARY', 'AUTH', 'SECURITY'].map((value) => ({ label: value, value }))}
              />
            </Form.Item>
            <Form.Item name="priority" label="优先级" rules={[{ required: true }]}>
              <Select style={{ width: 120 }} options={['P0', 'P1', 'P2'].map((value) => ({ label: value, value }))} />
            </Form.Item>
            <Form.Item name="expectedStatus" label="预期状态码" rules={[{ required: true }]}>
              <InputNumber min={100} max={599} />
            </Form.Item>
            <Form.Item name="enabled" label="启用" valuePropName="checked">
              <Switch />
            </Form.Item>
          </Space>
          <Form.Item name="requestHeadersJson" label="请求 Header JSON">
            <Input.TextArea rows={4} />
          </Form.Item>
          <Form.Item name="requestParamsJson" label="请求参数 JSON">
            <Input.TextArea rows={4} />
          </Form.Item>
          <Form.Item name="requestBodyJson" label="请求 Body JSON">
            <Input.TextArea rows={6} />
          </Form.Item>
          <Form.Item name="assertRulesJson" label="断言规则 JSON">
            <Input.TextArea rows={5} />
          </Form.Item>
          <Form.Item name="description" label="设计说明">
            <Input.TextArea rows={3} />
          </Form.Item>
        </Form>
      </Drawer>
    </Space>
  );
}
