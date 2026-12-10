import { useEffect, useState } from 'react'
import { Alert, App, Button, Card, Flex, Form, InputNumber, Modal, Popconfirm, Select, Space, Table } from 'antd'
import type { Catalog } from '../api/catalogs'
import { getErrorMessage } from '../api/errors'
import {
    SALES_STATUS_LABELS, changeSalesStatus, createSalesOrder, getSalesOptions, getSalesOrder, getSalesOrders, updateSalesOrder,
    type SalesAction, type SalesOrder, type SalesOrderDetails, type SalesOrderLine, type SalesOrderPage,
    type SalesOrderRequest, type SalesReservation,
} from '../api/sales'

const formatDate = (date: string | null) => date ? date.split('-').reverse().join('.') : '—'
const formatDecimal = (value: string | null) => value === null ? '—' : value.replace('.', ',')

const ACTIONS = {
    confirm: { label: 'Подтвердить', prompt: 'Цены будут зафиксированы, годная продукция зарезервирована.', done: 'Заказ подтверждён' },
    cancel: { label: 'Отменить заказ', prompt: 'Активный резерв заказа будет освобождён.', done: 'Заказ отменён' },
    ship: { label: 'Отгрузить', prompt: 'Весь заказ будет списан со склада по зарезервированным партиям.', done: 'Заказ отгружен' },
}

function SalesOrderFields({ catalog }: { catalog: Catalog | null }) {
    const buyers = catalog?.counterparties.map(({ id, name }) => ({ value: id, label: name })) ?? []
    const items = catalog?.items.map(({ id, name }) => ({ value: id, label: name })) ?? []

    return (
        <>
            <Form.Item name="buyerId" label="Покупатель" rules={[{ required: true, message: 'Выберите покупателя' }]}>
                <Select options={buyers} showSearch optionFilterProp="label" />
            </Form.Item>
            <Form.List name="lines">
                {(fields, { add, remove }) => (
                    <>
                        {fields.map(({ key, name }) => (
                            <Flex key={key} gap="middle" align="end" wrap="wrap">
                                <Form.Item name={[name, 'itemId']} label={`Продукция ${name + 1}`} style={{ flex: '1 1 240px' }}
                                           rules={[{ required: true, message: 'Выберите готовую продукцию' }]}>
                                    <Select options={items} showSearch optionFilterProp="label" />
                                </Form.Item>
                                <Form.Item name={[name, 'quantity']} label="Количество упаковок"
                                           rules={[{ required: true, message: 'Укажите количество упаковок' }]}>
                                    <InputNumber<string> stringMode min="1" step="1" style={{ width: 160 }} />
                                </Form.Item>
                                {fields.length > 1 && <Form.Item><Button onClick={() => remove(name)}>Убрать</Button></Form.Item>}
                            </Flex>
                        ))}
                        <Form.Item><Button onClick={() => add()}>Добавить позицию</Button></Form.Item>
                    </>
                )}
            </Form.List>
        </>
    )
}

function SalesOrderOverview({ details }: { details: SalesOrderDetails }) {
    const { order, lines, reservations } = details

    return (
        <Flex vertical gap="middle">
            <div>
                <strong>{order.buyerName}</strong>
                <div>{formatDate(order.orderDate)} · {SALES_STATUS_LABELS[order.status]}</div>
            </div>
            {order.status === 'CREATED' && order.totalAmount === null && (
                <Alert type="warning" showIcon title="Для подтверждения нужна цена каждой позиции на дату заказа" />
            )}
            <Table<SalesOrderLine> rowKey="itemId" size="small" pagination={false} scroll={{ x: 510 }} dataSource={lines}
                columns={[
                    { title: 'Готовая продукция', dataIndex: 'itemName' },
                    { title: 'Упаковок', dataIndex: 'quantity', align: 'right' },
                    { title: 'Цена за упаковку', render: (_, line) => line.unitPrice === null ? 'Нет цены' : formatDecimal(line.unitPrice) },
                    { title: 'Стоимость', render: (_, line) => formatDecimal(line.amount), align: 'right' },
                ]} />
            <strong>Итого — {formatDecimal(order.totalAmount)}</strong>
            {reservations.length > 0 && (
                <Table<SalesReservation> rowKey="lotId" size="small" pagination={false} scroll={{ x: 590 }} dataSource={reservations}
                    title={() => 'Партии по резерву заказа'} columns={[
                        { title: 'Продукция', dataIndex: 'itemName' },
                        { title: 'Партия', dataIndex: 'lotNumber' },
                        { title: 'Годен до', render: (_, lot) => formatDate(lot.expiresOn) },
                        { title: 'Упаковок', dataIndex: 'quantity', align: 'right' },
                        { title: 'Резерв', render: (_, lot) => lot.active ? 'Активен' : 'Закрыт' },
                    ]} />
            )}
        </Flex>
    )
}

