import { Tag } from 'antd';

const colors: Record<string, string> = {
  GET: 'green',
  POST: 'blue',
  PUT: 'orange',
  PATCH: 'purple',
  DELETE: 'red',
};

export default function MethodTag({ method }: { method: string }) {
  return <Tag color={colors[method] ?? 'default'}>{method}</Tag>;
}
