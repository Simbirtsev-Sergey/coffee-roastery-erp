import { Card, Descriptions, Typography } from 'antd'
import { useAuth } from '../auth/authContext'
import { ROLE_LABELS } from '../auth/roles'

export default function HomePage() {
    const { user } = useAuth()

    if (!user) {
        return null
    }

    return (
        <Card style={{ maxWidth: 640 }}>
            <Typography.Title level={3} style={{ marginTop: 0 }}>
                Добро пожаловать, {user.fullName}!
            </Typography.Title>
            <Typography.Paragraph type="secondary">
                Разделы системы будут появляться в боковом меню по мере разработки.
            </Typography.Paragraph>
            <Descriptions column={1} size="small" bordered
                          items={[
                              { key: 'login', label: 'Логин', children: user.login },
                              { key: 'email', label: 'Email', children: user.email },
                              { key: 'role', label: 'Роль', children: ROLE_LABELS[user.role] },
                          ]} />
        </Card>
    )
}
