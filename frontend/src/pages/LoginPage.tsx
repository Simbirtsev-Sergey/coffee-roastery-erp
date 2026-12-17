import { useState } from 'react'
import { Alert, Button, Form, Input, Spin, Typography } from 'antd'
import { LockOutlined, UserOutlined } from '@ant-design/icons'
import { Navigate, useLocation } from 'react-router'
import { useAuth } from '../auth/authContext'
import { getErrorMessage } from '../api/errors'
import CenteredPage from '../layout/CenteredPage'

interface LoginForm {
    login: string
    password: string
}

interface LocationState {
    from?: string
}

export default function LoginPage() {
    const { user, initializing, login } = useAuth()
    const location = useLocation()
    const [loading, setLoading] = useState(false)
    const [error, setError] = useState<string | null>(null)

    if (initializing) {
        return <CenteredPage title="Восстанавливаем вход"><Spin /></CenteredPage>
    }

    // Уже вошли (в том числе сразу после успешного входа) — уходим со страницы входа:
    // с временным паролем на его смену, иначе туда, куда человек шёл до входа.
    if (user) {
        const from = (location.state as LocationState | null)?.from ?? '/'
        return <Navigate to={user.mustChangePassword ? '/change-password' : from} replace />
    }

    const onFinish = async (values: LoginForm) => {
        setLoading(true)
        setError(null)
        try {
            await login(values.login.trim(), values.password)
        } catch (e) {
            setError(getErrorMessage(e, 'Не удалось войти'))
            setLoading(false)
        }
    }

    return (
        <CenteredPage title="Вход в систему">
            {error && <Alert type="error" title={error} showIcon style={{ marginBottom: 16 }} />}

            <Form layout="vertical" requiredMark={false} onFinish={onFinish} disabled={loading}>
                <Form.Item name="login" label="Логин"
                           rules={[{ required: true, whitespace: true, message: 'Введите логин' }]}>
                    <Input prefix={<UserOutlined />} autoComplete="username" autoFocus />
                </Form.Item>
                <Form.Item name="password" label="Пароль"
                           rules={[{ required: true, message: 'Введите пароль' }]}>
                    <Input.Password prefix={<LockOutlined />} autoComplete="current-password" />
                </Form.Item>
                <Button type="primary" htmlType="submit" block loading={loading}>
                    Войти
                </Button>
            </Form>

            <Typography.Paragraph type="secondary"
                                  style={{ marginTop: 16, marginBottom: 0, textAlign: 'center', fontSize: 13 }}>
                Учётные записи создаёт администратор. Если у вас нет доступа, обратитесь к нему.
            </Typography.Paragraph>
        </CenteredPage>
    )
}
