import { useState } from 'react'
import { Alert, App, Button, Form, Input } from 'antd'
import { useNavigate } from 'react-router'
import { useAuth } from '../auth/authContext'
import { getErrorMessage } from '../api/errors'
import CenteredPage from '../layout/CenteredPage'

interface ChangePasswordForm {
    currentPassword: string
    newPassword: string
    confirm: string
}

export default function ChangePasswordPage() {
    const { user, changePassword, logout, loggingOut } = useAuth()
    const navigate = useNavigate()
    const { message } = App.useApp()
    const [loading, setLoading] = useState(false)
    const [error, setError] = useState<string | null>(null)

    if (!user) {
        return null
    }

    // forced — человек вошёл с временным паролем и обязан его сменить.
    const forced = user.mustChangePassword

    const onFinish = async (values: ChangePasswordForm) => {
        setLoading(true)
        setError(null)
        try {
            await changePassword(values.currentPassword, values.newPassword)
            message.success('Пароль изменён')
            navigate('/', { replace: true })
        } catch (e) {
            setError(getErrorMessage(e, 'Не удалось сменить пароль'))
            setLoading(false)
        }
    }

    const onLogout = async () => {
        if (await logout()) {
            navigate('/login', { replace: true })
        }
    }

    return (
        <CenteredPage title="Смена пароля">
            {forced && (
                <Alert type="info" showIcon style={{ marginBottom: 16 }}
                       title="Вы вошли с временным паролем. Чтобы начать работу, придумайте новый пароль." />
            )}
            {error && <Alert type="error" title={error} showIcon style={{ marginBottom: 16 }} />}

            <Form layout="vertical" requiredMark={false} onFinish={onFinish} disabled={loading || loggingOut}>
                <Form.Item name="currentPassword" label={forced ? 'Временный пароль' : 'Текущий пароль'}
                           rules={[{ required: true, message: 'Введите текущий пароль' }]}>
                    <Input.Password autoComplete="current-password" autoFocus />
                </Form.Item>

                <Form.Item name="newPassword" label="Новый пароль" dependencies={['currentPassword']}
                           rules={[
                               { required: true, message: 'Введите новый пароль' },
                               { min: 8, max: 72, message: 'Пароль должен содержать от 8 до 72 символов' },
                               ({ getFieldValue }) => ({
                                   validator: (_, value) =>
                                       !value || value !== getFieldValue('currentPassword')
                                           ? Promise.resolve()
                                           : Promise.reject(new Error('Новый пароль должен отличаться от текущего')),
                               }),
                           ]}>
                    <Input.Password autoComplete="new-password" />
                </Form.Item>

                <Form.Item name="confirm" label="Повторите новый пароль" dependencies={['newPassword']}
                           rules={[
                               { required: true, message: 'Повторите новый пароль' },
                               ({ getFieldValue }) => ({
                                   validator: (_, value) =>
                                       !value || value === getFieldValue('newPassword')
                                           ? Promise.resolve()
                                           : Promise.reject(new Error('Пароли не совпадают')),
                               }),
                           ]}>
                    <Input.Password autoComplete="new-password" />
                </Form.Item>

                <Button type="primary" htmlType="submit" block loading={loading}>
                    Сменить пароль
                </Button>
            </Form>

            {forced ? (
                <Button type="link" block style={{ marginTop: 8 }} loading={loggingOut}
                        disabled={loading} onClick={onLogout}>
                    Выйти
                </Button>
            ) : (
                <Button type="link" block style={{ marginTop: 8 }} onClick={() => navigate('/')}>
                    Назад
                </Button>
            )}
        </CenteredPage>
    )
}