export default function SalesOrdersPage() {
    const [createForm] = Form.useForm<SalesOrderRequest>()
    const [editForm] = Form.useForm<SalesOrderRequest>()
    const { message } = App.useApp()
    const [catalog, setCatalog] = useState<Catalog | null>(null)
    const [catalogError, setCatalogError] = useState<string | null>(null)
    const [query, setQuery] = useState({ page: 1 })
    const [orders, setOrders] = useState<SalesOrderPage | null>(null)
    const [listError, setListError] = useState<string | null>(null)
    const [creating, setCreating] = useState(false)
    const [createError, setCreateError] = useState<string | null>(null)
    const [openingId, setOpeningId] = useState<number | null>(null)
    const [selected, setSelected] = useState<SalesOrderDetails | null>(null)
    const [editing, setEditing] = useState(false)
    const [saving, setSaving] = useState(false)
    const [orderError, setOrderError] = useState<string | null>(null)

    useEffect(() => {
        const controller = new AbortController()
        getSalesOptions(controller.signal)
            .then((data) => { if (!controller.signal.aborted) setCatalog(data) })
            .catch((cause: unknown) => {
                if (!controller.signal.aborted) setCatalogError(getErrorMessage(cause, 'Не удалось загрузить справочники'))
            })
        return () => controller.abort()
    }, [])

    useEffect(() => {
        const controller = new AbortController()
        getSalesOrders(query.page, controller.signal)
            .then((data) => { if (!controller.signal.aborted) setOrders(data) })
            .catch((cause: unknown) => {
                if (!controller.signal.aborted) setListError(getErrorMessage(cause, 'Не удалось загрузить заказы'))
            })
        return () => controller.abort()
    }, [query])

    const reload = (page = query.page) => {
        setOrders(null)
        setListError(null)
        setQuery({ page })
    }

    const onCreate = async (values: SalesOrderRequest) => {
        setCreating(true)
        setCreateError(null)
        try {
            const id = await createSalesOrder(values)
            message.success(`Заказ №${id} создан`)
            createForm.resetFields()
            reload(1)
        } catch (cause) {
            setCreateError(getErrorMessage(cause, 'Не удалось создать заказ'))
        } finally {
            setCreating(false)
        }
    }

    const openOrder = async (id: number) => {
        setOpeningId(id)
        try {
            setEditing(false)
            setOrderError(null)
            setSelected(await getSalesOrder(id))
        } catch (cause) {
            message.error(getErrorMessage(cause, 'Не удалось открыть заказ'))
        } finally {
            setOpeningId(null)
        }
    }

    const startEdit = (details: SalesOrderDetails) => {
        editForm.resetFields()
        editForm.setFieldsValue({ buyerId: details.order.buyerId, lines: details.lines.map(({ itemId, quantity }) => ({ itemId, quantity })) })
        setOrderError(null)
        setEditing(true)
    }

    const saveOrder = async (action: () => Promise<void>, success: string) => {
        setSaving(true)
        setOrderError(null)
        try {
            await action()
            message.success(success)
            setSelected(null)
            reload()
        } catch (cause) {
            setOrderError(getErrorMessage(cause, 'Не удалось изменить заказ'))
        } finally {
            setSaving(false)
        }
    }

    const missingOptions = catalog !== null && (!catalog.counterparties.length || !catalog.items.length)
    const selectedStatus = selected?.order.status
    const actions: SalesAction[] = selectedStatus === 'CREATED' ? ['cancel', 'confirm']
        : selectedStatus === 'CONFIRMED' ? ['cancel', 'ship'] : []

    return (
        <Flex vertical gap="middle">
            <Card title="Заказы покупателей">
                {listError && <Alert type="error" showIcon title={listError} style={{ marginBottom: 16 }}
                                     action={<Button size="small" onClick={() => reload()}>Повторить</Button>} />}
                <Table<SalesOrder> rowKey="id" dataSource={orders?.orders ?? []} loading={!orders && !listError} scroll={{ x: 650 }}
                    locale={{ emptyText: 'Заказов пока нет' }}
                    pagination={orders ? { current: query.page, pageSize: orders.pageSize, total: orders.total,
                        showSizeChanger: false, onChange: reload } : false}
                    columns={[
                        { title: 'Номер', dataIndex: 'id' },
                        { title: 'Покупатель', dataIndex: 'buyerName' },
                        { title: 'Дата заказа', render: (_, order) => formatDate(order.orderDate) },
                        { title: 'Статус', render: (_, order) => SALES_STATUS_LABELS[order.status] },
                        { title: 'Стоимость', render: (_, order) => formatDecimal(order.totalAmount), align: 'right' },
                        { title: 'Действие', render: (_, order) => (
                            <Button size="small" loading={openingId === order.id} disabled={openingId !== null}
                                    onClick={() => openOrder(order.id)}>Просмотр</Button>
                        ) },
                    ]} />
            </Card>
            <Card title="Новый заказ покупателя" style={{ maxWidth: 840 }} loading={!catalog && !catalogError}>
                {catalogError && <Alert type="error" showIcon title={catalogError} style={{ marginBottom: 16 }} />}
                {missingOptions && <Alert type="info" showIcon title="В справочниках нужны покупатель и готовая продукция"
                                          style={{ marginBottom: 16 }} />}
                {createError && <Alert type="error" showIcon title={createError} style={{ marginBottom: 16 }} />}
                <Form<SalesOrderRequest> name="salesOrder" form={createForm} layout="vertical" onFinish={onCreate}
                    initialValues={{ lines: [{}] }} disabled={!catalog || missingOptions || creating}>
                    <SalesOrderFields catalog={catalog} />
                    <Button type="primary" htmlType="submit" loading={creating}>Создать заказ</Button>
                </Form>
            </Card>
            <Modal title={selected && `Заказ №${selected.order.id}`} open={selected !== null} forceRender width={800}
                   onCancel={() => { if (!saving) setSelected(null) }}
                   footer={selected && (
                       <Space wrap>
                           <Button disabled={saving} onClick={() => setSelected(null)}>Закрыть</Button>
                           {editing ? <Button type="primary" loading={saving} onClick={() => editForm.submit()}>Сохранить</Button> : (
                               <>
                                   {selectedStatus === 'CREATED' && (
                                       <Button disabled={saving || !catalog} onClick={() => startEdit(selected)}>Изменить</Button>
                                   )}
                                   {actions.map((action) => (
                                       <Popconfirm key={action} title={ACTIONS[action].label + '?'} description={ACTIONS[action].prompt}
                                           okText={ACTIONS[action].label} cancelText="Назад" disabled={saving}
                                           onConfirm={() => saveOrder(() => changeSalesStatus(selected.order.id, action), ACTIONS[action].done)}>
                                           <Button danger={action === 'cancel'} type={action === 'cancel' ? 'default' : 'primary'} disabled={saving}>
                                               {ACTIONS[action].label}
                                           </Button>
                                       </Popconfirm>
                                   ))}
                               </>
                           )}
                       </Space>
                   )}>
                {orderError && <Alert type="error" showIcon title={orderError} style={{ marginBottom: 16 }} />}
                {selected && !editing && <SalesOrderOverview details={selected} />}
                <div hidden={!editing}>
                    <Form<SalesOrderRequest> name="editSalesOrder" form={editForm} layout="vertical" disabled={saving}
                        onFinish={(values) => selected && saveOrder(() => updateSalesOrder(selected.order.id, values), 'Заказ обновлён')}>
                        <SalesOrderFields catalog={catalog} />
                    </Form>
                </div>
            </Modal>
        </Flex>
    )
}
