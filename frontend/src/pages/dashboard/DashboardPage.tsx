import { useQuery } from '@tanstack/react-query';
import {
  ApiOutlined,
  BarChartOutlined,
  FileSearchOutlined,
  FolderOpenOutlined,
  PlayCircleOutlined,
} from '@ant-design/icons';
import { Button, Card, Col, Empty, Row, Space, Table, Tag, Typography } from 'antd';
import { useNavigate } from 'react-router-dom';
import { listProjects } from '../../api/projects';
import { getDashboardStats } from '../../api/reports';

export default function DashboardPage() {
  const navigate = useNavigate();
  const { data, isLoading } = useQuery({ queryKey: ['dashboard'], queryFn: getDashboardStats });
  const { data: projects = [], isLoading: projectsLoading } = useQuery({ queryKey: ['projects'], queryFn: listProjects });

  const stats = [
    { label: '项目数', value: data?.projectCount ?? 0, icon: <FolderOpenOutlined /> },
    { label: '接口数', value: data?.endpointCount ?? 0, icon: <ApiOutlined /> },
    { label: '用例数', value: data?.caseCount ?? 0, icon: <FileSearchOutlined /> },
    { label: '最近通过率', value: data?.passRate != null ? `${data.passRate}%` : '0%', icon: <BarChartOutlined /> },
  ];

  return (
    <Space direction="vertical" size={20} className="page-stack dashboard-page">
      <div className="dashboard-hero">
        <div>
          <Typography.Title level={2}>接口测试工作台</Typography.Title>
          <Typography.Text type="secondary">从项目进入接口导入、用例生成、自动执行、测试报告和接口压测。</Typography.Text>
        </div>
        <Space wrap>
          <Button type="primary" icon={<FolderOpenOutlined />} onClick={() => navigate('/projects')}>
            进入项目
          </Button>
          <Button icon={<BarChartOutlined />} onClick={() => navigate('/ai-config')}>
            AI 配置
          </Button>
        </Space>
      </div>
      <Row gutter={[16, 16]}>
        {stats.map((item) => (
          <Col xs={24} sm={12} lg={6} key={item.label}>
            <Card loading={isLoading} className="metric-card">
              <Space align="center">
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
      <Row gutter={[16, 16]} align="stretch">
        <Col xs={24} xl={16}>
          <Card title="最近执行" className="section-card">
            <Table
              rowKey="id"
              dataSource={data?.recentRuns ?? []}
              loading={isLoading}
              pagination={false}
              scroll={{ x: 720 }}
              columns={[
                { title: '批次', dataIndex: 'id', width: 90 },
                { title: '类型', dataIndex: 'runType', width: 120 },
                {
                  title: '状态',
                  dataIndex: 'status',
                  width: 120,
                  render: (status: string) => <Tag color={status === 'FINISHED' ? 'green' : 'blue'}>{status}</Tag>,
                },
                {
                  title: '通过率',
                  render: (_: unknown, record: { passed: number; total: number; passRate: number }) =>
                    `${record.passed}/${record.total} (${record.passRate}%)`,
                },
                { title: '开始时间', dataIndex: 'startedAt', width: 190 },
              ]}
            />
          </Card>
        </Col>
        <Col xs={24} xl={8}>
          <Card title="最近项目" className="section-card">
            {projects.length === 0 && !projectsLoading ? (
              <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="还没有项目">
                <Button type="primary" onClick={() => navigate('/projects')}>
                  新建项目
                </Button>
              </Empty>
            ) : (
              <Space direction="vertical" size={10} className="page-stack">
                {projects.slice(0, 5).map((project) => (
                  <button key={project.id} className="project-entry" onClick={() => navigate(`/projects/${project.id}`)}>
                    <span>
                      <Typography.Text strong>{project.name}</Typography.Text>
                      <Typography.Text type="secondary">{project.description || '暂无描述'}</Typography.Text>
                    </span>
                    <PlayCircleOutlined />
                  </button>
                ))}
              </Space>
            )}
          </Card>
        </Col>
      </Row>
    </Space>
  );
}
