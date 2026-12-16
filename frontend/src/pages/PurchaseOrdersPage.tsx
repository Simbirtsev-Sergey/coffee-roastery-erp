import { useEffect, useState } from 'react'
import { Alert, App, Button, Card, Flex, Form, Input, InputNumber, Modal, Popconfirm, Select, Space, Table } from 'antd'
import type { Catalog } from '../api/catalogs'
import { getErrorMessage } from '../api/errors'
import {
    createPurchaseOrder, getPurchaseOrder, getPurchaseOrderOptions, getPurchaseOrders, sendPurchaseOrder, updatePurchaseOrder,
    type CreatedPurchaseOrder, type PurchaseOrder, type PurchaseOrderDetails, type PurchaseOrderLine,
    type PurchaseOrderPage, type PurchaseOrderRequest,
} from '../api/procurement'
import { DECIMAL_STEP, decimalPlacesRule, positiveDecimalRule } from '../forms/decimalInput'

const STATUS_LABELS: Record<string, string> = {
    CREATED: 'Создан',
    SENT: 'Отправлен',
    PARTIALLY_RECEIVED: 'Частично получен',
    RECEIVED: 'Получен',
}

const formatDate = (date: string) => date.split('-').reverse().join('.')
const formatDecimal = (value: string | null) => value === null ? '—' : value.replace('.', ',')

function PurchaseOrderFields({ options }: { options: Catalog | null }) {
    const suppliers = options?.counterparties.map(({ id, name }) => ({ value: id, label: name })) ?? []
    const items = options?.items.map(({ id, name, unit }) => ({ value: id, label: `${name} (${unit})` })) ?? []

    return (
        <>
            <Form.Item name="supplierId" label="Поставщик" rules={[{ required: true, message: 'Выберите поставщика' }]}>
                <Select options={suppliers} showSearch optionFilterProp="label" placeholder="Выберите поставщика" />
            </Form.Item>
            <Form.Item name="plannedDeliveryDate" label="Плановая дата поставки" rules={[{ required: true, message: 'Укажите дату' }]}>
                <Input type="date" style={{ maxWidth: 260 }} />
            </Form.Item>
            <Form.List name="lines">
                {(fields, { add, remove }) => (
                    <>
                        {fields.map(({ key, name }) => (
                            <Flex key={key} gap="middle" align="end" wrap="wrap">
                                <Form.Item name={[name, 'itemId']} label={`Позиция ${name + 1}`}
                                           style={{ flex: '1 1 240px' }} rules={[{ required: true, message: 'Выберите позицию' }]}>
                                    <Select options={items} showSearch optionFilterProp="label" placeholder="Выберите номенклатуру" />
                                </Form.Item>
                                <Form.Item name={[name, 'quantity']} label="Количество"
                                           rules={[{ required: true, message: 'Укажите количество' }, decimalPlacesRule, positiveDecimalRule]}>
                                    <InputNumber<string> stringMode min="0" step={DECIMAL_STEP} style={{ width: 155 }} />
                                </Form.Item>
                                {fields.length > 1 && (
                                    <Form.Item><Button onClick={() => remove(name)}>Убрать</Button></Form.Item>
                                )}
                            </Flex>
                        ))}
                        <Form.Item><Button onClick={() => add()}>Добавить позицию</Button></Form.Item>
                    </>
                )}
            </Form.List>
        </>
    )
}

