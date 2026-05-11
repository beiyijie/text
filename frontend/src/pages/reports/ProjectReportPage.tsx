import { useQuery } from '@tanstack/react-query';
import { Card, Col, Row, Space, Statistic, Table, Typography } from 'antd';
import { useParams } from 'react-router-dom';
import { getProjectReport } from '../../api/reports';
import StatusTag from '../../components/StatusTag';

export default function ProjectReportPage() {
  const projectId = Number(useParams().projectId);
  const { data, isLoading } = useQuery({
    queryKey: ['project-report', projectId],
    queryFn: () => getProjectReport(projectId),
    enabled: Number.isFinite(projectId),
  });

  return (
    <Space direction="vertical" size={16} className="page-stack">
      <Typography.Title level={3}>测试报告</Typography.Title>
      <Row gutter={16}>
        <Col span={6}><Card><Statistic title="最近运行" value={data?.recentRuns ?? 0} /></Card></Col>
        <Col span={6}><Card><Statistic title="执行用例" value={data?.totalCases ?? 0} /></Card></Col>
        <Col span={6}><Card><Statistic title="失败数" value={data?.failed ?? 0} valueStyle={{ color: '#cf1322' }} /></Card></Col>
        <Col span={6}><Card><Statistic title="通过率" value={data?.passRate ?? 0} suffix="%" /></Card></Col>
      </Row>
      <Card title="最近失败">
        <Table
          rowKey="id"
          loading={isLoading}
          dataSource={data?.recentFailures ?? []}
          pagination={false}
          columns={[
            { title: '结果', dataIndex: 'assertResult', width: 110, render: (value) => <StatusTag value={value} /> },
            { title: '请求地址', dataIndex: 'requestUrl' },
            { title: '失败原因', dataIndex: 'failReason' },
          ]}
        />
      </Card>
      <Card title="慢接口">
        <Table
          rowKey="id"
          loading={isLoading}
          dataSource={data?.slowestResults ?? []}
          pagination={false}
          columns={[
            { title: '请求地址', dataIndex: 'requestUrl' },
            { title: '状态码', dataIndex: 'responseStatus', width: 100 },
            { title: '耗时', dataIndex: 'responseTimeMs', width: 120, render: (value) => `${value} ms` },
          ]}
        />
      </Card>
    </Space>
  );
}
