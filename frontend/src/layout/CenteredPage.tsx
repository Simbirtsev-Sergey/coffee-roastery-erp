import type { ReactNode } from 'react'
import { Card, Flex, Typography, theme } from 'antd'

// Карточка по центру экрана: общий вид для страниц входа и смены пароля.
export default function CenteredPage({ title, children }: { title: string, children: ReactNode }) {
    const { token } = theme.useToken()

    return (
        <Flex align="center" justify="center"
              style={{ minHeight: '100vh', padding: 16, background: token.colorBgLayout }}>
            <Card style={{ width: '100%', maxWidth: 400 }}>
                <Flex vertical align="center" gap={4} style={{ marginBottom: 24 }}>
                    <div style={{ fontSize: 40, lineHeight: 1 }}>☕</div>
                    <Typography.Title level={3} style={{ margin: 0 }}>{title}</Typography.Title>
                </Flex>
                {children}
            </Card>
        </Flex>
    )
}
