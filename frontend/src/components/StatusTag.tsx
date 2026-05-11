import { Tag } from 'antd';

const colors: Record<string, string> = {
  FINISHED: 'green',
  RUNNING: 'blue',
  PASSED: 'green',
  FAILED: 'red',
};

export default function StatusTag({ value }: { value?: string }) {
  const text = value || '-';
  return <Tag color={colors[text] || 'default'}>{text}</Tag>;
}