export default function PurchaseOrdersPage() {
    const [form] = Form.useForm<PurchaseOrderRequest>()
    const [editForm] = Form.useForm<PurchaseOrderRequest>()
    const { message } = App.useApp()
    const [options, setOptions] = useState<Catalog | null>(null)
    const [loadError, setLoadError] = useState<string | null>(null)
    const [saveError, setSaveError] = useState<string | null>(null)
    const [createdOrder, setCreatedOrder] = useState<CreatedPurchaseOrder | null>(null)
    const [saving, setSaving] = useState(false)
    const [page, setPage] = useState(1)
    const [listVersion, setListVersion] = useState(0)
    const [orderPage, setOrderPage] = useState<PurchaseOrderPage | null>(null)
    const [listLoading, setListLoading] = useState(true)
    const [listError, setListError] = useState<string | null>(null)
    const [openingId, setOpeningId] = useState<number | null>(null)
    const [editingOrder, setEditingOrder] = useState<PurchaseOrder | null>(null)
    const [editError, setEditError] = useState<string | null>(null)
    const [updating, setUpdating] = useState(false)
    const [viewedOrder, setViewedOrder] = useState<PurchaseOrderDetails | null>(null)
    const [sendError, setSendError] = useState<string | null>(null)
    const [sending, setSending] = useState(false)

    useEffect(() => {
        const controller = new AbortController()
        getPurchaseOrderOptions(controller.signal)
            .then((data) => { if (!controller.signal.aborted) setOptions(data) })
            .catch((error: unknown) => {
                if (!controller.signal.aborted) setLoadError(getErrorMessage(error, 'Не удалось загрузить справочники'))
            })
        return () => controller.abort()
    }, [])

    useEffect(() => {
        const controller = new AbortController()
        getPurchaseOrders(page, controller.signal)
            .then((data) => { if (!controller.signal.aborted) setOrderPage(data) })
            .catch((error: unknown) => {
                if (!controller.signal.aborted) setListError(getErrorMessage(error, 'Не удалось загрузить заказы'))
            })
            .finally(() => { if (!controller.signal.aborted) setListLoading(false) })
        return () => controller.abort()
    }, [page, listVersion])

    const reloadOrders = (nextPage = page) => {
        setListError(null)
        setListLoading(true)
        setPage(nextPage)
        setListVersion((version) => version + 1)
    }

    const onFinish = async (request: PurchaseOrderRequest) => {
        setSaving(true)
        setSaveError(null)
        setCreatedOrder(null)
        try {
            setCreatedOrder(await createPurchaseOrder(request))
            form.resetFields()
            reloadOrders(1)
        } catch (error) {
            setSaveError(getErrorMessage(error, 'Не удалось создать заказ'))
        } finally {
            setSaving(false)
        }
    }

    const openOrder = async (id: number, edit: boolean) => {
        setOpeningId(id)
        try {
            const { order, lines } = await getPurchaseOrder(id)
            if (!edit) {
                setSendError(null)
                setViewedOrder({ order, lines })
                return
            }
            if (order.status !== 'CREATED') {
                message.error('Редактировать можно только заказ со статусом «Создан»')
                reloadOrders()
                return
            }
            editForm.resetFields()
            editForm.setFieldsValue({
                supplierId: order.supplierId,
                plannedDeliveryDate: order.plannedDeliveryDate,
                lines: lines.map(({ itemId, quantity }) => ({ itemId, quantity })),
            })
            setEditError(null)
            setEditingOrder(order)
        } catch (error) {
            message.error(getErrorMessage(error, 'Не удалось открыть заказ'))
        } finally {
            setOpeningId(null)
        }
    }

    const onSend = async (id: number) => {
        setSending(true)
        setSendError(null)
        try {
            await sendPurchaseOrder(id)
            message.success(`Заказ №${id} переведён в статус «Отправлен»`)
            setViewedOrder(null)
            reloadOrders()
        } catch (error) {
            setSendError(getErrorMessage(error, 'Не удалось отправить заказ'))
        } finally {
            setSending(false)
        }
    }

    const onUpdate = async (request: PurchaseOrderRequest) => {
        if (!editingOrder) return

        setUpdating(true)
        setEditError(null)
        try {
            await updatePurchaseOrder(editingOrder.id, request)
            message.success(`Заказ №${editingOrder.id} обновлён`)
            setEditingOrder(null)
            reloadOrders()
        } catch (error) {
            setEditError(getErrorMessage(error, 'Не удалось обновить заказ'))
        } finally {
            setUpdating(false)
        }
    }

    const hasMissingOptions = options !== null && (!options.counterparties.length || !options.items.length)

    return (
        <Flex vertical gap="middle">
            <Card title="Заказы поставщикам">
                {listError && <Alert type="error" showIcon title={listError} style={{ marginBottom: 16 }} />}
                <Table<PurchaseOrder>
                    rowKey="id"
                    dataSource={orderPage?.orders ?? []}
                    loading={listLoading}
                    scroll={{ x: 780 }}
                    locale={{ emptyText: 'Заказов пока нет' }}
                    pagination={orderPage ? {
                        current: page, pageSize: orderPage.pageSize, total: orderPage.total,
                        showSizeChanger: false, onChange: reloadOrders,
                    } : false}
                    columns={[
                        { title: 'Номер', dataIndex: 'id' },
                        { title: 'Поставщик', dataIndex: 'supplierName' },
                        { title: 'Плановая дата поставки', render: (_, order) => formatDate(order.plannedDeliveryDate) },
                        { title: 'Статус', render: (_, order) => STATUS_LABELS[order.status] ?? order.status },
                        { title: 'Стоимость', render: (_, order) => formatDecimal(order.totalAmount) },
                        {
                            title: 'Действия',
                            render: (_, order) => (
                                <Space wrap>
                                    <Button size="small" disabled={listLoading || openingId !== null}
                                            onClick={() => openOrder(order.id, false)}>
                                        Просмотр
                                    </Button>
                                    {order.status === 'CREATED' && (
                                        <Button size="small"
                                                disabled={listLoading || openingId !== null || !options || hasMissingOptions}
                                                onClick={() => openOrder(order.id, true)}>
                                            Изменить
                                        </Button>
                                    )}
                                </Space>
                            ),
                        },
                    ]}
                />
            </Card>
            <Card title="Новый заказ поставщику" style={{ maxWidth: 840 }} loading={!options && !loadError}>
                <Flex vertical gap="middle">
                    {loadError && <Alert type="error" showIcon title={loadError} />}
                    {hasMissingOptions && (
                        <Alert type="warning" showIcon title="Для заказа нужны поставщик и номенклатура"
                               description="Руководитель может добавить поставщика, а зелёный кофе и упаковку — руководитель или начальник производства." />
                    )}
                    {saveError && <Alert type="error" showIcon title={saveError} />}
                    {createdOrder && (
                        <Alert type="success" showIcon title={`Заказ №${createdOrder.id} сохранён со статусом «Создан»`}
                               description={`Плановая дата поставки — ${formatDate(createdOrder.plannedDeliveryDate)}`} />
                    )}
                    <Form<PurchaseOrderRequest>
                        name="purchaseOrder"
                        form={form}
                        layout="vertical"
                        initialValues={{ lines: [{}] }}
                        disabled={!options || hasMissingOptions || saving}
                        onFinish={onFinish}
                    >
                        <PurchaseOrderFields options={options} />
                        <Button type="primary" htmlType="submit" loading={saving}>Создать заказ</Button>
                    </Form>
                </Flex>
            </Card>
            <Modal title={editingOrder && `Изменить заказ №${editingOrder.id}`} open={editingOrder !== null}
                   forceRender width={760} okText="Сохранить" cancelText="Отмена" confirmLoading={updating}
                   onOk={() => editForm.submit()} onCancel={() => { if (!updating) setEditingOrder(null) }}>
                {editError && <Alert type="error" showIcon title={editError} style={{ marginBottom: 16 }} />}
                <Form<PurchaseOrderRequest> name="editPurchaseOrder" form={editForm} layout="vertical"
                                            disabled={updating} onFinish={onUpdate}>
                    <PurchaseOrderFields options={options} />
                </Form>
            </Modal>
            <Modal title={viewedOrder && `Заказ №${viewedOrder.order.id}`} open={viewedOrder !== null} width={920}
                   onCancel={() => { if (!sending) setViewedOrder(null) }}
                   footer={viewedOrder && (
                       <Space>
                           <Button disabled={sending} onClick={() => setViewedOrder(null)}>Закрыть</Button>
                           {viewedOrder.order.status === 'CREATED' && (
                               <Popconfirm title="Отправить заказ?" description="Цены позиций будут зафиксированы."
                                           okText="Отправить" cancelText="Отмена"
                                           disabled={viewedOrder.order.totalAmount === null || sending}
                                           onConfirm={() => onSend(viewedOrder.order.id)}>
                                   <Button type="primary" loading={sending} disabled={viewedOrder.order.totalAmount === null}>
                                       Отправить
                                   </Button>
                               </Popconfirm>
                           )}
                       </Space>
                   )}>
                {viewedOrder && (
                    <Flex vertical gap="middle">
                        <div>
                            <strong>{viewedOrder.order.supplierName}</strong>
                            <div>Дата заказа — {formatDate(viewedOrder.order.orderDate)}</div>
                            <div>Плановая дата поставки — {formatDate(viewedOrder.order.plannedDeliveryDate)}</div>
                            <div>Статус — {STATUS_LABELS[viewedOrder.order.status] ?? viewedOrder.order.status}</div>
                        </div>
                        {sendError && <Alert type="error" showIcon title={sendError} />}
                        {viewedOrder.order.status === 'CREATED' && viewedOrder.order.totalAmount === null && (
                            <Alert type="warning" showIcon title="Для отправки нужна цена каждой позиции на дату заказа" />
                        )}
                        <Table<PurchaseOrderLine> rowKey="itemId" size="small" pagination={false} scroll={{ x: 760 }}
                            dataSource={viewedOrder.lines} columns={[
                                { title: 'Номенклатура', dataIndex: 'itemName' },
                                { title: 'Ед.', dataIndex: 'unit' },
                                { title: 'Заказано', render: (_, line) => formatDecimal(line.quantity) },
                                { title: 'Цена за ед.', render: (_, line) => line.unitPrice === null ? 'Нет цены' : formatDecimal(line.unitPrice) },
                                { title: 'Стоимость', render: (_, line) => formatDecimal(line.amount) },
                                { title: 'Получено', render: (_, line) => formatDecimal(line.receivedQuantity) },
                                { title: 'Осталось получить', render: (_, line) => formatDecimal(line.remainingQuantity) },
                            ]} />
                        <strong>Итого — {formatDecimal(viewedOrder.order.totalAmount)}</strong>
                    </Flex>
                )}
            </Modal>
        </Flex>
    )
}
