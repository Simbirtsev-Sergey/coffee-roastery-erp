import { useEffect, useState } from 'react'
import { Alert, App, Button, Card, Flex, Form, Input, InputNumber, Popconfirm, Select, Space, Table } from 'antd'
import type { Catalog } from '../api/catalogs'
import { getErrorMessage } from '../api/errors'
import { deleteSalesPrice, getSalesPrices, saveSalesPrice, type SalesPrice, type SalesPriceRequest } from '../api/sales'
import { DECIMAL_STEP, decimalPlacesRule } from '../forms/decimalInput'

export default function SalesPricesCard({ catalog }: { catalog: Catalog | null }) {
    const [form] = Form.useForm<SalesPriceRequest>()
    const { message } = App.useApp()
    const [prices, setPrices] = useState<SalesPrice[] | null>(null)
    const [error, setError] = useState<string | null>(null)
    const [saving, setSaving] = useState(false)
    const [revision, setRevision] = useState(0)
    const [editing, setEditing] = useState<SalesPrice | null>(null)

    useEffect(() => {
        const controller = new AbortController()
        getSalesPrices(controller.signal)
            .then((data) => { if (!controller.signal.aborted) setPrices(data) })
            .catch((cause: unknown) => {
                if (!controller.signal.aborted) setError(getErrorMessage(cause, 'Не удалось загрузить продажные цены'))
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
            message.error(getErrorMessage(cause, 'Не удалось изменить продажную цену'))
        } finally {
            setSaving(false)
        }
    }

    const buyers = catalog?.counterparties.filter(({ kind }) => kind === 'BUYER')
        .map(({ id, name }) => ({ value: id, label: name })) ?? []
    const items = catalog?.items.filter(({ category }) => category === 'FINISHED_GOODS')
        .map(({ id, name }) => ({ value: id, label: name })) ?? []

    return (
        <Card title="Продажные цены">
            {error && <Alert type="error" showIcon title={error} style={{ marginBottom: 16 }} />}
            {catalog && !items.length && (
                <Alert type="info" showIcon title="Добавьте позицию готовой продукции" style={{ marginBottom: 16 }} />
            )}
            <Form name="salesPrice" form={form} layout="vertical" disabled={!items.length || saving}
                onFinish={(value) => save(() => saveSalesPrice({ ...value, buyerId: value.buyerId ?? null }), 'Продажная цена сохранена', true)}>
                <Flex gap="middle" align="start" wrap="wrap">
                    <Form.Item name="buyerId" label="Покупатель">
                        <Select options={buyers} allowClear showSearch optionFilterProp="label"
                                placeholder="Базовая цена" style={{ width: 180 }} disabled={editing !== null || saving || !items.length} />
                    </Form.Item>
                    <Form.Item name="itemId" label="Готовая продукция" rules={[{ required: true }]}>
                        <Select options={items} showSearch optionFilterProp="label" style={{ width: 220 }} disabled={editing !== null || saving || !items.length} />
                    </Form.Item>
                    <Form.Item name="validFrom" label="Действует с" rules={[{ required: true }]}>
                        <Input type="date" disabled={editing !== null || saving || !items.length} />
                    </Form.Item>
                    <Form.Item name="unitPrice" label="Цена за упаковку" rules={[{ required: true }, decimalPlacesRule]}>
                        <InputNumber<string> stringMode min="0" step={DECIMAL_STEP} style={{ width: 150 }} />
                    </Form.Item>
                    <Form.Item label=" "><Space wrap>
                        <Button type="primary" htmlType="submit" loading={saving}>Сохранить продажную цену</Button>
                        {editing && <Button onClick={reset}>Отмена</Button>}
                    </Space></Form.Item>
                </Flex>
            </Form>
            <Table<SalesPrice> rowKey={({ buyerId, itemId, validFrom }) => `${buyerId}/${itemId}/${validFrom}`}
                size="small" dataSource={prices ?? []} loading={prices === null && error === null} scroll={{ x: 710 }}
                columns={[
                    { title: 'Покупатель', render: (_, price) => price.buyerName ?? 'Базовая цена' },
                    { title: 'Продукция', dataIndex: 'itemName' },
                    { title: 'Действует с', render: (_, price) => price.validFrom.split('-').reverse().join('.') },
                    { title: 'Цена за упаковку', render: (_, price) => price.unitPrice.replace('.', ',') },
                    { title: 'Действия', render: (_, price) => (
                        <Space wrap>
                            <Button size="small" disabled={saving} onClick={() => {
                                const { buyerId, itemId, validFrom, unitPrice } = price
                                form.setFieldsValue({ buyerId, itemId, validFrom, unitPrice })
                                setEditing(price)
                            }}>Изменить цену</Button>
                            <Popconfirm title="Удалить запись о продажной цене?" okText="Удалить" cancelText="Отмена"
                                okButtonProps={{ danger: true }} disabled={saving}
                                onConfirm={() => save(() => deleteSalesPrice(price), 'Продажная цена удалена',
                                    editing?.buyerId === price.buyerId && editing.itemId === price.itemId && editing.validFrom === price.validFrom)}>
                                <Button size="small" danger disabled={saving}>Удалить</Button>
                            </Popconfirm>
                        </Space>
                    ) },
                ]} />
        </Card>
    )
}
