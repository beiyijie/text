import { useQuery } from '@tanstack/react-query';
import { Button, Card, Space, Table, Typography } from 'antd';
import { useNavigate, useParams } from 'react-router-dom';
import { listRuns } from '../../api/reports';
import StatusTag from '../../components/StatusTag';

export default function RunListPage() {
  const navigate = useNavigate();
  const projectId = Number(useParams().projectId);
  const { data = [], isLoading } = useQuery({
    queryKey: ['runs', projectId],
    queryFn: () => listRuns(projectId),
    enabled: Number.isFinite(projectId),
  });

  return (
    <Space direction="vertical" size={16} className="page-stack">
      <Typography.Title level={3}>执行记录</Typography.Title>
      <Card>
        <Table
          rowKey="id"
          loading={isLoading}
          dataSource={data}
          columns={[
            { title: '运行编号', dataIndex: 'id', width: 100 },
            { title: '类型', dataIndex: 'runType', width: 110 },
            { title: '状态', dataIndex: 'status', width: 110, render: (value) => <StatusTag value={value} /> },
            { title: '总数', dataIndex: 'total', width: 90 },
            { title: '通过', dataIndex: 'passed', width: 90 },
            { title: '失败', dataIndex: 'failed', width: 90 },
            { title: '通过率', dataIndex: 'passRate', render: (value) => `${value}%` },
            { title: '开始时间', dataIndex: 'startedAt' },
            {
              title: '操作',
              width: 120,
              render: (_, record) => (
                <Button type="link" onClick={() => navigate(`/projects/${projectId}/runs/${record.id}`)}>
                  查看报告
                </Button>
              ),
            },
          ]}
        />
      </Card>
    </Space>
  );
}
