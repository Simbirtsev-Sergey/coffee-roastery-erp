import { useEffect, useState } from 'react'
import { Alert, App, Button, Card, Flex, Form, Input, Popconfirm, Select, Space, Table } from 'antd'
import {
    COUNTERPARTY_KIND_LABELS, ITEM_CATEGORY_LABELS, PARTY_TYPE_LABELS,
    createCatalogItem, createCounterparty, deleteCatalogItem, deleteCounterparty, getCatalog, updateCatalogItem, updateCounterparty,
    type Catalog, type CatalogItem, type Counterparty, type NewCatalogItem, type NewCounterparty,
} from '../api/catalogs'
import { getErrorMessage } from '../api/errors'
import { useAuth } from '../auth/authContext'
import PackagingSpecificationsCard from './PackagingSpecificationsCard'
import PurchasePricesCard from './PurchasePricesCard'
import RoastDegreesCard from './RoastDegreesCard'
import SalesPricesCard from './SalesPricesCard'

const optionsFrom = (labels: Record<string, string>) =>
    Object.entries(labels).map(([value, label]) => ({ value, label }))

export default function CatalogsPage() {
    const { user } = useAuth()
    const isDirector = user?.role === 'DIRECTOR'
    const isProductionManager = user?.role === 'PRODUCTION_MANAGER'
    const isProcurementManager = user?.role === 'PROCUREMENT_MANAGER'
    const [counterpartyForm] = Form.useForm<NewCounterparty>()
    const [itemForm] = Form.useForm<NewCatalogItem>()
    const { message } = App.useApp()
    const [catalog, setCatalog] = useState<Catalog | null>(null)
    const [error, setError] = useState<string | null>(null)
    const [revision, setRevision] = useState(0)
    const [saving, setSaving] = useState<'counterparty' | 'item' | null>(null)
    const [editingCounterparty, setEditingCounterparty] = useState<number | null>(null)
    const [editingItem, setEditingItem] = useState<number | null>(null)

    useEffect(() => {
        const controller = new AbortController()
        getCatalog(controller.signal)
            .then((data) => { if (!controller.signal.aborted) setCatalog(data) })
            .catch((cause: unknown) => {
                if (!controller.signal.aborted) setError(getErrorMessage(cause, 'Не удалось загрузить справочники'))
            })
        return () => controller.abort()
    }, [revision])

    const submit = async (type: NonNullable<typeof saving>, save: () => Promise<void>, reset: () => void,
                          success = 'Запись сохранена') => {
        setSaving(type)
        try {
            await save()
            reset()
            setError(null)
            setRevision((value) => value + 1)
            message.success(success)
        } catch (cause) {
            message.error(getErrorMessage(cause, 'Не удалось выполнить действие'))
        } finally {
            setSaving(null)
        }
    }

    const resetCounterparty = () => {
        counterpartyForm.resetFields()
        setEditingCounterparty(null)
    }

    const resetItem = () => {
        itemForm.resetFields()
        setEditingItem(null)
    }

    return (
        <Flex vertical gap="middle">
            {error && <Alert type="error" showIcon title={error} />}
            {isDirector && <Card title="Контрагенты">
                <Form<NewCounterparty>
                    name="counterparty"
                    form={counterpartyForm}
                    layout="vertical"
                    disabled={saving !== null}
                    onFinish={(value) => submit('counterparty', () => editingCounterparty === null
                        ? createCounterparty(value) : updateCounterparty(editingCounterparty, value), resetCounterparty)}
                >
                    <Flex gap="middle" align="end" wrap="wrap">
                        <Form.Item name="name" label="Наименование" rules={[{ required: true, whitespace: true, max: 150 }]}>
                            <Input />
                        </Form.Item>
                        <Form.Item name="partyType" label="Тип лица" rules={[{ required: true }]}>
                            <Select style={{ width: 180 }} options={optionsFrom(PARTY_TYPE_LABELS)} />
                        </Form.Item>
                        <Form.Item name="kind" label="Вид контрагента" rules={[{ required: true }]}>
                            <Select style={{ width: 150 }} options={optionsFrom(COUNTERPARTY_KIND_LABELS)} />
                        </Form.Item>
                        <Form.Item>
                            <Space wrap>
                                <Button type="primary" htmlType="submit" loading={saving === 'counterparty'}>
                                    {editingCounterparty === null ? 'Добавить контрагента' : 'Сохранить контрагента'}
                                </Button>
                                {editingCounterparty !== null && <Button onClick={resetCounterparty}>Отмена</Button>}
                            </Space>
                        </Form.Item>
                    </Flex>
                </Form>
                <Table<Counterparty>
                    rowKey="id"
                    size="small"
                    dataSource={catalog?.counterparties ?? []}
                    loading={!catalog && !error}
                    columns={[
                        { title: 'Наименование', dataIndex: 'name' },
                        { title: 'Тип лица', render: (_, row) => PARTY_TYPE_LABELS[row.partyType] },
                        { title: 'Вид', render: (_, row) => COUNTERPARTY_KIND_LABELS[row.kind] },
                        { title: 'Действия', render: (_, row) => (
                            <Space wrap>
                                <Button size="small" disabled={saving !== null} onClick={() => {
                                    const { name, partyType, kind } = row
                                    counterpartyForm.setFieldsValue({ name, partyType, kind })
                                    setEditingCounterparty(row.id)
                                }}>Изменить</Button>
                                <Popconfirm title={`Удалить контрагента «${row.name}»?`} okText="Удалить" cancelText="Отмена"
                                    okButtonProps={{ danger: true }} disabled={saving !== null}
                                    onConfirm={() => submit('counterparty', () => deleteCounterparty(row.id), () => {
                                        if (editingCounterparty === row.id) resetCounterparty()
                                    }, 'Контрагент удалён')}>
                                    <Button size="small" danger disabled={saving !== null}>Удалить</Button>
                                </Popconfirm>
                            </Space>
                        ) },
                    ]}
                />
            </Card>}
            {(isDirector || isProductionManager) && <Card title="Номенклатура">
                <Form<NewCatalogItem>
                    name="catalogItem"
                    form={itemForm}
                    layout="vertical"
                    disabled={saving !== null}
                    onFinish={(value) => submit('item', () => editingItem === null
                        ? createCatalogItem(value) : updateCatalogItem(editingItem, value), resetItem)}
                >
                    <Flex gap="middle" align="end" wrap="wrap">
                        <Form.Item name="name" label="Наименование" rules={[{ required: true, whitespace: true, max: 150 }]}>
                            <Input />
                        </Form.Item>
                        <Form.Item name="category" label="Категория" rules={[{ required: true }]}>
                            <Select style={{ width: 220 }} options={optionsFrom(ITEM_CATEGORY_LABELS)} />
                        </Form.Item>
                        <Form.Item name="unit" label="Единица измерения" rules={[{ required: true }]}>
                            <Select style={{ width: 120 }} options={['кг', 'шт', 'уп'].map((unit) => ({ value: unit, label: unit }))} />
                        </Form.Item>
                        <Form.Item>
                            <Space wrap>
                                <Button type="primary" htmlType="submit" loading={saving === 'item'}>
                                    {editingItem === null ? 'Добавить позицию' : 'Сохранить позицию'}
                                </Button>
                                {editingItem !== null && <Button onClick={resetItem}>Отмена</Button>}
                            </Space>
                        </Form.Item>
                    </Flex>
                </Form>
                <Table<CatalogItem>
                    rowKey="id"
                    size="small"
                    dataSource={catalog?.items ?? []}
                    loading={!catalog && !error}
                    columns={[
                        { title: 'Наименование', dataIndex: 'name' },
                        { title: 'Категория', render: (_, row) => ITEM_CATEGORY_LABELS[row.category] },
                        { title: 'Ед. изм.', dataIndex: 'unit' },
                        { title: 'Действия', render: (_, row) => (
                            <Space wrap>
                                <Button size="small" disabled={saving !== null} onClick={() => {
                                    const { name, category, unit } = row
                                    itemForm.setFieldsValue({ name, category, unit })
                                    setEditingItem(row.id)
                                }}>Изменить</Button>
                                <Popconfirm title={`Удалить позицию «${row.name}»?`} okText="Удалить" cancelText="Отмена"
                                    okButtonProps={{ danger: true }} disabled={saving !== null}
                                    onConfirm={() => submit('item', () => deleteCatalogItem(row.id), () => {
                                        if (editingItem === row.id) resetItem()
                                    }, 'Позиция удалена')}>
                                    <Button size="small" danger disabled={saving !== null}>Удалить</Button>
                                </Popconfirm>
                            </Space>
                        ) },
                    ]}
                />
            </Card>}
            {isProcurementManager && <PurchasePricesCard catalog={catalog} />}
            {isProcurementManager && <SalesPricesCard catalog={catalog} />}
            {isProductionManager && <RoastDegreesCard />}
            {isProductionManager && <PackagingSpecificationsCard catalog={catalog} />}
        </Flex>
    )
}
