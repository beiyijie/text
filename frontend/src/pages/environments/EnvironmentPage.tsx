import { PlusOutlined } from '@ant-design/icons';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Button, Drawer, Form, Input, InputNumber, Popconfirm, Select, Space, Table, Tag, Typography, message } from 'antd';
import { useState } from 'react';
import { useParams } from 'react-router-dom';
import {
  createEnvironment,
  deleteEnvironment,
  listEnvironments,
  updateEnvironment,
  type Environment,
  type EnvironmentPayload,
} from '../../api/environments';

export default function EnvironmentPage() {
  const projectId = Number(useParams().projectId);
  const queryClient = useQueryClient();
  const [form] = Form.useForm<EnvironmentPayload>();
  const [editing, setEditing] = useState<Environment | null>(null);
  const [open, setOpen] = useState(false);

  const { data = [], isLoading } = useQuery({
    queryKey: ['environments', projectId],
    queryFn: () => listEnvironments(projectId),
    enabled: Number.isFinite(projectId),
  });

  const saveMutation = useMutation({
    mutationFn: (values: EnvironmentPayload) =>
      editing ? updateEnvironment(editing.id, values) : createEnvironment(projectId, values),
    onSuccess: () => {
      message.success('环境已保存');
      queryClient.invalidateQueries({ queryKey: ['environments', projectId] });
      setOpen(false);
      setEditing(null);
      form.resetFields();
    },
  });

  const deleteMutation = useMutation({
    mutationFn: deleteEnvironment,
    onSuccess: () => {
      message.success('环境已删除');
      queryClient.invalidateQueries({ queryKey: ['environments', projectId] });
    },
  });

  function startCreate() {
    setEditing(null);
    form.setFieldsValue({ headersJson: '{}', variablesJson: '{}', timeoutMs: 5000, envType: 'TEST' });
    setOpen(true);
  }

  function startEdit(environment: Environment) {
    setEditing(environment);
    form.setFieldsValue(environment);
    setOpen(true);
  }

  return (
    <Space direction="vertical" size={16} className="page-stack">
      <div className="page-heading">
        <div>
          <Typography.Title level={3}>环境管理</Typography.Title>
          <Typography.Text type="secondary">配置 Base URL、全局 Header、变量和请求超时。</Typography.Text>
        </div>
        <Button type="primary" icon={<PlusOutlined />} onClick={startCreate}>
          新建环境
        </Button>
      </div>
      <Table
        rowKey="id"
        loading={isLoading}
        dataSource={data}
        columns={[
          { title: '环境名称', dataIndex: 'name' },
          { title: 'Base URL', dataIndex: 'baseUrl' },
          { title: '类型', dataIndex: 'envType', render: (type) => <Tag>{type}</Tag> },
          { title: '超时', dataIndex: 'timeoutMs', render: (value) => `${value} ms` },
          {
            title: '操作',
            width: 180,
            render: (_, record) => (
              <Space>
                <Button type="link" onClick={() => startEdit(record)}>
                  编辑
                </Button>
                <Popconfirm title="确认删除这个环境？" onConfirm={() => deleteMutation.mutate(record.id)}>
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
        title={editing ? '编辑环境' : '新建环境'}
        width={560}
        open={open}
        onClose={() => setOpen(false)}
        extra={
          <Button type="primary" loading={saveMutation.isPending} onClick={() => form.submit()}>
            保存
          </Button>
        }
      >
        <Form form={form} layout="vertical" onFinish={(values) => saveMutation.mutate(values)}>
          <Form.Item name="name" label="环境名称" rules={[{ required: true, message: '请输入环境名称' }]}>
            <Input />
          </Form.Item>
          <Form.Item name="baseUrl" label="Base URL" rules={[{ required: true, message: '请输入 Base URL' }]}>
            <Input placeholder="https://api.example.com" />
          </Form.Item>
          <Form.Item name="envType" label="环境类型">
            <Select
              options={[
                { label: '本地', value: 'LOCAL' },
                { label: '测试', value: 'TEST' },
                { label: '预发布', value: 'STAGING' },
                { label: '生产', value: 'PROD' },
              ]}
            />
          </Form.Item>
          <Form.Item name="timeoutMs" label="超时时间">
            <InputNumber min={1000} max={60000} step={1000} addonAfter="ms" style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="headersJson" label="全局 Header JSON">
            <Input.TextArea rows={5} />
          </Form.Item>
          <Form.Item name="variablesJson" label="全局变量 JSON">
            <Input.TextArea rows={5} />
          </Form.Item>
        </Form>
      </Drawer>
    </Space>
  );
}
