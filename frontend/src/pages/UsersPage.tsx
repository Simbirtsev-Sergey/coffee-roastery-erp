import { useEffect, useState } from 'react'
import {
    Alert,
    App,
    Button,
    Card,
    Form,
    Input,
    Modal,
    Popconfirm,
    Select,
    Space,
    Table,
    Tag,
    Typography,
} from 'antd'
import type { FormItemProps } from 'antd'
import { getErrorMessage } from '../api/errors'
import {
    createUser,
    deleteUser,
    getUsers,
    resetPassword,
    updateUser,
    updateUserStatus,
    type NewUserRequest,
    type UpdateUserRequest,
    type UserDto,
} from '../api/users'
import { useAuth } from '../auth/authContext'
import { ROLE_LABELS, type Role } from '../auth/roles'

const ROLE_OPTIONS = (Object.keys(ROLE_LABELS) as Role[])
    .map((role) => ({ value: role, label: ROLE_LABELS[role] }))

const fullNameRules: FormItemProps['rules'] = [
    { required: true, whitespace: true, message: 'Введите ФИО' },
    { max: 150, message: 'Не длиннее 150 символов' },
]
const emailRules: FormItemProps['rules'] = [
    { required: true, message: 'Введите email' },
    { type: 'email', message: 'Некорректный email' },
    { max: 254, message: 'Не длиннее 254 символов' },
]
const roleRules: FormItemProps['rules'] = [{ required: true, message: 'Выберите роль' }]

