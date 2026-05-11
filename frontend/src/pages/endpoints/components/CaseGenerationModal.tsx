import { useMutation, useQueryClient } from '@tanstack/react-query';
import { Button, Input, InputNumber, Modal, Select, Space, Table, Tag, message } from 'antd';
import { useState } from 'react';
import { generateCases, saveGeneratedCases, type CaseDraft } from '../../../api/generation';

export default function CaseGenerationModal({ apiId }: { apiId: number }) {
  const queryClient = useQueryClient();
  const [open, setOpen] = useState(false);
  const [drafts, setDrafts] = useState<CaseDraft[]>([]);
  const [selectedKeys, setSelectedKeys] = useState<React.Key[]>([]);
  const [source, setSource] = useState<string>('');

  const generateMutation = useMutation({
    mutationFn: () => generateCases(apiId),
    onSuccess: (data) => {
      setDrafts(data.drafts);
      setSelectedKeys(data.drafts.map((_, index) => index));
      setSource(data.source);
      setOpen(true);
    },
  });

  const saveMutation = useMutation({
    mutationFn: () => saveGeneratedCases(apiId, selectedKeys.map((key) => drafts[Number(key)])),
    onSuccess: () => {
      message.success('生成用例已保存');
      queryClient.invalidateQueries({ queryKey: ['cases', apiId] });
      setOpen(false);
    },
  });

  function updateDraft(index: number, patch: Partial<CaseDraft>) {
    setDrafts((current) => current.map((draft, itemIndex) => (itemIndex === index ? { ...draft, ...patch } : draft)));
  }

  return (
    <>
      <Button loading={generateMutation.isPending} onClick={() => generateMutation.mutate()}>
        生成用例
      </Button>
      <Modal
        title={
          <Space>
            生成用例草稿
            {source && <Tag color={source === 'AI' ? 'purple' : 'blue'}>{source}</Tag>}
          </Space>
        }
        width={980}
        open={open}
        onCancel={() => setOpen(false)}
        onOk={() => saveMutation.mutate()}
        confirmLoading={saveMutation.isPending}
        okText="保存选中用例"
      >
        <Table
          rowKey={(_, index) => String(index)}
          dataSource={drafts}
          pagination={false}
          rowSelection={{ selectedRowKeys: selectedKeys, onChange: setSelectedKeys }}
          columns={[
            {
              title: '用例名称',
              dataIndex: 'name',
              render: (value, _, index) => <Input value={value} onChange={(event) => updateDraft(index, { name: event.target.value })} />,
            },
            {
              title: '类型',
              dataIndex: 'caseType',
              width: 140,
              render: (value, _, index) => (
                <Select
                  value={value}
                  style={{ width: 120 }}
                  onChange={(caseType) => updateDraft(index, { caseType })}
                  options={['POSITIVE', 'NEGATIVE', 'BOUNDARY', 'AUTH', 'SECURITY'].map((item) => ({ label: item, value: item }))}
                />
              ),
            },
            {
              title: '优先级',
              dataIndex: 'priority',
              width: 100,
              render: (value, _, index) => (
                <Select
                  value={value}
                  style={{ width: 80 }}
                  onChange={(priority) => updateDraft(index, { priority })}
                  options={['P0', 'P1', 'P2'].map((item) => ({ label: item, value: item }))}
                />
              ),
            },
            {
              title: '预期状态码',
              dataIndex: 'expectedStatus',
              width: 130,
              render: (value, _, index) => (
                <InputNumber min={100} max={599} value={value} onChange={(expectedStatus) => updateDraft(index, { expectedStatus: expectedStatus || 200 })} />
              ),
            },
            {
              title: '说明',
              dataIndex: 'description',
              render: (value, _, index) => <Input value={value} onChange={(event) => updateDraft(index, { description: event.target.value })} />,
            },
          ]}
        />
        <Space direction="vertical" size={8} className="page-stack" style={{ marginTop: 16 }}>
          {drafts.map((draft, index) => (
            <details key={index}>
              <summary>{draft.name || `草稿 ${index + 1}`} 请求与断言</summary>
              <Space direction="vertical" size={8} className="page-stack">
                <Input.TextArea rows={3} value={draft.requestHeadersJson} onChange={(event) => updateDraft(index, { requestHeadersJson: event.target.value })} />
                <Input.TextArea rows={3} value={draft.requestParamsJson} onChange={(event) => updateDraft(index, { requestParamsJson: event.target.value })} />
                <Input.TextArea rows={5} value={draft.requestBodyJson} onChange={(event) => updateDraft(index, { requestBodyJson: event.target.value })} />
                <Input.TextArea rows={4} value={draft.assertRulesJson} onChange={(event) => updateDraft(index, { assertRulesJson: event.target.value })} />
              </Space>
            </details>
          ))}
        </Space>
      </Modal>
    </>
  );
}
