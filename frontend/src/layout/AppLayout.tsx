import type { ReactNode } from 'react'
import { Avatar, Button, Dropdown, Flex, Layout, Menu, Tag, theme } from 'antd'
import type { MenuProps } from 'antd'
import { AppstoreOutlined, BarChartOutlined, DownloadOutlined, HomeOutlined, InboxOutlined, KeyOutlined, LogoutOutlined, ShoppingCartOutlined, ShopOutlined, TeamOutlined, UserOutlined } from '@ant-design/icons'
import { Outlet, useLocation, useMatch, useNavigate } from 'react-router'
import { useAuth } from '../auth/authContext'
import { ROLE_LABELS, type Role } from '../auth/roles'

interface NavItem {
    path: string
    label: string
    icon: ReactNode
    // Кому виден пункт. Если не указано — всем.
    roles?: Role[]
}

// Пункты бокового меню. Новые разделы (заказы, склад, производство...) добавляются сюда.
// Не забудьте добавить и маршрут в App.tsx (для разделов с ролями — внутри RequireRole).
const NAV_ITEMS: NavItem[] = [
    { path: '/', label: 'Главная', icon: <HomeOutlined /> },
    { path: '/users', label: 'Пользователи', icon: <TeamOutlined />, roles: ['ADMIN'] },
    { path: '/catalogs', label: 'Справочники', icon: <AppstoreOutlined />,
        roles: ['PRODUCTION_MANAGER', 'DIRECTOR', 'PROCUREMENT_MANAGER'] },
    { path: '/reports', label: 'Отчёты', icon: <BarChartOutlined />, roles: ['DIRECTOR'] },
    { path: '/production', label: 'Производство', icon: <InboxOutlined />, roles: ['PRODUCTION_MANAGER'] },
    { path: '/purchase-orders', label: 'Закупки', icon: <ShoppingCartOutlined />, roles: ['PROCUREMENT_MANAGER'] },
    { path: '/sales/orders', label: 'Продажи', icon: <ShopOutlined />, roles: ['SALES_MANAGER'] },
    { path: '/warehouse/stock', label: 'Остатки', icon: <InboxOutlined />, roles: ['STOREKEEPER'] },
    { path: '/warehouse/purchase-receipts', label: 'Приёмка поставок', icon: <DownloadOutlined />, roles: ['STOREKEEPER'] },
]

// Каркас рабочих страниц: меню слева, шапка с пользователем сверху, страница в центре.
export default function AppLayout() {
    const { user, logout, loggingOut } = useAuth()
    const navigate = useNavigate()
    const location = useLocation()
    const usersPage = useMatch('/users')
    const { token } = theme.useToken()

    if (!user) {
        return null
    }

    const menuItems: MenuProps['items'] = NAV_ITEMS
        .filter((item) => !item.roles || item.roles.includes(user.role))
        .filter((item) => !usersPage || item.path !== '/catalogs')
        .map((item) => ({ key: item.path, icon: item.icon, label: item.label }))

    const userMenuItems: MenuProps['items'] = [
        { key: 'password', icon: <KeyOutlined />, label: 'Сменить пароль', disabled: loggingOut },
        { type: 'divider' },
        { key: 'logout', icon: <LogoutOutlined />, label: 'Выйти', danger: true, disabled: loggingOut },
    ]

    const onUserMenuClick: MenuProps['onClick'] = async ({ key }) => {
        if (key === 'password') {
            navigate('/change-password')
        }
        if (key === 'logout' && await logout()) {
            navigate('/login', { replace: true })
        }
    }

    return (
        <Layout style={{ minHeight: '100vh' }}>
            <Layout.Sider theme="light" breakpoint="lg" collapsedWidth={0}
                          style={{
                              position: 'sticky',
                              top: 0,
                              alignSelf: 'flex-start',
                              height: '100dvh',
                              zIndex: 1,
                              borderRight: `1px solid ${token.colorBorderSecondary}`,
                          }}>
                <nav aria-label="Основное меню" style={{ height: '100%', overflow: 'auto' }}>
                    <div style={{ padding: '20px 24px', fontSize: 18, fontWeight: 600 }}>
                        ☕ Coffee ERP
                    </div>
                    <Menu mode="inline" items={menuItems} selectedKeys={[location.pathname]}
                          onClick={({ key }) => navigate(key)} style={{ borderInlineEnd: 'none' }} />
                </nav>
            </Layout.Sider>

            <Layout>
                <Layout.Header style={{
                    display: 'flex',
                    justifyContent: 'flex-end',
                    alignItems: 'center',
                    padding: '0 24px',
                    background: token.colorBgContainer,
                    borderBottom: `1px solid ${token.colorBorderSecondary}`,
                }}>
                    <Dropdown menu={{ items: userMenuItems, onClick: onUserMenuClick }} trigger={['click']}>
                        <Button type="text" loading={loggingOut} style={{ height: 'auto', padding: '4px 8px' }}>
                            <Flex align="center" gap={8}>
                                <Avatar size="small" icon={<UserOutlined />}
                                        style={{ backgroundColor: token.colorPrimary }} />
                                <span>{user.fullName}</span>
                                <Tag style={{ marginInlineEnd: 0 }}>{ROLE_LABELS[user.role]}</Tag>
                            </Flex>
                        </Button>
                    </Dropdown>
                </Layout.Header>

                <Layout.Content style={{ padding: 24 }}>
                    <Outlet />
                </Layout.Content>
            </Layout>
        </Layout>
    )
}