export default function UsersPage() {
    const [form] = Form.useForm<NewUserRequest>()
    const [editForm] = Form.useForm<UpdateUserRequest>()
    const { message } = App.useApp()
    const { user: currentUser, logout } = useAuth()

    const [creating, setCreating] = useState(false)
    const [createError, setCreateError] = useState<string | null>(null)
    const [users, setUsers] = useState<UserDto[]>([])
    const [usersLoading, setUsersLoading] = useState(true)
    const [usersError, setUsersError] = useState<string | null>(null)
    const [listVersion, setListVersion] = useState(0)
    const [resettingUserId, setResettingUserId] = useState<number | null>(null)
    const [updatingStatusUserId, setUpdatingStatusUserId] = useState<number | null>(null)
    const [editingUser, setEditingUser] = useState<UserDto | null>(null)
    const [savingUser, setSavingUser] = useState(false)
    const [editError, setEditError] = useState<string | null>(null)
    const [deletingUserId, setDeletingUserId] = useState<number | null>(null)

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

    const onUpdateUserStatus = async (user: UserDto, enabled: boolean) => {
        setUpdatingStatusUserId(user.id)

        try {
            await updateUserStatus(user.id, enabled)
            message.success(enabled
                ? `Учётная запись ${user.login} разблокирована`
                : `Учётная запись ${user.login} заблокирована`)

            if (!enabled && user.id === currentUser?.id && await logout()) {
                return
            }
            reloadUsers()
        } catch (error) {
            message.error(getErrorMessage(error, 'Не удалось изменить статус учётной записи'))
        } finally {
            setUpdatingStatusUserId(null)
        }
    }

    const openEdit = (user: UserDto) => {
        editForm.setFieldsValue({ fullName: user.fullName, email: user.email, role: user.role })
        setEditError(null)
        setEditingUser(user)
    }

    const onSaveUser = async (values: UpdateUserRequest) => {
        if (!editingUser) return

        setSavingUser(true)
        setEditError(null)
        try {
            await updateUser(editingUser.id, {
                fullName: values.fullName.trim(),
                email: values.email.trim(),
                role: values.role,
            })
            message.success(`Данные пользователя ${editingUser.login} обновлены`)
            setEditingUser(null)
            if (editingUser.id === currentUser?.id && values.role !== currentUser.role && await logout()) {
                return
            }
            reloadUsers()
        } catch (error) {
            setEditError(getErrorMessage(error, 'Не удалось сохранить данные пользователя'))
        } finally {
            setSavingUser(false)
        }
    }

    const onDeleteUser = async (user: UserDto) => {
        setDeletingUserId(user.id)
        try {
            await deleteUser(user.id)
            message.success(`Учётная запись ${user.login} удалена`)
            if (user.id === currentUser?.id && await logout()) {
                return
            }
            reloadUsers()
        } catch (error) {
            message.error(getErrorMessage(error, 'Не удалось удалить учётную запись'))
        } finally {
            setDeletingUserId(null)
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
                    <Form.Item name="fullName" label="ФИО" rules={fullNameRules}>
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

                    <Form.Item name="email" label="Email" rules={emailRules}>
                        <Input autoComplete="off" />
                    </Form.Item>

                    <Form.Item name="role" label="Роль" rules={roleRules}>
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
                    scroll={{ x: 1100 }}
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
                            title: 'Статус',
                            key: 'status',
                            render: (_, user) => (
                                <Tag color={user.enabled ? 'success' : 'error'}>
                                    {user.enabled ? 'Активна' : 'Заблокирована'}
                                </Tag>
                            ),
                        },
                        {
                            title: 'Действия',
                            key: 'actions',
                            render: (_, user) => {
                                const isCurrentUser = user.id === currentUser?.id
                                const statusAction = user.enabled ? 'Заблокировать' : 'Разблокировать'
                                const accessChangePending = usersLoading || updatingStatusUserId !== null
                                    || deletingUserId !== null || savingUser

                                return (
                                    <Space wrap>
                                        <Button size="small" disabled={accessChangePending} onClick={() => openEdit(user)}>
                                            Изменить
                                        </Button>
                                        {!isCurrentUser && user.enabled && (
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
                                        )}
                                        <Popconfirm
                                            title={`${statusAction} учётную запись ${user.login}?`}
                                            description={user.enabled && isCurrentUser
                                                ? 'При блокировке своей учётной записи вы выйдете из системы.'
                                                : undefined}
                                            okText={statusAction}
                                            cancelText="Отмена"
                                            okButtonProps={{ danger: user.enabled }}
                                            disabled={accessChangePending}
                                            onConfirm={() => onUpdateUserStatus(user, !user.enabled)}
                                        >
                                            <Button
                                                size="small"
                                                danger={user.enabled}
                                                loading={updatingStatusUserId === user.id}
                                                disabled={accessChangePending}
                                            >
                                                {statusAction}
                                            </Button>
                                        </Popconfirm>
                                        <Popconfirm
                                            title={`Удалить учётную запись ${user.login}?`}
                                            description={isCurrentUser
                                                ? 'Удаление завершит ваш сеанс и удалит учётную запись без возможности восстановления.'
                                                : 'Учётная запись будет удалена без возможности восстановления.'}
                                            okText="Удалить"
                                            cancelText="Отмена"
                                            okButtonProps={{ danger: true }}
                                            disabled={accessChangePending}
                                            onConfirm={() => onDeleteUser(user)}
                                        >
                                            <Button size="small" danger loading={deletingUserId === user.id} disabled={accessChangePending}>
                                                Удалить
                                            </Button>
                                        </Popconfirm>
                                    </Space>
                                )
                            },
                        },
                    ]}
                />
            </Card>

            <Modal
                title={editingUser && `Изменить учётную запись ${editingUser.login}`}
                open={editingUser !== null}
                forceRender
                okText="Сохранить"
                cancelText="Отмена"
                confirmLoading={savingUser}
                onOk={() => editForm.submit()}
                onCancel={() => { if (!savingUser) setEditingUser(null) }}
            >
                {editError && <Alert type="error" showIcon title={editError} style={{ marginBottom: 16 }} />}
                <Form form={editForm} name="editUser" layout="vertical" onFinish={onSaveUser} disabled={savingUser}>
                    <Form.Item name="fullName" label="ФИО" rules={fullNameRules}>
                        <Input autoComplete="off" />
                    </Form.Item>
                    <Form.Item name="email" label="Email" rules={emailRules}>
                        <Input autoComplete="off" />
                    </Form.Item>
                    <Form.Item name="role" label="Роль" rules={roleRules}>
                        <Select options={ROLE_OPTIONS} placeholder="Выберите роль" />
                    </Form.Item>
                </Form>
            </Modal>
        </>
    )
}
