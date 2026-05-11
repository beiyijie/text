import {
  ApiOutlined,
  BarChartOutlined,
  CloudServerOutlined,
  CodeOutlined,
  DashboardOutlined,
  FileSearchOutlined,
  FolderOpenOutlined,
  LogoutOutlined,
  PlayCircleOutlined,
  RobotOutlined,
} from '@ant-design/icons';
import { Button, Layout, Menu, Space, Typography } from 'antd';
import type { MenuProps } from 'antd';
import { Outlet, useLocation, useNavigate, useParams } from 'react-router-dom';

const { Header, Sider, Content } = Layout;

function projectPath(projectId: string | undefined, suffix: string) {
  return projectId ? `/projects/${projectId}${suffix}` : '/projects';
}

export default function AppLayout() {
  const navigate = useNavigate();
  const location = useLocation();
  const { projectId } = useParams();

  const items: MenuProps['items'] = [
    { key: '/dashboard', icon: <DashboardOutlined />, label: '仪表盘' },
    { key: '/projects', icon: <FolderOpenOutlined />, label: '项目管理' },
    { key: '/ai-config', icon: <RobotOutlined />, label: 'AI 配置' },
    {
      key: projectPath(projectId, '/environments'),
      icon: <CloudServerOutlined />,
      label: '环境管理',
      disabled: !projectId,
    },
    {
      key: projectPath(projectId, '/imports'),
      icon: <FileSearchOutlined />,
      label: '接口导入',
      disabled: !projectId,
    },
    {
      key: projectPath(projectId, '/endpoints'),
      icon: <ApiOutlined />,
      label: '接口列表',
      disabled: !projectId,
    },
    {
      key: projectPath(projectId, '/cases'),
      icon: <CodeOutlined />,
      label: '测试用例',
      disabled: !projectId,
    },
    {
      key: projectPath(projectId, '/runs'),
      icon: <PlayCircleOutlined />,
      label: '执行记录',
      disabled: !projectId,
    },
    {
      key: projectPath(projectId, '/reports'),
      icon: <BarChartOutlined />,
      label: '测试报告',
      disabled: !projectId,
    },
  ];

  function logout() {
    localStorage.removeItem('apitestforge.token');
    navigate('/login', { replace: true });
  }

  return (
    <Layout className="app-shell">
      <Sider width={232} className="app-sider">
        <div className="brand">
          <ApiOutlined />
          <span>ApiTestForge</span>
        </div>
        <Menu
          mode="inline"
          selectedKeys={[location.pathname]}
          items={items}
          onClick={({ key }) => navigate(key)}
        />
      </Sider>
      <Layout>
        <Header className="app-header">
          <Space direction="vertical" size={0}>
            <Typography.Text strong>接口测试工坊</Typography.Text>
            <Typography.Text type="secondary">MVP 工作台</Typography.Text>
          </Space>
          <Button icon={<LogoutOutlined />} onClick={logout}>
            退出
          </Button>
        </Header>
        <Content className="app-content">
          <Outlet />
        </Content>
      </Layout>
    </Layout>
  );
}
