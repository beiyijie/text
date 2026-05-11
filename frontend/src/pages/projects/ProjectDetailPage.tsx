import { ApiOutlined, CloudServerOutlined, CodeOutlined, PlayCircleOutlined } from '@ant-design/icons';
import { useMutation, useQuery } from '@tanstack/react-query';
import { Button, Card, Col, Row, Select, Space, Typography, message } from 'antd';
import { useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { listEnvironments } from '../../api/environments';
import { executeProject } from '../../api/execution';
import { getProject, getProjectOverview } from '../../api/projects';

export default function ProjectDetailPage() {
  const navigate = useNavigate();
  const projectId = Number(useParams().projectId);
  const [envId, setEnvId] = useState<number>();
  const { data: project } = useQuery({ queryKey: ['project', projectId], queryFn: () => getProject(projectId) });
  const { data: overview } = useQuery({
    queryKey: ['project-overview', projectId],
    queryFn: () => getProjectOverview(projectId),
  });
  const { data: environments = [] } = useQuery({
    queryKey: ['environments', projectId],
    queryFn: () => listEnvironments(projectId),
    enabled: Number.isFinite(projectId),
  });

  const executeMutation = useMutation({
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

  const cards = [
    { label: '接口数', value: overview?.interfaceCount ?? 0, icon: <ApiOutlined /> },
    { label: '用例数', value: overview?.caseCount ?? 0, icon: <CodeOutlined /> },
    { label: '最近通过率', value: overview?.recentPassRate ?? '0%', icon: <PlayCircleOutlined /> },
    { label: '环境配置', value: '可维护', icon: <CloudServerOutlined /> },
  ];

  return (
    <Space direction="vertical" size={16} className="page-stack">
      <div className="page-heading">
        <div>
          <Typography.Title level={3}>{project?.name ?? '项目详情'}</Typography.Title>
          <Typography.Text type="secondary">{project?.description || '查看项目概览和测试资产入口。'}</Typography.Text>
        </div>
        <Space>
          <Select
            placeholder="选择运行环境"
            value={envId}
            style={{ width: 180 }}
            onChange={setEnvId}
            options={environments.map((env) => ({ label: env.name, value: env.id }))}
          />
          <Button type="primary" loading={executeMutation.isPending} onClick={() => executeMutation.mutate()}>
            执行项目
          </Button>
        </Space>
      </div>
      <Row gutter={16}>
        {cards.map((item) => (
          <Col span={6} key={item.label}>
            <Card>
              <Space>
                <span className="metric-icon">{item.icon}</span>
                <div>
                  <Typography.Text type="secondary">{item.label}</Typography.Text>
                  <div className="stat-value">{item.value}</div>
                </div>
              </Space>
            </Card>
          </Col>
        ))}
      </Row>
      <Card title="下一步">
        <Space>
          <Button onClick={() => navigate(`/projects/${projectId}/environments`)}>环境管理</Button>
          <Button onClick={() => navigate(`/projects/${projectId}/imports`)}>接口导入</Button>
          <Button onClick={() => navigate(`/projects/${projectId}/endpoints`)}>接口列表</Button>
          <Button onClick={() => navigate(`/projects/${projectId}/reports`)}>测试报告</Button>
        </Space>
      </Card>
    </Space>
  );
}
