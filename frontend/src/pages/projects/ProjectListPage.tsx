import { PlusOutlined } from '@ant-design/icons';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Button, Form, Input, Modal, Popconfirm, Space, Table, Tag, Typography, message } from 'antd';
import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { createProject, deleteProject, listProjects, updateProject, type Project } from '../../api/projects';

export default function ProjectListPage() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [form] = Form.useForm();
  const [editing, setEditing] = useState<Project | null>(null);
  const [open, setOpen] = useState(false);

  const { data = [], isLoading } = useQuery({ queryKey: ['projects'], queryFn: listProjects });

  const saveMutation = useMutation({
    mutationFn: (values: { name: string; description?: string }) =>
      editing ? updateProject(editing.id, { ...values, status: editing.status }) : createProject(values),
    onSuccess: () => {
      message.success('项目已保存');
      queryClient.invalidateQueries({ queryKey: ['projects'] });
      setOpen(false);
      setEditing(null);
      form.resetFields();
    },
  });

  const deleteMutation = useMutation({
    mutationFn: deleteProject,
    onSuccess: () => {
      message.success('项目已删除');
      queryClient.invalidateQueries({ queryKey: ['projects'] });
    },
  });

  function startCreate() {
    setEditing(null);
    form.resetFields();
    setOpen(true);
  }

  function startEdit(project: Project) {
    setEditing(project);
    form.setFieldsValue(project);
    setOpen(true);
  }

  return (
    <Space direction="vertical" size={16} className="page-stack">
      <div className="page-heading">
        <div>
          <Typography.Title level={3}>项目管理</Typography.Title>
          <Typography.Text type="secondary">项目是接口、环境、用例和报告的数据隔离单位。</Typography.Text>
        </div>
        <Button type="primary" icon={<PlusOutlined />} onClick={startCreate}>
          新建项目
        </Button>
      </div>
      <Table
        rowKey="id"
        loading={isLoading}
        dataSource={data}
        columns={[
          { title: '项目名称', dataIndex: 'name' },
          { title: '描述', dataIndex: 'description' },
          { title: '状态', dataIndex: 'status', render: (status) => <Tag color="green">{status}</Tag> },
          {
            title: '操作',
            width: 260,
            render: (_, record) => (
              <Space>
                <Button type="link" onClick={() => navigate(`/projects/${record.id}`)}>
                  进入
                </Button>
                <Button type="link" onClick={() => startEdit(record)}>
                  编辑
                </Button>
                <Popconfirm title="确认删除这个项目？" onConfirm={() => deleteMutation.mutate(record.id)}>
                  <Button type="link" danger>
                    删除
                  </Button>
                </Popconfirm>
              </Space>
            ),
          },
        ]}
      />
      <Modal
        title={editing ? '编辑项目' : '新建项目'}
        open={open}
        onCancel={() => setOpen(false)}
        onOk={() => form.submit()}
        confirmLoading={saveMutation.isPending}
        destroyOnClose
      >
        <Form form={form} layout="vertical" onFinish={(values) => saveMutation.mutate(values)}>
          <Form.Item name="name" label="项目名称" rules={[{ required: true, message: '请输入项目名称' }]}>
            <Input />
          </Form.Item>
          <Form.Item name="description" label="项目描述">
            <Input.TextArea rows={4} />
          </Form.Item>
        </Form>
      </Modal>
    </Space>
  );
}
