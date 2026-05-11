import { ThunderboltOutlined } from '@ant-design/icons';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Alert, Button, Descriptions, Form, InputNumber, Modal, Select, Space, Table, Typography, message } from 'antd';
import { useState } from 'react';
import { listEnvironments } from '../../../api/environments';
import {
  runEndpointPerformanceTest,
  type PerformanceTest,
  type PerformanceTestPayload,
} from '../../../api/performance';
import { listCases } from '../../../api/testCases';

interface Props {
  apiId: number;
  projectId: number;
}

export default function PerformanceTestModal({ apiId, projectId }: Props) {
  const [form] = Form.useForm<PerformanceTestPayload>();
  const queryClient = useQueryClient();
  const [open, setOpen] = useState(false);
  const [result, setResult] = useState<PerformanceTest | null>(null);

  const { data: environments = [] } = useQuery({
    queryKey: ['environments', projectId],
    queryFn: () => listEnvironments(projectId),
    enabled: open && Number.isFinite(projectId),
  });
  const { data: cases = [] } = useQuery({
    queryKey: ['cases', apiId],
    queryFn: () => listCases(apiId),
    enabled: open && Number.isFinite(apiId),
  });

  const runMutation = useMutation({
    mutationFn: (values: PerformanceTestPayload) => runEndpointPerformanceTest(apiId, values),
    onSuccess: (data) => {
      setResult(data);
      message.success('压测完成');
      queryClient.invalidateQueries({ queryKey: ['performanceTests', apiId] });
    },
  });

  function show() {
    setResult(null);
    form.setFieldsValue({ concurrency: 5, durationSeconds: 10 });
    setOpen(true);
  }

  return (
    <>
      <Button icon={<ThunderboltOutlined />} onClick={show}>
        压测
      </Button>
      <Modal
        title="接口压测"
        open={open}
        width={760}
        onCancel={() => setOpen(false)}
        footer={[
          <Button key="cancel" onClick={() => setOpen(false)}>
            关闭
          </Button>,
          <Button key="run" type="primary" loading={runMutation.isPending} onClick={() => form.submit()}>
            开始压测
          </Button>,
        ]}
      >
        <Space direction="vertical" size={16} className="page-stack">
          <Alert
            type="info"
            showIcon
            message="第一版为单机压测，建议先用小并发和短时间确认目标接口稳定。"
          />
          <Form form={form} layout="vertical" onFinish={(values) => runMutation.mutate(values)}>
            <Space size={16} className="form-row">
              <Form.Item name="envId" label="运行环境" rules={[{ required: true, message: '请选择运行环境' }]}>
                <Select
                  style={{ width: 220 }}
                  placeholder="选择环境"
                  options={environments.map((env) => ({ label: env.name, value: env.id }))}
                />
              </Form.Item>
              <Form.Item name="caseId" label="请求来源">
                <Select
                  allowClear
                  style={{ width: 260 }}
                  placeholder="直接请求接口或选择用例"
                  options={cases.map((testCase) => ({ label: testCase.name, value: testCase.id }))}
                />
              </Form.Item>
            </Space>
            <Space size={16} className="form-row">
              <Form.Item name="concurrency" label="并发数" rules={[{ required: true }]}>
                <InputNumber min={1} max={200} />
              </Form.Item>
              <Form.Item name="durationSeconds" label="持续时间（秒）" rules={[{ required: true }]}>
                <InputNumber min={1} max={600} />
              </Form.Item>
            </Space>
          </Form>

          {result && (
            <Space direction="vertical" size={12} className="page-stack">
              <Typography.Text strong>压测结果</Typography.Text>
              <Descriptions bordered column={4} size="small">
                <Descriptions.Item label="总请求">{result.totalRequests}</Descriptions.Item>
                <Descriptions.Item label="成功">{result.successRequests}</Descriptions.Item>
                <Descriptions.Item label="失败">{result.failedRequests}</Descriptions.Item>
                <Descriptions.Item label="QPS">{result.qps}</Descriptions.Item>
                <Descriptions.Item label="平均耗时">{result.avgResponseTimeMs} ms</Descriptions.Item>
                <Descriptions.Item label="P95">{result.p95ResponseTimeMs} ms</Descriptions.Item>
                <Descriptions.Item label="最大耗时">{result.maxResponseTimeMs} ms</Descriptions.Item>
                <Descriptions.Item label="并发">{result.concurrency}</Descriptions.Item>
              </Descriptions>
              <Table
                rowKey="errorMessage"
                size="small"
                pagination={false}
                dataSource={result.errors}
                columns={[
                  { title: '错误', dataIndex: 'errorMessage' },
                  { title: '次数', dataIndex: 'count', width: 100 },
                ]}
              />
            </Space>
          )}
        </Space>
      </Modal>
    </>
  );
}
