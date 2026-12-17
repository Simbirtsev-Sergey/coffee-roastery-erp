import { useEffect, useState } from 'react'
import { Alert, Button, Card, Flex, Table, Tabs, type TableProps } from 'antd'
import { getErrorMessage } from '../api/errors'
import type { RoastingTask } from '../api/production'
import { getRoastingReport, getStockReport, type StockReportRow } from '../api/reports'
import { STOCK_LOCATION_LABELS } from '../api/warehouse'
import TradeReportCard from './TradeReportCard'

interface CurrentReportProps<Row extends object> {
    load: (signal: AbortSignal) => Promise<Row[]>
    rowKey: NonNullable<TableProps<Row>['rowKey']>
    columns: NonNullable<TableProps<Row>['columns']>
}

function CurrentReport<Row extends object>({ load, rowKey, columns }: CurrentReportProps<Row>) {
    const [rows, setRows] = useState<Row[] | null>(null)
    const [error, setError] = useState<string | null>(null)
    const [revision, setRevision] = useState(0)

    useEffect(() => {
        const controller = new AbortController()
        load(controller.signal)
            .then((result) => {
                if (!controller.signal.aborted) setRows(result)
            })
            .catch((cause: unknown) => {
                if (!controller.signal.aborted) setError(getErrorMessage(cause, 'Не удалось сформировать отчёт'))
            })
        return () => controller.abort()
    }, [load, revision])

    const refresh = () => {
        setError(null)
        setRows(null)
        setRevision((value) => value + 1)
    }

    return (
        <Card>
            <Flex vertical gap="middle">
                <Button style={{ alignSelf: 'start' }} onClick={refresh} disabled={rows === null && error === null}>
                    Обновить
                </Button>
                {error && <Alert showIcon type="error" title={error} />}
                <Table<Row> rowKey={rowKey} columns={columns} size="small" dataSource={rows ?? []}
                            loading={rows === null && error === null} scroll={{ x: 'max-content' }}
                            locale={{ emptyText: 'Нет данных для отчёта' }} />
            </Flex>
        </Card>
    )
}

const stockColumns: NonNullable<TableProps<StockReportRow>['columns']> = [
    { title: 'Место учёта', render: (_, row) => STOCK_LOCATION_LABELS[row.location] },
    { title: 'Номенклатура', dataIndex: 'itemName' },
    { title: 'Партия', dataIndex: 'lotNumber' },
    { title: 'Физический остаток', align: 'right', render: (_, row) => row.quantity.replace('.', ',') },
    { title: 'Ед. изм.', dataIndex: 'unit' },
]

const roastingColumns: NonNullable<TableProps<RoastingTask>['columns']> = [
    { title: 'Задание', dataIndex: 'id' },
    { title: 'Партия зелёного кофе', render: (_, task) => `${task.greenCoffeeName} · ${task.greenLotNumber}` },
    { title: 'Степень обжарки', dataIndex: 'roastDegree' },
    { title: 'Нормативная ужарка, %', align: 'right', render: (_, task) => task.lossPercent.replace('.', ',') },
    { title: 'Фактическая ужарка, %', align: 'right', render: (_, task) => task.actualLossPercent?.replace('.', ',') ?? '—' },
]

export default function ReportsPage() {
    return (
        <Tabs items={[
            { key: 'sales', label: 'Продажи', children: <TradeReportCard kind="sales" /> },
            { key: 'purchases', label: 'Закупки', children: <TradeReportCard kind="purchases" /> },
            { key: 'stock', label: 'Остатки', children: (
                <CurrentReport<StockReportRow> load={getStockReport} rowKey={(row) => `${row.location}/${row.lotId}`}
                                               columns={stockColumns} />
            ) },
            { key: 'roasting', label: 'Обжарка', children: (
                <CurrentReport<RoastingTask> load={getRoastingReport} rowKey="id" columns={roastingColumns} />
            ) },
        ]} />
    )
}
