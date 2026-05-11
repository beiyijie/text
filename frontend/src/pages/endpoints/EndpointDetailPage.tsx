import { useQuery } from '@tanstack/react-query';
import { Card, Descriptions, Space, Table, Tabs, Tag, Typography } from 'antd';
import { useParams } from 'react-router-dom';
import { getEndpoint } from '../../api/endpoints';
import { listEndpointRuns } from '../../api/reports';
import MethodTag from '../../components/MethodTag';
import EndpointCasesTab from './components/EndpointCasesTab';

export default function EndpointDetailPage() {
  const apiId = Number(useParams().apiId);
  const { data } = useQuery({ queryKey: ['endpoint', apiId], queryFn: () => getEndpoint(apiId) });
  const { data: runs, isLoading: runsLoading } = useQuery({
    queryKey: ['endpointRuns', apiId],
    queryFn: () => listEndpointRuns(apiId),
  });

  return (
    <Space direction="vertical" size={16} className="page-stack">
      <div>
        <Typography.Title level={3}>{data?.name ?? '接口详情'}</Typography.Title>
        {data && (
          <Space>
            <MethodTag method={data.method} />
            <Typography.Text code>{data.path}</Typography.Text>
          </Space>
        )}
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
