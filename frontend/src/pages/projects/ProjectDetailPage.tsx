import { ApiOutlined, CloudServerOutlined, CodeOutlined, PlayCircleOutlined } from '@ant-design/icons';
import { useQuery } from '@tanstack/react-query';
import { Card, Col, Row, Space, Typography } from 'antd';
import { useParams } from 'react-router-dom';
import { getProject, getProjectOverview } from '../../api/projects';

export default function ProjectDetailPage() {
  const projectId = Number(useParams().projectId);
  const { data: project } = useQuery({ queryKey: ['project', projectId], queryFn: () => getProject(projectId) });
  const { data: overview } = useQuery({
    queryKey: ['project-overview', projectId],
    queryFn: () => getProjectOverview(projectId),
  });

  const cards = [
    { label: '接口数', value: overview?.interfaceCount ?? 0, icon: <ApiOutlined /> },
    { label: '用例数', value: overview?.caseCount ?? 0, icon: <CodeOutlined /> },
    { label: '最近通过率', value: overview?.recentPassRate ?? '0%', icon: <PlayCircleOutlined /> },
    { label: '环境配置', value: '可维护', icon: <CloudServerOutlined /> },
  ];

  return (
    <Space direction="vertical" size={16} className="page-stack">
      <div>
        <Typography.Title level={3}>{project?.name ?? '项目详情'}</Typography.Title>
        <Typography.Text type="secondary">{project?.description || '查看项目概览和测试资产入口。'}</Typography.Text>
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
        <Typography.Text>
          配置环境后导入 Swagger/OpenAPI 文档，再进入接口列表生成和维护测试用例。
        </Typography.Text>
      </Card>
    </Space>
  );
}
