import { InboxOutlined } from '@ant-design/icons';
import { useMutation } from '@tanstack/react-query';
import { Alert, Button, Card, Form, Input, Space, Tabs, Typography, Upload, message } from 'antd';
import type { UploadProps } from 'antd';
import { useState } from 'react';
import { useParams } from 'react-router-dom';
import { importOpenApiFile, importOpenApiUrl, type ImportResult } from '../../api/imports';

export default function ImportPage() {
  const projectId = Number(useParams().projectId);
  const [result, setResult] = useState<ImportResult | null>(null);
  const [file, setFile] = useState<File | null>(null);

  const fileMutation = useMutation({
    mutationFn: () => {
      if (!file) {
        throw new Error('请选择 OpenAPI 文件');
      }
      return importOpenApiFile(projectId, file);
    },
    onSuccess: (data) => {
      setResult(data);
      message.success('导入成功');
    },
  });

  const urlMutation = useMutation({
    mutationFn: (values: { name: string; url: string; headersJson?: string }) => importOpenApiUrl(projectId, values),
    onSuccess: (data) => {
      setResult(data);
      message.success('导入成功');
    },
  });

  const uploadProps: UploadProps = {
    maxCount: 1,
    beforeUpload: (nextFile) => {
      setFile(nextFile);
      return false;
    },
    onRemove: () => setFile(null),
  };

  return (
    <Space direction="vertical" size={16} className="page-stack">
      <div>
        <Typography.Title level={3}>接口导入</Typography.Title>
        <Typography.Text type="secondary">上传 OpenAPI JSON/YAML 文件，或从 Swagger 地址拉取接口文档。</Typography.Text>
      </div>
      {result && (
        <Alert
          type="success"
          showIcon
          message={`导入完成：${result.moduleCount} 个模块，${result.endpointCount} 个接口`}
        />
      )}
      <Card>
        <Tabs
          items={[
            {
              key: 'file',
              label: '文件导入',
              children: (
                <Space direction="vertical" size={16} className="page-stack">
                  <Upload.Dragger {...uploadProps}>
                    <p className="ant-upload-drag-icon">
                      <InboxOutlined />
                    </p>
                    <p className="ant-upload-text">点击或拖拽 OpenAPI 文件到这里</p>
                    <p className="ant-upload-hint">支持 JSON/YAML 格式</p>
                  </Upload.Dragger>
                  <Button type="primary" loading={fileMutation.isPending} onClick={() => fileMutation.mutate()}>
                    开始导入
                  </Button>
                </Space>
              ),
            },
            {
              key: 'url',
              label: 'URL 导入',
              children: (
                <Form layout="vertical" onFinish={(values) => urlMutation.mutate(values)} initialValues={{ headersJson: '{}' }}>
                  <Form.Item name="name" label="文档名称" rules={[{ required: true, message: '请输入文档名称' }]}>
                    <Input />
                  </Form.Item>
                  <Form.Item name="url" label="Swagger 地址" rules={[{ required: true, message: '请输入 Swagger 地址' }]}>
                    <Input placeholder="https://example.com/v3/api-docs" />
                  </Form.Item>
                  <Form.Item name="headersJson" label="拉取 Header JSON">
                    <Input.TextArea rows={4} />
                  </Form.Item>
                  <Button type="primary" htmlType="submit" loading={urlMutation.isPending}>
                    拉取并导入
                  </Button>
                </Form>
              ),
            },
          ]}
        />
      </Card>
    </Space>
  );
}
