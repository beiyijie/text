import { useQuery } from '@tanstack/react-query';
import { Card, Descriptions, Space, Tabs, Typography } from 'antd';
import { useParams } from 'react-router-dom';
import { getEndpoint } from '../../api/endpoints';
import MethodTag from '../../components/MethodTag';
import EndpointCasesTab from './components/EndpointCasesTab';

export default function EndpointDetailPage() {
  const apiId = Number(useParams().apiId);
  const { data } = useQuery({ queryKey: ['endpoint', apiId], queryFn: () => getEndpoint(apiId) });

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
            { key: 'records', label: '执行记录', children: <Typography.Text type="secondary">执行记录将在执行模块实现。</Typography.Text> },
          ]}
        />
      </Card>
    </Space>
  );
}
