import { Card, Typography } from 'antd';

export default function CaseListPage() {
  return (
    <Card>
      <Typography.Title level={3}>测试用例</Typography.Title>
      <Typography.Text type="secondary">
        当前 MVP 的用例维护入口在接口详情页中。跨接口用例检索将在主链路稳定后补充。
      </Typography.Text>
    </Card>
  );
}
