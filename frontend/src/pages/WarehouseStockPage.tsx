import { useEffect, useState } from 'react'
import { Alert, App, Button, Card, Form, InputNumber, Modal, Table, Tabs } from 'antd'
import { ITEM_CATEGORY_LABELS } from '../api/catalogs'
import { getErrorMessage } from '../api/errors'
import {
    getStockBalances, postFinishedGoodsReceipt, postProductionTransfer, STOCK_LOCATION_LABELS,
    type StockBalance, type StockBalancePage, type StockLocation,
} from '../api/warehouse'
import { DECIMAL_STEP, decimalPlacesRule, positiveDecimalRule } from '../forms/decimalInput'

const LOCATION_TABS = Object.entries(STOCK_LOCATION_LABELS).map(([key, label]) => ({ key, label }))

type StockOperationKind = 'transfer' | 'finishedReceipt'
interface StockOperation { kind: StockOperationKind, lot: StockBalance, id: string }

export default function WarehouseStockPage() {
    const [form] = Form.useForm<{ quantity: string }>()
    const { message } = App.useApp()
    const [query, setQuery] = useState<{ location: StockLocation, page: number }>({
        location: 'RAW_MATERIAL_WAREHOUSE', page: 1,
    })
    const [stock, setStock] = useState<StockBalancePage | null>(null)
    const [error, setError] = useState<string | null>(null)
    const [operation, setOperation] = useState<StockOperation | null>(null)
    const [posting, setPosting] = useState(false)
    const [postError, setPostError] = useState<string | null>(null)

    useEffect(() => {
        const controller = new AbortController()
        getStockBalances(query.location, query.page, controller.signal)
            .then((data) => { if (!controller.signal.aborted) setStock(data) })
            .catch((cause: unknown) => {
                if (!controller.signal.aborted) setError(getErrorMessage(cause, 'Не удалось загрузить остатки'))
            })
        return () => controller.abort()
    }, [query])

    const loadStock = (location: StockLocation, page = 1) => {
        setStock(null)
        setError(null)
        setQuery({ location, page })
    }

    const openOperation = (kind: StockOperationKind, lot: StockBalance) => {
        form.resetFields()
        setPostError(null)
        setOperation({ kind, lot, id: crypto.randomUUID() })
    }

    const postOperation = async (quantity?: string) => {
        if (!operation || (operation.kind === 'transfer' && !quantity)) return

        setPosting(true)
        setPostError(null)
        try {
            if (operation.kind === 'transfer' && quantity) {
                await postProductionTransfer(operation.id, operation.lot.lotId, quantity)
                message.success(`Передача партии «${operation.lot.lotNumber}» проведена`)
            } else {
                await postFinishedGoodsReceipt(operation.id, operation.lot.lotId)
                message.success(`Партия «${operation.lot.lotNumber}» принята на склад готовой продукции`)
            }
            setOperation(null)
            loadStock(query.location)
        } catch (cause) {
            setPostError(getErrorMessage(cause, 'Не удалось провести операцию'))
        } finally {
            setPosting(false)
        }
    }

    return (
        <Card title="Остатки по партиям">
            <Tabs items={LOCATION_TABS} activeKey={query.location} onChange={(key) => loadStock(key as StockLocation)} />
            {error ? (
                <Alert type="error" showIcon title={error}
                       action={<Button size="small" onClick={() => loadStock(query.location, query.page)}>Повторить</Button>} />
            ) : (
                <Table<StockBalance>
                    rowKey="lotId"
                    dataSource={stock?.balances ?? []}
                    loading={!stock}
                    scroll={{ x: 920 }}
                    locale={{ emptyText: 'В этом месте учёта нет остатков' }}
                    pagination={stock ? {
                        current: query.page, pageSize: stock.pageSize, total: stock.total, showSizeChanger: false,
                        onChange: (page) => loadStock(query.location, page),
                    } : false}
                    columns={[
                        { title: 'Номенклатура', dataIndex: 'itemName' },
                        { title: 'Категория', render: (_, row) => ITEM_CATEGORY_LABELS[row.category] },
                        { title: 'Партия', dataIndex: 'lotNumber' },
                        {
                            title: 'Годен до',
                            render: (_, row) => row.expiresOn?.split('-').reverse().join('.') ?? '—',
                        },
                        { title: 'Физический остаток', align: 'right', render: (_, row) => row.quantity.replace('.', ',') },
                        { title: 'Доступно', align: 'right', render: (_, row) => row.availableQuantity.replace('.', ',') },
                        { title: 'Ед. изм.', dataIndex: 'unit' },
                        {
                            title: 'Действие',
                            render: (_, lot) => {
                                if (query.location === 'RAW_MATERIAL_WAREHOUSE' &&
                                        (lot.category === 'GREEN_COFFEE' || lot.category === 'PACKAGING')) {
                                    return <Button size="small" onClick={() => openOperation('transfer', lot)}>В производство</Button>
                                }
                                if (query.location === 'PRODUCTION' && lot.category === 'FINISHED_GOODS' && lot.origin === 'PACKAGING') {
                                    return <Button size="small" onClick={() => openOperation('finishedReceipt', lot)}>Принять на склад</Button>
                                }
                                return null
                            },
                        },
                    ]}
                />
            )}
            <Modal open={operation !== null} forceRender confirmLoading={posting}
                   title={operation?.kind === 'transfer' ? 'Передача в производство' : 'Приёмка готовой продукции'}
                   okText="Провести" cancelText="Отмена"
                   onOk={() => operation?.kind === 'transfer' ? form.submit() : void postOperation()}
                   onCancel={() => { if (!posting) setOperation(null) }}>
                {postError && <Alert type="error" showIcon title={postError} style={{ marginBottom: 16 }} />}
                {operation && (
                    <p>Партия «{operation.lot.lotNumber}» · {operation.lot.itemName}</p>
                )}
                {operation?.kind === 'finishedReceipt' && <p>На склад готовой продукции будет перенесена вся партия из производства.</p>}
                <Form<{ quantity: string }> form={form} name="productionTransfer" layout="vertical"
                    disabled={posting} onFinish={({ quantity }) => postOperation(quantity)}>
                    {operation?.kind === 'transfer' && (
                        <Form.Item name="quantity" label={`Количество, ${operation.lot.unit}`}
                                   extra={`Доступно ${operation.lot.availableQuantity.replace('.', ',')} ${operation.lot.unit}`}
                                   rules={[{ required: true, message: 'Укажите количество' }, decimalPlacesRule, positiveDecimalRule]}>
                            <InputNumber<string> stringMode min="0" step={DECIMAL_STEP} />
                        </Form.Item>
                    )}
                </Form>
            </Modal>
        </Card>
    )
}
