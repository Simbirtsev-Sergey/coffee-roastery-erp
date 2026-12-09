import { useEffect, useState } from 'react'
import { Alert, App, Button, Card, Flex, Form, Input, InputNumber, Select, Table } from 'antd'
import { getPurchasePrices, savePurchasePrice, type Catalog, type PurchasePrice, type PurchasePriceRequest } from '../api/catalogs'
import { getErrorMessage } from '../api/errors'

export default function PurchasePricesCard({ catalog }: { catalog: Catalog | null }) {
    const [form] = Form.useForm<PurchasePriceRequest>()
    const { message } = App.useApp()
    const [prices, setPrices] = useState<PurchasePrice[] | null>(null)
    const [error, setError] = useState<string | null>(null)
    const [saving, setSaving] = useState(false)
    const [revision, setRevision] = useState(0)

    useEffect(() => {
        const controller = new AbortController()
        getPurchasePrices(controller.signal)
            .then((data) => { if (!controller.signal.aborted) setPrices(data) })
            .catch((cause: unknown) => {
                if (!controller.signal.aborted) setError(getErrorMessage(cause, 'Не удалось загрузить закупочные цены'))
            })
        return () => controller.abort()
    }, [revision])

    const onFinish = async (request: PurchasePriceRequest) => {
        setSaving(true)
        try {
            await savePurchasePrice(request)
            form.resetFields()
            setError(null)
            setRevision((value) => value + 1)
            message.success('Закупочная цена сохранена')
        } catch (cause) {
            message.error(getErrorMessage(cause, 'Не удалось сохранить закупочную цену'))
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
            <Form name="purchasePrice" form={form} layout="vertical" onFinish={onFinish} disabled={missingOptions || saving}>
                <Flex gap="middle" align="end" wrap="wrap">
                    <Form.Item name="supplierId" label="Поставщик" rules={[{ required: true }]}>
                        <Select options={suppliers} showSearch optionFilterProp="label" style={{ width: 180 }} />
                    </Form.Item>
                    <Form.Item name="itemId" label="Номенклатура" rules={[{ required: true }]}>
                        <Select options={items} showSearch optionFilterProp="label" style={{ width: 220 }} />
                    </Form.Item>
                    <Form.Item name="validFrom" label="Действует с" rules={[{ required: true }]}>
                        <Input type="date" />
                    </Form.Item>
                    <Form.Item name="unitPrice" label="Цена за единицу" rules={[{ required: true }]}>
                        <InputNumber<string> stringMode min="0" style={{ width: 150 }} />
                    </Form.Item>
                    <Form.Item><Button type="primary" htmlType="submit" loading={saving}>Сохранить цену</Button></Form.Item>
                </Flex>
            </Form>
            <Table<PurchasePrice>
                rowKey={({ supplierId, itemId, validFrom }) => `${supplierId}/${itemId}/${validFrom}`}
                size="small"
                dataSource={prices ?? []}
                loading={prices === null && error === null}
                scroll={{ x: 550 }}
                columns={[
                    { title: 'Поставщик', dataIndex: 'supplierName' },
                    { title: 'Номенклатура', dataIndex: 'itemName' },
                    { title: 'Действует с', render: (_, price) => price.validFrom.split('-').reverse().join('.') },
                    { title: 'Цена за единицу', render: (_, price) => price.unitPrice.replace('.', ',') },
                ]}
            />
        </Card>
    )
}
