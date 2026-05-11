import { useQuery } from '@tanstack/react-query';
import { Card, Col, Row, Space, Table, Tag, Typography } from 'antd';
import { getDashboardStats } from '../../api/reports';

export default function DashboardPage() {
  const { data, isLoading } = useQuery({ queryKey: ['dashboard'], queryFn: getDashboardStats });

  const stats = [
    { label: '项目数', value: data?.projectCount ?? 0 },
    { label: '接口数', value: data?.endpointCount ?? 0 },
    { label: '用例数', value: data?.caseCount ?? 0 },
    { label: '最近通过率', value: data?.passRate != null ? `${data.passRate}%` : '0%' },
  ];

  return (
    <Space direction="vertical" size={16} className="page-stack">
      <div>
        <Typography.Title level={3}>仪表盘</Typography.Title>
        <Typography.Text type="secondary">查看当前测试资产和最近执行概况。</Typography.Text>
      </div>
      <Row gutter={16}>
        {stats.map((item) => (
          <Col span={6} key={item.label}>
            <Card loading={isLoading}>
              <Typography.Text type="secondary">{item.label}</Typography.Text>
              <div className="stat-value">{item.value}</div>
            </Card>
          </Col>
        ))}
      </Row>
      <Card title="最近执行">
        <Table
          rowKey="id"
          dataSource={data?.recentRuns ?? []}
          loading={isLoading}
          pagination={false}
          columns={[
            { title: '执行批次', dataIndex: 'id' },
            { title: '类型', dataIndex: 'runType' },
            {
              title: '状态',
              dataIndex: 'status',
              render: (status: string) => (
                <Tag color={status === 'FINISHED' ? 'green' : 'blue'}>{status}</Tag>
              ),
            },
            {
              title: '通过率',
              render: (_: unknown, record: { passed: number; total: number; passRate: number }) =>
                `${record.passed}/${record.total} (${record.passRate}%)`,
            },
            { title: '开始时间', dataIndex: 'startedAt' },
          ]}
        />
      </Card>
    </Space>
  );
}
