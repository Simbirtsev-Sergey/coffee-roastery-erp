import { useState } from 'react'
import { Button, Card, Form, Input, message } from 'antd'
import { register } from '../api/auth'

interface FormValues {
    login: string
    fullName: string
    email: string
    password: string
    confirm: string
}

export default function RegisterPage() {
    const [form] = Form.useForm<FormValues>()
    const [loading, setLoading] = useState(false)
    const [messageApi, contextHolder] = message.useMessage()

    const onFinish = async (values: FormValues) => {
        const { login, fullName, email, password } = values
        setLoading(true)
        try {
            const user = await register({ login, fullName, email, password })
            messageApi.success(`Пользователь ${user.login} зарегистрирован`)
            form.resetFields()
        } catch (error) {
            console.error(error)
            messageApi.error('Не удалось зарегистрироваться')
        } finally {
            setLoading(false)
        }
    }

    return (
        <Card title="Регистрация" style={{ maxWidth: 420, margin: '80px auto' }}>
            {contextHolder}
            <Form form={form} layout="vertical" onFinish={onFinish}>
                <Form.Item name="login" label="Логин" rules={[{ required: true, message: 'Введите логин' }]}>
                    <Input />
                </Form.Item>
                <Form.Item name="fullName" label="ФИО" rules={[{ required: true, message: 'Введите ФИО' }]}>
                    <Input />
                </Form.Item>
                <Form.Item name="email" label="Email"
                           rules={[{ required: true, type: 'email', message: 'Введите корректный email' }]}>
                    <Input />
                </Form.Item>
                <Form.Item name="password" label="Пароль"
                           rules={[{ required: true, min: 8, message: 'Не короче 8 символов' }]}>
                    <Input.Password />
                </Form.Item>
                <Form.Item name="confirm" label="Повторите пароль" dependencies={['password']}
                           rules={[
                               { required: true, message: 'Повторите пароль' },
                               ({ getFieldValue }) => ({
                                   validator: (_, value) =>
                                       !value || getFieldValue('password') === value
                                           ? Promise.resolve()
                                           : Promise.reject(new Error('Пароли не совпадают')),
                               }),
                           ]}>
                    <Input.Password />
                </Form.Item>
                <Button type="primary" htmlType="submit" loading={loading} block>
                    Зарегистрироваться
                </Button>
            </Form>
        </Card>
    )
}