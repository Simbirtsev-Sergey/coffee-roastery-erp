import { useEffect, useState } from 'react'
import { Alert, App, Button, Card, Flex, Form, Input, InputNumber, Modal, Select, Table } from 'antd'
import { getErrorMessage } from '../api/errors'
import type { PurchaseOrder, PurchaseOrderDetails, PurchaseOrderLine, PurchaseOrderPage } from '../api/procurement'
import { getReceiptOrder, getReceiptOrders, postPurchaseReceipt, type PurchaseReceiptLine } from '../api/warehouse'
import { DECIMAL_STEP, decimalPlacesRule, positiveDecimalRule } from '../forms/decimalInput'

interface ReceiptForm { lines: PurchaseReceiptLine[] }

export default function WarehouseReceiptsPage() {
    const [form] = Form.useForm<ReceiptForm>()
    const { message } = App.useApp()
    const [query, setQuery] = useState({ page: 1 })
    const [orders, setOrders] = useState<PurchaseOrderPage | null>(null)
    const [listError, setListError] = useState<string | null>(null)
    const [openingId, setOpeningId] = useState<number | null>(null)
    const [receipt, setReceipt] = useState<{ order: PurchaseOrderDetails, operationId: string } | null>(null)
    const [posting, setPosting] = useState(false)
    const [postError, setPostError] = useState<string | null>(null)

    useEffect(() => {
        const controller = new AbortController()
        getReceiptOrders(query.page, controller.signal)
            .then((data) => { if (!controller.signal.aborted) setOrders(data) })
            .catch((cause: unknown) => {
                if (!controller.signal.aborted) setListError(getErrorMessage(cause, 'Не удалось загрузить заказы для приёмки'))
            })
        return () => controller.abort()
    }, [query])

    const reload = (page = 1) => {
        setOrders(null)
        setListError(null)
        setQuery({ page })
    }

    const openReceipt = async (id: number) => {
        setOpeningId(id)
        try {
            const order = await getReceiptOrder(id)
            form.resetFields()
            setPostError(null)
            setReceipt({ order, operationId: crypto.randomUUID() })
        } catch (error) {
            message.error(getErrorMessage(error, 'Не удалось открыть заказ для приёмки'))
            reload()
        } finally {
            setOpeningId(null)
        }
    }

    const onPost = async ({ lines }: ReceiptForm) => {
        if (!receipt) return

        setPosting(true)
        setPostError(null)
        try {
            await postPurchaseReceipt(receipt.operationId, receipt.order.order.id,
                lines.map((line) => ({ ...line, lotNumber: line.lotNumber.trim(), expiresOn: line.expiresOn || null })))
            message.success(`Приёмка заказа №${receipt.order.order.id} проведена`)
            setReceipt(null)
            reload()
        } catch (error) {
            setPostError(getErrorMessage(error, 'Не удалось провести приёмку'))
        } finally {
            setPosting(false)
        }
    }

    const itemOptions = receipt?.order.lines.filter(({ remainingQuantity }) => Number(remainingQuantity) > 0)
        .map(({ itemId, itemName, remainingQuantity, unit }) => ({
            value: itemId, label: `${itemName} — осталось ${remainingQuantity.replace('.', ',')} ${unit}`,
        })) ?? []

    return (
        <Card title="Приёмка поставок">
            {listError && <Alert type="error" showIcon title={listError} style={{ marginBottom: 16 }}
                                 action={<Button size="small" onClick={() => reload(query.page)}>Повторить</Button>} />}
            <Table<PurchaseOrder>
                rowKey="id" dataSource={orders?.orders ?? []} loading={!orders && !listError} scroll={{ x: 660 }}
                locale={{ emptyText: 'Нет заказов, ожидающих приёмку' }}
                pagination={orders ? { current: query.page, pageSize: orders.pageSize, total: orders.total,
                    showSizeChanger: false, onChange: reload } : false}
                columns={[
                    { title: 'Заказ', dataIndex: 'id' },
                    { title: 'Поставщик', dataIndex: 'supplierName' },
                    { title: 'Плановая дата', render: (_, order) => order.plannedDeliveryDate.split('-').reverse().join('.') },
                    { title: 'Статус', render: (_, order) => order.status === 'SENT' ? 'Отправлен' : 'Частично получен' },
                    { title: 'Действие', render: (_, order) => (
                        <Button size="small" loading={openingId === order.id} disabled={openingId !== null}
                                onClick={() => openReceipt(order.id)}>Принять поставку</Button>
                    ) },
                ]}
            />
            <Modal open={receipt !== null} forceRender width={960}
                   title={receipt && `Приёмка заказа №${receipt.order.order.id}`}
                   okText="Провести приёмку" cancelText="Отмена" confirmLoading={posting}
                   onOk={() => form.submit()} onCancel={() => { if (!posting) setReceipt(null) }}>
                <Flex vertical gap="middle">
                    {postError && <Alert type="error" showIcon title={postError} />}
                    <Table<PurchaseOrderLine> rowKey="itemId" size="small" pagination={false}
                        dataSource={receipt?.order.lines ?? []} columns={[
                            { title: 'Номенклатура', dataIndex: 'itemName' },
                            { title: 'Осталось получить', render: (_, line) => `${line.remainingQuantity.replace('.', ',')} ${line.unit}` },
                        ]} />
                    <Form<ReceiptForm> form={form} name="purchaseReceipt" layout="vertical" disabled={posting}
                                       initialValues={{ lines: [{}] }} onFinish={onPost}>
                        <Form.List name="lines">
                            {(fields, { add, remove }) => (
                                <>
                                    {fields.map(({ key, name }) => (
                                        <Flex key={key} gap="middle" align="end" wrap="wrap">
                                            <Form.Item name={[name, 'itemId']} label="Позиция заказа" style={{ flex: '1 1 200px' }}
                                                       rules={[{ required: true, message: 'Выберите позицию' }]}>
                                                <Select options={itemOptions} showSearch optionFilterProp="label" />
                                            </Form.Item>
                                            <Form.Item name={[name, 'lotNumber']} label="Номер партии"
                                                       rules={[{ required: true, whitespace: true, max: 80 }]}>
                                                <Input style={{ width: 140 }} />
                                            </Form.Item>
                                            <Form.Item name={[name, 'quantity']} label="Количество"
                                                       rules={[{ required: true, message: 'Укажите количество' }, decimalPlacesRule, positiveDecimalRule]}>
                                                <InputNumber<string> stringMode min="0" step={DECIMAL_STEP} style={{ width: 125 }} />
                                            </Form.Item>
                                            <Form.Item name={[name, 'expiresOn']} label="Годен до"><Input type="date" /></Form.Item>
                                            {fields.length > 1 && <Form.Item><Button onClick={() => remove(name)}>Убрать</Button></Form.Item>}
                                        </Flex>
                                    ))}
                                    <Button onClick={() => add()}>Добавить партию</Button>
                                </>
                            )}
                        </Form.List>
                    </Form>
                </Flex>
            </Modal>
        </Card>
    )
}
