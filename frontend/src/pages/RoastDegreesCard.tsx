import { useEffect, useState } from 'react'
import { Alert, App, Button, Card, Flex, Form, Input, InputNumber, Popconfirm, Space, Table } from 'antd'
import { deleteRoastDegree, getRoastDegrees, saveRoastDegree, type RoastDegree, type RoastDegreeRequest } from '../api/catalogs'
import { getErrorMessage } from '../api/errors'
import { DECIMAL_STEP, decimalPlacesRule, lossPercentRule } from '../forms/decimalInput'

export default function RoastDegreesCard() {
    const [form] = Form.useForm<RoastDegreeRequest>()
    const { message } = App.useApp()
    const [degrees, setDegrees] = useState<RoastDegree[] | null>(null)
    const [error, setError] = useState<string | null>(null)
    const [saving, setSaving] = useState(false)
    const [editing, setEditing] = useState<number | null>(null)
    const [revision, setRevision] = useState(0)

    useEffect(() => {
        const controller = new AbortController()
        getRoastDegrees(controller.signal)
            .then((data) => { if (!controller.signal.aborted) setDegrees(data) })
            .catch((cause: unknown) => {
                if (!controller.signal.aborted) setError(getErrorMessage(cause, 'Не удалось загрузить степени обжарки'))
            })
        return () => controller.abort()
    }, [revision])

    const reset = () => {
        form.resetFields()
        setEditing(null)
    }

    const submit = async (save: () => Promise<void>, success: string, clear: boolean) => {
        setSaving(true)
        try {
            await save()
            if (clear) reset()
            setError(null)
            setRevision((value) => value + 1)
            message.success(success)
        } catch (cause) {
            message.error(getErrorMessage(cause, 'Не удалось изменить справочник степеней обжарки'))
        } finally {
            setSaving(false)
        }
    }

    return (
        <Card title="Степени обжарки">
            {error && <Alert type="error" showIcon title={error} style={{ marginBottom: 16 }} />}
            <Form name="roastDegree" form={form} layout="vertical" disabled={saving}
                onFinish={(value) => submit(() => saveRoastDegree(editing, value), 'Степень обжарки сохранена', true)}>
                <Flex gap="middle" align="end" wrap="wrap">
                    <Form.Item name="name" label="Наименование" rules={[{ required: true, whitespace: true, max: 150 }]}>
                        <Input />
                    </Form.Item>
                    <Form.Item name="lossPercent" label="Норматив ужарки, %" rules={[{ required: true }, decimalPlacesRule, lossPercentRule]}>
                        <InputNumber<string> stringMode min="0" step={DECIMAL_STEP} />
                    </Form.Item>
                    <Form.Item><Space wrap>
                        <Button type="primary" htmlType="submit" loading={saving}>{editing === null ? 'Добавить степень' : 'Сохранить степень'}</Button>
                        {editing !== null && <Button onClick={reset}>Отмена</Button>}
                    </Space></Form.Item>
                </Flex>
            </Form>
            <Table<RoastDegree> rowKey="id" size="small" dataSource={degrees ?? []} loading={degrees === null && error === null}
                columns={[
                    { title: 'Наименование', dataIndex: 'name' },
                    { title: 'Норматив ужарки, %', render: (_, degree) => degree.lossPercent.replace('.', ',') },
                    { title: 'Действия', render: (_, degree) => (
                        <Space wrap>
                            <Button size="small" disabled={saving} onClick={() => {
                                form.setFieldsValue({ name: degree.name, lossPercent: degree.lossPercent })
                                setEditing(degree.id)
                            }}>Изменить</Button>
                            <Popconfirm title={`Удалить степень «${degree.name}»?`} okText="Удалить" cancelText="Отмена"
                                okButtonProps={{ danger: true }} disabled={saving}
                                onConfirm={() => submit(() => deleteRoastDegree(degree.id), 'Степень обжарки удалена', editing === degree.id)}>
                                <Button size="small" danger disabled={saving}>Удалить</Button>
                            </Popconfirm>
                        </Space>
                    ) },
                ]} />
        </Card>
    )
}
