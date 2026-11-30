import { useEffect, useState } from 'react'
import {
    Alert,
    App,
    Button,
    Card,
    Form,
    Input,
    Popconfirm,
    Select,
    Table,
    Typography,
} from 'antd'
import { getErrorMessage } from '../api/errors'
import {
    createUser,
    getUsers,
    resetPassword,
    type NewUserRequest,
    type UserDto,
} from '../api/users'
import { useAuth } from '../auth/authContext'
import { ROLE_LABELS, type Role } from '../auth/roles'

const ROLE_OPTIONS = (Object.keys(ROLE_LABELS) as Role[])
    .map((role) => ({ value: role, label: ROLE_LABELS[role] }))

export default function UsersPage() {
    const [form] = Form.useForm<NewUserRequest>()
    const { message } = App.useApp()
    const { user: currentUser } = useAuth()

    const [creating, setCreating] = useState(false)
    const [createError, setCreateError] = useState<string | null>(null)
    const [users, setUsers] = useState<UserDto[]>([])
    const [usersLoading, setUsersLoading] = useState(true)
    const [usersError, setUsersError] = useState<string | null>(null)
    const [listVersion, setListVersion] = useState(0)
    const [resettingUserId, setResettingUserId] = useState<number | null>(null)

    useEffect(() => {
        const controller = new AbortController()
        const { signal } = controller

        getUsers(signal)
            .then((data) => {
                if (!signal.aborted) {
                    setUsers(data)
                }
            })
            .catch((error: unknown) => {
                if (!signal.aborted) {
                    setUsersError(
                        getErrorMessage(error, 'Не удалось загрузить список пользователей'),
                    )
                }
            })
            .finally(() => {
                if (!signal.aborted) {
                    setUsersLoading(false)
                }
            })

        return () => controller.abort()
    }, [listVersion])

    const reloadUsers = () => {
        setUsersLoading(true)
        setUsersError(null)
        setListVersion((version) => version + 1)
    }

    const onFinish = async (values: NewUserRequest) => {
        setCreating(true)
        setCreateError(null)

        try {
            const { user, emailSent } = await createUser({
                login: values.login.trim(),
                fullName: values.fullName.trim(),
                email: values.email.trim(),
                role: values.role,
            })

            if (emailSent) {
                message.success(`Пользователь ${user.login} создан. Письмо отправлено.`)
            } else {
                message.warning(
                    `Пользователь ${user.login} создан, но письмо отправить не удалось. ` +
                    'Чтобы отправить новый временный пароль, используйте «Сбросить пароль» в списке.',
                    8,
                )
            }

            form.resetFields()
            reloadUsers()
        } catch (error) {
            setCreateError(getErrorMessage(error, 'Не удалось создать пользователя'))
        } finally {
            setCreating(false)
        }
    }

    const onResetPassword = async (userId: number) => {
        setResettingUserId(userId)

        try {
            const { user, emailSent } = await resetPassword(userId)

            if (emailSent) {
                message.success(
                    `Пароль пользователя ${user.login} сброшен. Новый пароль отправлен на email.`,
                )
            } else {
                message.warning(
                    `Пароль пользователя ${user.login} сброшен, но письмо отправить не удалось. ` +
                    'Повторный сброс выпустит новый временный пароль.',
                    8,
                )
            }
        } catch (error) {
            message.error(getErrorMessage(error, 'Не удалось сбросить пароль'))
        } finally {
            setResettingUserId(null)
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
                    title="Сотрудник получит временный пароль по email и сменит его при первом входе."
                />

                {createError && (
                    <Alert
                        type="error"
                        title={createError}
                        showIcon
                        style={{ marginBottom: 16 }}
                    />
                )}

                <Form
                    form={form}
                    layout="vertical"
                    requiredMark={false}
                    onFinish={onFinish}
                    disabled={creating}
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
                            {
                                pattern: /^[A-Za-z0-9._-]+$/,
                                message: 'Недопустимые символы в логине',
                            },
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

                    <Button type="primary" htmlType="submit" loading={creating}>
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
                    scroll={{ x: 800 }}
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
                        {
                            title: 'Действия',
                            key: 'actions',
                            render: (_, user) => {
                                if (user.id === currentUser?.id) {
                                    return null
                                }

                                return (
                                    <Popconfirm
                                        title={`Сбросить пароль для ${user.login}?`}
                                        description="Текущий пароль перестанет работать."
                                        okText="Сбросить"
                                        cancelText="Отмена"
                                        okButtonProps={{ danger: true }}
                                        disabled={resettingUserId !== null}
                                        onConfirm={() => onResetPassword(user.id)}
                                    >
                                        <Button
                                            size="small"
                                            loading={resettingUserId === user.id}
                                            disabled={resettingUserId !== null}
                                        >
                                            Сбросить пароль
                                        </Button>
                                    </Popconfirm>
                                )
                            },
                        },
                    ]}
                />
            </Card>
        </>
    )
}