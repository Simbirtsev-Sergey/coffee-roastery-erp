import { useEffect, useState } from 'react'
import { Alert, App, Button, Card, Flex, Form, Input, InputNumber, Popconfirm, Select, Space, Table } from 'antd'
import { deletePurchasePrice, getPurchasePrices, savePurchasePrice, type Catalog, type PurchasePrice, type PurchasePriceRequest } from '../api/catalogs'
import { getErrorMessage } from '../api/errors'
import { DECIMAL_STEP, decimalPlacesRule } from '../forms/decimalInput'

export default function PurchasePricesCard({ catalog }: { catalog: Catalog | null }) {
    const [form] = Form.useForm<PurchasePriceRequest>()
    const { message } = App.useApp()
    const [prices, setPrices] = useState<PurchasePrice[] | null>(null)
    const [error, setError] = useState<string | null>(null)
    const [saving, setSaving] = useState(false)
    const [revision, setRevision] = useState(0)
    const [editing, setEditing] = useState<PurchasePrice | null>(null)

    useEffect(() => {
        const controller = new AbortController()
        getPurchasePrices(controller.signal)
            .then((data) => { if (!controller.signal.aborted) setPrices(data) })
            .catch((cause: unknown) => {
                if (!controller.signal.aborted) setError(getErrorMessage(cause, 'Не удалось загрузить закупочные цены'))
            })
        return () => controller.abort()
    }, [revision])

    const reset = () => {
        setEditing(null)
        form.resetFields()
    }

    const save = async (action: () => Promise<void>, success: string, clear: boolean) => {
        setSaving(true)
        try {
            await action()
            if (clear) reset()
            setError(null)
            setRevision((value) => value + 1)
            message.success(success)
        } catch (cause) {
            message.error(getErrorMessage(cause, 'Не удалось изменить закупочную цену'))
        } finally {
            setSaving(false)
        }
    }

    const suppliers = catalog?.counterparties.filter(({ kind }) => kind === 'SUPPLIER')
        .map(({ id, name }) => ({ value: id, label: name })) ?? []
    const items = catalog?.items.filter(({ category }) => category === 'GREEN_COFFEE' || category === 'PACKAGING')
        .map(({ id, name, unit }) => ({ value: id, label: `${name} (${unit})` })) ?? []
    const missingOptions = !suppliers.length || !items.length

    return (
        <Card title="Закупочные цены">
            {error && <Alert type="error" showIcon title={error} style={{ marginBottom: 16 }} />}
            {catalog && missingOptions && (
                <Alert type="info" showIcon title="Добавьте поставщика и закупаемую позицию" style={{ marginBottom: 16 }} />
            )}
            <Form name="purchasePrice" form={form} layout="vertical" disabled={missingOptions || saving}
                onFinish={(value) => save(() => savePurchasePrice(value), 'Закупочная цена сохранена', true)}>
                <Flex gap="middle" align="end" wrap="wrap">
                    <Form.Item name="supplierId" label="Поставщик" rules={[{ required: true }]}>
                        <Select options={suppliers} showSearch optionFilterProp="label" style={{ width: 180 }} disabled={editing !== null || saving || missingOptions} />
                    </Form.Item>
                    <Form.Item name="itemId" label="Номенклатура" rules={[{ required: true }]}>
                        <Select options={items} showSearch optionFilterProp="label" style={{ width: 220 }} disabled={editing !== null || saving || missingOptions} />
                    </Form.Item>
                    <Form.Item name="validFrom" label="Действует с" rules={[{ required: true }]}>
                        <Input type="date" disabled={editing !== null || saving || missingOptions} />
                    </Form.Item>
                    <Form.Item name="unitPrice" label="Цена за единицу" rules={[{ required: true }, decimalPlacesRule]}>
                        <InputNumber<string> stringMode min="0" step={DECIMAL_STEP} style={{ width: 150 }} />
                    </Form.Item>
                    <Form.Item><Space wrap>
                        <Button type="primary" htmlType="submit" loading={saving}>Сохранить цену</Button>
                        {editing && <Button onClick={reset}>Отмена</Button>}
                    </Space></Form.Item>
                </Flex>
            </Form>
            <Table<PurchasePrice>
                rowKey={({ supplierId, itemId, validFrom }) => `${supplierId}/${itemId}/${validFrom}`}
                size="small"
                dataSource={prices ?? []}
                loading={prices === null && error === null}
                scroll={{ x: 710 }}
                columns={[
                    { title: 'Поставщик', dataIndex: 'supplierName' },
                    { title: 'Номенклатура', dataIndex: 'itemName' },
                    { title: 'Действует с', render: (_, price) => price.validFrom.split('-').reverse().join('.') },
                    { title: 'Цена за единицу', render: (_, price) => price.unitPrice.replace('.', ',') },
                    { title: 'Действия', render: (_, price) => (
                        <Space wrap>
                            <Button size="small" disabled={saving} onClick={() => {
                                const { supplierId, itemId, validFrom, unitPrice } = price
                                form.setFieldsValue({ supplierId, itemId, validFrom, unitPrice })
                                setEditing(price)
                            }}>Изменить цену</Button>
                            <Popconfirm title="Удалить запись о закупочной цене?" okText="Удалить" cancelText="Отмена"
                                okButtonProps={{ danger: true }} disabled={saving}
                                onConfirm={() => save(() => deletePurchasePrice(price), 'Закупочная цена удалена',
                                    editing?.supplierId === price.supplierId && editing.itemId === price.itemId && editing.validFrom === price.validFrom)}>
                                <Button size="small" danger disabled={saving}>Удалить</Button>
                            </Popconfirm>
                        </Space>
                    ) },
                ]}
            />
        </Card>
    )
}
