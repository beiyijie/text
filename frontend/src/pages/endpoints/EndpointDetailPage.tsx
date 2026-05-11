import { useQuery } from '@tanstack/react-query';
import { Card, Descriptions, Space, Table, Tabs, Tag, Typography } from 'antd';
import { useParams } from 'react-router-dom';
import { getEndpoint } from '../../api/endpoints';
import { listEndpointPerformanceTests } from '../../api/performance';
import { listEndpointRuns } from '../../api/reports';
import MethodTag from '../../components/MethodTag';
import EndpointCasesTab from './components/EndpointCasesTab';
import PerformanceTestModal from './components/PerformanceTestModal';

export default function EndpointDetailPage() {
  const apiId = Number(useParams().apiId);
  const projectId = Number(useParams().projectId);
  const { data } = useQuery({ queryKey: ['endpoint', apiId], queryFn: () => getEndpoint(apiId) });
  const { data: runs, isLoading: runsLoading } = useQuery({
    queryKey: ['endpointRuns', apiId],
    queryFn: () => listEndpointRuns(apiId),
  });
  const { data: performanceTests, isLoading: performanceLoading } = useQuery({
    queryKey: ['performanceTests', apiId],
    queryFn: () => listEndpointPerformanceTests(apiId),
  });

  return (
    <Space direction="vertical" size={16} className="page-stack">
      <div className="page-heading">
        <div>
          <Typography.Title level={3}>{data?.name ?? '接口详情'}</Typography.Title>
          {data && (
            <Space>
              <MethodTag method={data.method} />
              <Typography.Text code>{data.path}</Typography.Text>
            </Space>
          )}
        </div>
        {data && <PerformanceTestModal apiId={data.id} projectId={projectId} />}
      </div>
      <Card>
        <Tabs
          items={[
            {
              key: 'overview',
              label: '接口信息',
              children: (
                <Descriptions bordered column={1}>
                  <Descriptions.Item label="接口名称">{data?.name}</Descriptions.Item>
                  <Descriptions.Item label="请求路径">{data?.path}</Descriptions.Item>
                  <Descriptions.Item label="接口描述">{data?.description || '-'}</Descriptions.Item>
                </Descriptions>
              ),
            },
            {
              key: 'schema',
              label: '参数与响应',
              children: (
                <Space direction="vertical" size={16} className="page-stack">
                  <Typography.Text strong>请求结构</Typography.Text>
                  <pre className="json-block">{data?.requestSchemaJson || '{}'}</pre>
                  <Typography.Text strong>响应结构</Typography.Text>
                  <pre className="json-block">{data?.responseSchemaJson || '{}'}</pre>
                </Space>
              ),
            },
            { key: 'cases', label: '测试用例', children: data ? <EndpointCasesTab apiId={data.id} /> : null },
            {
              key: 'performance',
              label: '压测记录',
              children: (
                <Table
                  rowKey="id"
                  dataSource={performanceTests ?? []}
                  loading={performanceLoading}
                  pagination={{ pageSize: 10 }}
                  columns={[
                    { title: '任务ID', dataIndex: 'id' },
                    { title: '并发', dataIndex: 'concurrency' },
                    { title: '持续时间', dataIndex: 'durationSeconds', render: (value: number) => `${value}s` },
                    { title: '总请求', dataIndex: 'totalRequests' },
                    { title: '成功/失败', render: (_: unknown, r: { successRequests: number; failedRequests: number }) => `${r.successRequests}/${r.failedRequests}` },
                    { title: 'QPS', dataIndex: 'qps' },
                    { title: '平均耗时', dataIndex: 'avgResponseTimeMs', render: (value: number) => `${value} ms` },
                    { title: 'P95', dataIndex: 'p95ResponseTimeMs', render: (value: number) => `${value} ms` },
                    { title: '开始时间', dataIndex: 'startedAt' },
                  ]}
                />
              ),
            },
            {
              key: 'records',
              label: '执行记录',
              children: (
                <Table
                  rowKey="id"
                  dataSource={runs ?? []}
                  loading={runsLoading}
                  pagination={{ pageSize: 10 }}
                  columns={[
                    { title: '批次ID', dataIndex: 'id' },
                    {
                      title: '状态',
                      dataIndex: 'status',
                      render: (s: string) => <Tag color={s === 'FINISHED' ? 'green' : 'blue'}>{s}</Tag>,
                    },
                    {
                      title: '结果',
                      render: (_: unknown, r: { passed: number; total: number }) => `${r.passed}/${r.total}`,
                    },
                    {
                      title: '通过率',
                      dataIndex: 'passRate',
                      render: (v: number) => `${v}%`,
                    },
                    { title: '开始时间', dataIndex: 'startedAt' },
                  ]}
                />
              ),
            },
          ]}
        />
      </Card>
    </Space>
  );
}
