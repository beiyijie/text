import { useQuery } from '@tanstack/react-query';
import { Card, Descriptions, Drawer, Space, Statistic, Table, Typography } from 'antd';
import { useState } from 'react';
import { useParams } from 'react-router-dom';
import { getRunReport, type TestResult } from '../../api/reports';
import JsonViewer from '../../components/JsonViewer';
import StatusTag from '../../components/StatusTag';
import MethodTag from '../../components/MethodTag';

export default function RunReportPage() {
  const runId = Number(useParams().runId);
  const [active, setActive] = useState<TestResult | null>(null);
  const { data, isLoading } = useQuery({ queryKey: ['run-report', runId], queryFn: () => getRunReport(runId), enabled: Number.isFinite(runId) });

  return (
    <Space direction="vertical" size={16} className="page-stack">
      <Typography.Title level={3}>运行报告 #{runId}</Typography.Title>
      <Space size={16} wrap>
        <Card><Statistic title="总用例" value={data?.total ?? 0} /></Card>
        <Card><Statistic title="通过" value={data?.passed ?? 0} valueStyle={{ color: '#237804' }} /></Card>
        <Card><Statistic title="失败" value={data?.failed ?? 0} valueStyle={{ color: '#cf1322' }} /></Card>
        <Card><Statistic title="通过率" value={data?.passRate ?? 0} suffix="%" /></Card>
      </Space>
      <Card>
        <Table
          rowKey="id"
          loading={isLoading}
          dataSource={data?.results ?? []}
          columns={[
            { title: '结果', dataIndex: 'assertResult', width: 110, render: (value) => <StatusTag value={value} /> },
            { title: '方法', dataIndex: 'requestMethod', width: 90, render: (value) => <MethodTag method={value} /> },
            { title: '请求地址', dataIndex: 'requestUrl' },
            { title: '状态码', dataIndex: 'responseStatus', width: 100 },
            { title: '耗时', dataIndex: 'responseTimeMs', width: 100, render: (value) => `${value} ms` },
            { title: '失败原因', dataIndex: 'failReason' },
          ]}
          onRow={(record) => ({ onClick: () => setActive(record) })}
        />
      </Card>
      <Drawer title="执行详情" width={760} open={!!active} onClose={() => setActive(null)}>
        {active && (
          <Space direction="vertical" size={16} className="page-stack">
            <Descriptions bordered column={1}>
              <Descriptions.Item label="请求地址">{active.requestUrl}</Descriptions.Item>
              <Descriptions.Item label="响应状态">{active.responseStatus}</Descriptions.Item>
              <Descriptions.Item label="断言结果"><StatusTag value={active.assertResult} /></Descriptions.Item>
              <Descriptions.Item label="失败原因">{active.failReason || '-'}</Descriptions.Item>
            </Descriptions>
            <Typography.Text strong>请求 Header</Typography.Text>
            <JsonViewer value={active.requestHeadersJson} />
            <Typography.Text strong>请求 Body</Typography.Text>
            <JsonViewer value={active.requestBody} />
            <Typography.Text strong>响应 Body</Typography.Text>
            <JsonViewer value={active.responseBody} />
          </Space>
        )}
      </Drawer>
    </Space>
  );
}
