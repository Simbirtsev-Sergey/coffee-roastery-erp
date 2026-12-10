import { useEffect, useState } from 'react'
import { Alert, App, Button, Card, Flex, Form, Input, Select, Table } from 'antd'
import {
    COUNTERPARTY_KIND_LABELS, ITEM_CATEGORY_LABELS, PARTY_TYPE_LABELS,
    createCatalogItem, createCounterparty, getCatalog,
    type Catalog, type CatalogItem, type Counterparty, type NewCatalogItem, type NewCounterparty,
} from '../api/catalogs'
import { getErrorMessage } from '../api/errors'
import PurchasePricesCard from './PurchasePricesCard'
import SalesPricesCard from './SalesPricesCard'

const optionsFrom = (labels: Record<string, string>) =>
    Object.entries(labels).map(([value, label]) => ({ value, label }))

export default function CatalogsPage() {
    const [counterpartyForm] = Form.useForm<NewCounterparty>()
    const [itemForm] = Form.useForm<NewCatalogItem>()
    const { message } = App.useApp()
    const [catalog, setCatalog] = useState<Catalog | null>(null)
    const [error, setError] = useState<string | null>(null)
    const [revision, setRevision] = useState(0)
    const [saving, setSaving] = useState<'counterparty' | 'item' | null>(null)

    useEffect(() => {
        const controller = new AbortController()
        getCatalog(controller.signal)
            .then((data) => { if (!controller.signal.aborted) setCatalog(data) })
            .catch((cause: unknown) => {
                if (!controller.signal.aborted) setError(getErrorMessage(cause, 'Не удалось загрузить справочники'))
            })
        return () => controller.abort()
    }, [revision])

    const submit = async (type: NonNullable<typeof saving>, save: () => Promise<void>, reset: () => void) => {
        setSaving(type)
        try {
            await save()
            reset()
            setError(null)
            setRevision((value) => value + 1)
            message.success('Запись добавлена')
        } catch (cause) {
            message.error(getErrorMessage(cause, 'Не удалось добавить запись'))
        } finally {
            setSaving(null)
        }
    }

    return (
        <Flex vertical gap="middle">
            {error && <Alert type="error" showIcon title={error} />}
            <Card title="Контрагенты">
                <Form<NewCounterparty>
                    name="counterparty"
                    form={counterpartyForm}
                    layout="vertical"
                    disabled={saving !== null}
                    onFinish={(value) => submit('counterparty', () => createCounterparty(value), counterpartyForm.resetFields)}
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
                            <Button type="primary" htmlType="submit" loading={saving === 'counterparty'}>Добавить контрагента</Button>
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
                    ]}
                />
            </Card>
            <Card title="Номенклатура">
                <Form<NewCatalogItem>
                    name="catalogItem"
                    form={itemForm}
                    layout="vertical"
                    disabled={saving !== null}
                    onFinish={(value) => submit('item', () => createCatalogItem(value), itemForm.resetFields)}
                >
                    <Flex gap="middle" align="end" wrap="wrap">
                        <Form.Item name="name" label="Наименование" rules={[{ required: true, whitespace: true, max: 150 }]}>
                            <Input />
                        </Form.Item>
                        <Form.Item name="category" label="Категория" rules={[{ required: true }]}>
                            <Select style={{ width: 220 }} options={optionsFrom(ITEM_CATEGORY_LABELS)} />
                        </Form.Item>
                        <Form.Item name="unit" label="Единица измерения" rules={[{ required: true, whitespace: true, max: 30 }]}>
                            <Input placeholder="кг, шт." />
                        </Form.Item>
                        <Form.Item>
                            <Button type="primary" htmlType="submit" loading={saving === 'item'}>Добавить позицию</Button>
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
                    ]}
                />
            </Card>
            <PurchasePricesCard catalog={catalog} />
            <SalesPricesCard catalog={catalog} />
        </Flex>
    )
}
