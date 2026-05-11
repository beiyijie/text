import { SaveOutlined } from '@ant-design/icons';
import { useMutation, useQuery } from '@tanstack/react-query';
import { Button, Card, Form, Input, Select, Space, Switch, Typography, message } from 'antd';
import { useEffect } from 'react';
import { getAiConfig, saveAiConfig, type AiConfigPayload } from '../../api/aiConfig';

export default function AiConfigPage() {
  const [form] = Form.useForm<AiConfigPayload>();
  const { data, isLoading } = useQuery({
    queryKey: ['ai-config'],
    queryFn: getAiConfig,
  });

  useEffect(() => {
    if (data) {
      form.setFieldsValue({
        enabled: data.enabled,
        provider: data.provider || 'OPENAI_COMPATIBLE',
        baseUrl: data.baseUrl,
        model: data.model,
      });
    }
  }, [data, form]);

  const saveMutation = useMutation({
    mutationFn: saveAiConfig,
    onSuccess: () => message.success('AI 配置已保存'),
    onError: (error) => message.error(error.message),
  });

  return (
    <Space direction="vertical" size={16} className="page-stack">
      <div>
        <Typography.Title level={3}>AI 配置</Typography.Title>
        <Typography.Text type="secondary">配置 OpenAI 兼容接口后，接口详情页可以使用 AI 生成测试用例。</Typography.Text>
      </div>
      <Card loading={isLoading}>
        <Form
          form={form}
          layout="vertical"
          initialValues={{ enabled: false, provider: 'OPENAI_COMPATIBLE' }}
          onFinish={(values) => saveMutation.mutate(values)}
        >
          <Form.Item name="enabled" label="启用 AI 生成" valuePropName="checked">
            <Switch />
          </Form.Item>
          <Form.Item name="provider" label="供应商" rules={[{ required: true }]}>
            <Select options={[{ label: 'OpenAI 兼容接口', value: 'OPENAI_COMPATIBLE' }]} />
          </Form.Item>
          <Form.Item name="baseUrl" label="Base URL" rules={[{ required: true, message: '请输入 Base URL' }]}>
            <Input placeholder="https://api.deepseek.com/v1" />
          </Form.Item>
          <Form.Item name="model" label="模型" rules={[{ required: true, message: '请输入模型名称' }]}>
            <Input placeholder="deepseek-chat / gpt-4o-mini" />
          </Form.Item>
          <Form.Item
            name="apiKey"
            label={data?.hasApiKey ? 'API Key（已保存，留空沿用）' : 'API Key'}
            rules={[{ required: !data?.hasApiKey, message: '请输入 API Key' }]}
          >
            <Input.Password autoComplete="off" />
          </Form.Item>
          <Button type="primary" icon={<SaveOutlined />} htmlType="submit" loading={saveMutation.isPending}>
            保存配置
          </Button>
        </Form>
      </Card>
    </Space>
  );
}
