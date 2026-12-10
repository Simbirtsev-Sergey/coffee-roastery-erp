import { useEffect, useState } from 'react'
import { Alert, App, Button, Card, Flex, Form, Input, InputNumber, Select, Table } from 'antd'
import type { Catalog } from '../api/catalogs'
import { getErrorMessage } from '../api/errors'
import { getSalesPrices, saveSalesPrice, type SalesPrice, type SalesPriceRequest } from '../api/sales'

export default function SalesPricesCard({ catalog }: { catalog: Catalog | null }) {
    const [form] = Form.useForm<SalesPriceRequest>()
    const { message } = App.useApp()
    const [prices, setPrices] = useState<SalesPrice[] | null>(null)
    const [error, setError] = useState<string | null>(null)
    const [saving, setSaving] = useState(false)
    const [revision, setRevision] = useState(0)

    useEffect(() => {
        const controller = new AbortController()
        getSalesPrices(controller.signal)
            .then((data) => { if (!controller.signal.aborted) setPrices(data) })
            .catch((cause: unknown) => {
                if (!controller.signal.aborted) setError(getErrorMessage(cause, 'Не удалось загрузить продажные цены'))
            })
        return () => controller.abort()
    }, [revision])

    const onFinish = async (values: SalesPriceRequest) => {
        setSaving(true)
        try {
            await saveSalesPrice({ ...values, buyerId: values.buyerId ?? null })
            form.resetFields()
            setError(null)
            setRevision((value) => value + 1)
            message.success('Продажная цена сохранена')
        } catch (cause) {
            message.error(getErrorMessage(cause, 'Не удалось сохранить продажную цену'))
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
            <Form name="salesPrice" form={form} layout="vertical" onFinish={onFinish} disabled={!items.length || saving}>
                <Flex gap="middle" align="start" wrap="wrap">
                    <Form.Item name="buyerId" label="Покупатель">
                        <Select options={buyers} allowClear showSearch optionFilterProp="label"
                                placeholder="Базовая цена" style={{ width: 180 }} />
                    </Form.Item>
                    <Form.Item name="itemId" label="Готовая продукция" rules={[{ required: true }]}>
                        <Select options={items} showSearch optionFilterProp="label" style={{ width: 220 }} />
                    </Form.Item>
                    <Form.Item name="validFrom" label="Действует с" rules={[{ required: true }]}>
                        <Input type="date" />
                    </Form.Item>
                    <Form.Item name="unitPrice" label="Цена за упаковку" rules={[{ required: true }]}>
                        <InputNumber<string> stringMode min="0" style={{ width: 150 }} />
                    </Form.Item>
                    <Form.Item label=" "><Button type="primary" htmlType="submit" loading={saving}>Сохранить продажную цену</Button></Form.Item>
                </Flex>
            </Form>
            <Table<SalesPrice> rowKey={({ buyerId, itemId, validFrom }) => `${buyerId}/${itemId}/${validFrom}`}
                size="small" dataSource={prices ?? []} loading={prices === null && error === null} scroll={{ x: 550 }}
                columns={[
                    { title: 'Покупатель', render: (_, price) => price.buyerName ?? 'Базовая цена' },
                    { title: 'Продукция', dataIndex: 'itemName' },
                    { title: 'Действует с', render: (_, price) => price.validFrom.split('-').reverse().join('.') },
                    { title: 'Цена за упаковку', render: (_, price) => price.unitPrice.replace('.', ',') },
                ]} />
        </Card>
    )
}
