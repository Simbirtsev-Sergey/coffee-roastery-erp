import { useEffect, useState } from 'react'
import { Alert, App, Button, Card, Flex, Form, InputNumber, Popconfirm, Select, Space, Table } from 'antd'
import {
    deletePackagingSpecification, getPackagingSpecifications, savePackagingSpecification,
    type Catalog, type PackagingSpecification, type PackagingSpecificationRequest,
} from '../api/catalogs'
import { getErrorMessage } from '../api/errors'
import { DECIMAL_STEP, decimalPlacesRule, positiveDecimalRule } from '../forms/decimalInput'

export default function PackagingSpecificationsCard({ catalog }: { catalog: Catalog | null }) {
    const [form] = Form.useForm<PackagingSpecificationRequest>()
    const { message } = App.useApp()
    const [specifications, setSpecifications] = useState<PackagingSpecification[] | null>(null)
    const [error, setError] = useState<string | null>(null)
    const [saving, setSaving] = useState(false)
    const [editing, setEditing] = useState<number | null>(null)
    const [revision, setRevision] = useState(0)

    useEffect(() => {
        const controller = new AbortController()
        getPackagingSpecifications(controller.signal)
            .then((data) => { if (!controller.signal.aborted) setSpecifications(data) })
            .catch((cause: unknown) => {
                if (!controller.signal.aborted) setError(getErrorMessage(cause, 'Не удалось загрузить спецификации фасовки'))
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
            message.error(getErrorMessage(cause, 'Не удалось изменить спецификацию фасовки'))
        } finally {
            setSaving(false)
        }
    }

    const items = catalog?.items ?? []
    const products = items.filter(({ category }) => category === 'FINISHED_GOODS').map(({ id, name }) => ({ value: id, label: name }))
    const coffees = items.filter(({ category }) => category === 'ROASTED_COFFEE').map(({ id, name }) => ({ value: id, label: name }))
    const materialOptions = items.filter(({ category }) => category === 'PACKAGING')
        .map(({ id, name, unit }) => ({ value: id, label: `${name} (${unit})` }))
    const missingOptions = !products.length || !coffees.length || !materialOptions.length

    return (
        <Card title="Спецификации фасовки">
            {error && <Alert type="error" showIcon title={error} style={{ marginBottom: 16 }} />}
            {catalog && missingOptions && <Alert type="info" showIcon
                title="Для спецификации нужны готовая продукция, обжаренный кофе и упаковочный материал" style={{ marginBottom: 16 }} />}
            <Form name="packagingSpecification" form={form} layout="vertical" disabled={saving || missingOptions}
                initialValues={{ materials: [{}] }}
                onFinish={(value) => submit(() => savePackagingSpecification(editing, value), 'Спецификация сохранена', true)}>
                <Flex gap="middle" align="end" wrap="wrap">
                    <Form.Item name="finishedItemId" label="Готовая продукция" rules={[{ required: true }]}>
                        <Select options={products} style={{ width: 220 }} showSearch optionFilterProp="label" />
                    </Form.Item>
                    <Form.Item name="roastedCoffeeId" label="Обжаренный кофе" rules={[{ required: true }]}>
                        <Select options={coffees} style={{ width: 220 }} showSearch optionFilterProp="label" />
                    </Form.Item>
                    <Form.Item name="netWeightKg" label="Масса нетто упаковки, кг" rules={[{ required: true }, decimalPlacesRule, positiveDecimalRule]}>
                        <InputNumber<string> stringMode min="0" step={DECIMAL_STEP} style={{ width: 175 }} />
                    </Form.Item>
                </Flex>
                <Form.List name="materials">
                    {(fields, { add, remove }) => (
                        <>
                            {fields.map(({ key, name }) => (
                                <Flex key={key} gap="middle" align="end" wrap="wrap">
                                    <Form.Item name={[name, 'itemId']} label="Упаковочный материал" rules={[{ required: true }]}>
                                        <Select options={materialOptions} style={{ width: 255 }} showSearch optionFilterProp="label" />
                                    </Form.Item>
                                    <Form.Item name={[name, 'quantity']} label="Расход на упаковку" rules={[{ required: true }, decimalPlacesRule, positiveDecimalRule]}>
                                        <InputNumber<string> stringMode min="0" step={DECIMAL_STEP} style={{ width: 150 }} />
                                    </Form.Item>
                                    {fields.length > 1 && <Form.Item><Button onClick={() => remove(name)}>Убрать</Button></Form.Item>}
                                </Flex>
                            ))}
                            <Form.Item><Button onClick={() => add()}>Добавить материал</Button></Form.Item>
                        </>
                    )}
                </Form.List>
                <Form.Item><Space wrap>
                    <Button type="primary" htmlType="submit" loading={saving}>
                        {editing === null ? 'Добавить спецификацию' : 'Сохранить спецификацию'}
                    </Button>
                    {editing !== null && <Button onClick={reset}>Отмена</Button>}
                </Space></Form.Item>
            </Form>
            <Table<PackagingSpecification> rowKey="id" size="small" dataSource={specifications ?? []}
                loading={specifications === null && error === null} scroll={{ x: 780 }} columns={[
                    { title: 'Готовая продукция', dataIndex: 'finishedItemName' },
                    { title: 'Обжаренный кофе', dataIndex: 'roastedCoffeeName' },
                    { title: 'Масса нетто, кг', render: (_, spec) => spec.netWeightKg.replace('.', ',') },
                    { title: 'Нормы на упаковку', render: (_, spec) => (
                        <Flex vertical>
                            {spec.materials.map(({ itemId, itemName, quantity, unit }) => (
                                <span key={itemId}>{itemName} — {quantity.replace('.', ',')} {unit}</span>
                            ))}
                        </Flex>
                    ) },
                    { title: 'Действия', render: (_, spec) => (
                        <Space wrap>
                            <Button size="small" disabled={saving} onClick={() => {
                                const { finishedItemId, roastedCoffeeId, netWeightKg, materials } = spec
                                form.setFieldsValue({ finishedItemId, roastedCoffeeId, netWeightKg,
                                    materials: materials.map(({ itemId, quantity }) => ({ itemId, quantity })) })
                                setEditing(spec.id)
                            }}>Изменить</Button>
                            <Popconfirm title={`Удалить спецификацию «${spec.finishedItemName}»?`} okText="Удалить" cancelText="Отмена"
                                okButtonProps={{ danger: true }} disabled={saving}
                                onConfirm={() => submit(() => deletePackagingSpecification(spec.id), 'Спецификация удалена', editing === spec.id)}>
                                <Button size="small" danger disabled={saving}>Удалить</Button>
                            </Popconfirm>
                        </Space>
                    ) },
                ]} />
        </Card>
    )
}
