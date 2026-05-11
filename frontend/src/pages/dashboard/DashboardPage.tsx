import { Card, Col, Row, Space, Table, Tag, Typography } from 'antd';

const stats = [
  { label: '项目数', value: 0 },
  { label: '接口数', value: 0 },
  { label: '用例数', value: 0 },
  { label: '最近通过率', value: '0%' },
];

export default function DashboardPage() {
  return (
    <Space direction="vertical" size={16} className="page-stack">
      <div>
        <Typography.Title level={3}>仪表盘</Typography.Title>
        <Typography.Text type="secondary">查看当前测试资产和最近执行概况。</Typography.Text>
      </div>
      <Row gutter={16}>
        {stats.map((item) => (
          <Col span={6} key={item.label}>
            <Card>
              <Typography.Text type="secondary">{item.label}</Typography.Text>
              <div className="stat-value">{item.value}</div>
            </Card>
          </Col>
        ))}
      </Row>
      <Card title="最近执行">
        <Table
          rowKey="id"
          dataSource={[]}
          pagination={false}
          columns={[
            { title: '执行批次', dataIndex: 'id' },
            { title: '范围', dataIndex: 'scope' },
            { title: '状态', render: () => <Tag>暂无</Tag> },
            { title: '通过率', dataIndex: 'passRate' },
          ]}
        />
      </Card>
    </Space>
  );
}
