import { useEffect, useState } from 'react'
import { Alert, App, Button, Card, Form, Input, Select, Table, Typography } from 'antd'
import { createUser, getUsers, type NewUserRequest, type UserDto } from '../api/users'
import { getErrorMessage } from '../api/errors'
import { ROLE_LABELS, type Role } from '../auth/roles'

const ROLE_OPTIONS = (Object.keys(ROLE_LABELS) as Role[])
    .map((role) => ({ value: role, label: ROLE_LABELS[role] }))

export default function UsersPage() {
    const [form] = Form.useForm<NewUserRequest>()
    const { message } = App.useApp()
    const [loading, setLoading] = useState(false)
    const [error, setError] = useState<string | null>(null)
    const [users, setUsers] = useState<UserDto[]>([])
    const [usersLoading, setUsersLoading] = useState(true)
    const [usersError, setUsersError] = useState<string | null>(null)
    const [listVersion, setListVersion] = useState(0)

    useEffect(() => {
        const controller = new AbortController()
        const { signal } = controller

        setUsersLoading(true)
        setUsersError(null)

        getUsers(signal)
            .then((data) => {
                if (!signal.aborted) {
                    setUsers(data)
                }
            })
            .catch((error: unknown) => {
                if (!signal.aborted) {
                    setUsersError(getErrorMessage(error, 'Не удалось загрузить список пользователей'))
                }
            })
            .finally(() => {
                if (!signal.aborted) {
                    setUsersLoading(false)
                }
            })

        return () => controller.abort()
    }, [listVersion])

    const onFinish = async (values: NewUserRequest) => {
        setLoading(true)
        setError(null)

        try {
            const user = await createUser({
                login: values.login.trim(),
                fullName: values.fullName.trim(),
                email: values.email.trim(),
                role: values.role,
            })

            message.success(`Пользователь ${user.login} создан`)
            form.resetFields()
            setListVersion((version) => version + 1)
        } catch (error) {
            setError(getErrorMessage(error, 'Не удалось создать пользователя'))
        } finally {
            setLoading(false)
        }
    }

    return (
        <>
            <Card style={{ maxWidth: 560 }}>
                <Typography.Title level={3} style={{ marginTop: 0 }}>
                    Новый пользователь
                </Typography.Title>

                <Alert
                    type="info"
                    showIcon
                    style={{ marginBottom: 16 }}
                    title="Система создаст временный пароль. Сотрудник сменит его при первом входе."
                />

                {error && (
                    <Alert type="error" title={error} showIcon style={{ marginBottom: 16 }} />
                )}

                <Form
                    form={form}
                    layout="vertical"
                    requiredMark={false}
                    onFinish={onFinish}
                    disabled={loading}
                >
                    <Form.Item
                        name="fullName"
                        label="ФИО"
                        rules={[
                            { required: true, whitespace: true, message: 'Введите ФИО' },
                            { max: 150, message: 'Не длиннее 150 символов' },
                        ]}
                    >
                        <Input autoComplete="off" />
                    </Form.Item>

                    <Form.Item
                        name="login"
                        label="Логин"
                        extra="Латинские буквы, цифры, точка, дефис и подчёркивание"
                        rules={[
                            { required: true, message: 'Введите логин' },
                            { max: 50, message: 'Не длиннее 50 символов' },
                            { pattern: /^[A-Za-z0-9._-]+$/, message: 'Недопустимые символы в логине' },
                        ]}
                    >
                        <Input autoComplete="off" />
                    </Form.Item>

                    <Form.Item
                        name="email"
                        label="Email"
                        rules={[
                            { required: true, message: 'Введите email' },
                            { type: 'email', message: 'Некорректный email' },
                            { max: 150, message: 'Не длиннее 150 символов' },
                        ]}
                    >
                        <Input autoComplete="off" />
                    </Form.Item>

                    <Form.Item
                        name="role"
                        label="Роль"
                        rules={[{ required: true, message: 'Выберите роль' }]}
                    >
                        <Select options={ROLE_OPTIONS} placeholder="Выберите роль" />
                    </Form.Item>

                    <Button type="primary" htmlType="submit" loading={loading}>
                        Создать пользователя
                    </Button>
                </Form>
            </Card>

            <Card title="Список пользователей" style={{ marginTop: 16 }}>
                {usersError && (
                    <Alert
                        type="error"
                        title={usersError}
                        showIcon
                        style={{ marginBottom: 16 }}
                    />
                )}

                <Table<UserDto>
                    rowKey="id"
                    dataSource={users}
                    loading={usersLoading}
                    pagination={false}
                    scroll={{ x: 640 }}
                    locale={{ emptyText: 'Пользователи не найдены' }}
                    columns={[
                        { title: 'ФИО', dataIndex: 'fullName' },
                        { title: 'Логин', dataIndex: 'login' },
                        { title: 'Email', dataIndex: 'email' },
                        {
                            title: 'Роль',
                            key: 'role',
                            render: (_, user) => ROLE_LABELS[user.role],
                        },
                    ]}
                />
            </Card>
        </>
    )
}