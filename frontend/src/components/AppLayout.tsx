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

  const workspaceItems: MenuProps['items'] = [
    { key: '/dashboard', icon: <DashboardOutlined />, label: '仪表盘' },
    { key: '/projects', icon: <FolderOpenOutlined />, label: '项目管理' },
    { key: '/ai-config', icon: <RobotOutlined />, label: 'AI 配置' },
  ];

  const projectItems: MenuProps['items'] = [
    {
      key: projectPath(projectId, '/environments'),
      icon: <CloudServerOutlined />,
      label: '环境管理',
    },
    {
      key: projectPath(projectId, '/imports'),
      icon: <FileSearchOutlined />,
      label: '接口导入',
    },
    {
      key: projectPath(projectId, '/endpoints'),
      icon: <ApiOutlined />,
      label: '接口列表',
    },
    {
      key: projectPath(projectId, '/cases'),
      icon: <CodeOutlined />,
      label: '测试用例',
    },
    {
      key: projectPath(projectId, '/runs'),
      icon: <PlayCircleOutlined />,
      label: '执行记录',
    },
    {
      key: projectPath(projectId, '/reports'),
      icon: <BarChartOutlined />,
      label: '测试报告',
    },
  ];
  const selectedWorkspaceKey = location.pathname.startsWith('/ai-config')
    ? '/ai-config'
    : location.pathname.startsWith('/projects') && !projectId
      ? '/projects'
      : location.pathname === '/dashboard'
        ? '/dashboard'
        : '';
  const selectedProjectKey = projectItems
    .map((item) => String(item?.key))
    .find((key) => key !== '/projects' && location.pathname.startsWith(key));
  const pageMeta = getPageMeta(location.pathname, Boolean(projectId));

  function logout() {
    localStorage.removeItem('apitestforge.token');
    navigate('/login', { replace: true });
  }

  return (
    <Layout className="app-shell">
      <Sider width={232} className="app-sider">
        <div className="brand">
          <span className="brand-mark">
            <ApiOutlined />
          </span>
          <span className="brand-text">ApiTestForge</span>
        </div>
        <div className="nav-block">
          <div className="nav-label">工作台</div>
          <Menu
            mode="inline"
            selectedKeys={selectedWorkspaceKey ? [selectedWorkspaceKey] : []}
            items={workspaceItems}
            onClick={({ key }) => navigate(key)}
          />
        </div>
        <div className="nav-block">
          <div className="nav-label">当前项目</div>
          {projectId ? (
            <Menu
              mode="inline"
              selectedKeys={selectedProjectKey ? [selectedProjectKey] : []}
              items={projectItems}
              onClick={({ key }) => navigate(key)}
            />
          ) : (
            <div className="project-empty">
              <Typography.Text type="secondary">选择一个项目后，可进入环境、接口、用例和报告。</Typography.Text>
              <Button size="small" type="link" onClick={() => navigate('/projects')}>
                去选择项目
              </Button>
            </div>
          )}
        </div>
      </Sider>
      <Layout>
        <Header className="app-header">
          <Space direction="vertical" size={2}>
            <Typography.Text strong>{pageMeta.title}</Typography.Text>
            <Typography.Text type="secondary">{pageMeta.subtitle}</Typography.Text>
          </Space>
          <Button icon={<LogoutOutlined />} onClick={logout}>
            退出
          </Button>
        </Header>
        <Content className="app-content">
          <div className="content-inner">
            <Outlet />
          </div>
        </Content>
      </Layout>
    </Layout>
  );
}

function getPageMeta(pathname: string, hasProject: boolean) {
  if (pathname === '/dashboard') {
    return { title: '接口测试工坊', subtitle: '资产概览、最近执行和快速入口' };
  }
  if (pathname === '/projects') {
    return { title: '项目管理', subtitle: '管理测试项目和进入项目工作区' };
  }
  if (pathname === '/ai-config') {
    return { title: 'AI 配置', subtitle: '配置接口测试用例生成模型' };
  }
  if (hasProject) {
    if (pathname.includes('/environments')) return { title: '环境管理', subtitle: '维护接口运行环境和变量' };
    if (pathname.includes('/imports')) return { title: '接口导入', subtitle: '从 OpenAPI 或 Swagger 导入接口' };
    if (pathname.includes('/endpoints')) return { title: '接口工作区', subtitle: '查看接口、维护用例、执行测试和发起压测' };
    if (pathname.includes('/cases')) return { title: '测试用例', subtitle: '集中查看和管理项目用例' };
    if (pathname.includes('/runs')) return { title: '执行记录', subtitle: '查看接口测试执行历史' };
    if (pathname.includes('/reports')) return { title: '测试报告', subtitle: '分析通过率和失败原因' };
    return { title: '项目工作台', subtitle: '项目资产、环境和测试入口' };
  }
  return { title: '接口测试工坊', subtitle: '请选择项目开始工作' };
}
