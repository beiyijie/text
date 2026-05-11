import { useMutation, useQueryClient } from '@tanstack/react-query';
import { Button, Modal, Space, Table, Tag, message } from 'antd';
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
            { title: '用例名称', dataIndex: 'name' },
            { title: '类型', dataIndex: 'caseType', width: 120 },
            { title: '优先级', dataIndex: 'priority', width: 90 },
            { title: '预期状态码', dataIndex: 'expectedStatus', width: 110 },
            { title: '说明', dataIndex: 'description' },
          ]}
        />
      </Modal>
    </>
  );
}
