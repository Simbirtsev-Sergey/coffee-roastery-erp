import { useState } from 'react'
import { Alert, Button, Card, Flex, Form, Input, Table, Typography, type TableProps } from 'antd'
import { getErrorMessage } from '../api/errors'
import { getTradeReport, type ReportPeriod, type TradeReport, type TradeReportKind, type TradeReportLine } from '../api/reports'

const formatDate = (date: string) => date.split('-').reverse().join('.')
const formatDecimal = (value: string | null) => value?.replace('.', ',') ?? '—'

export default function TradeReportCard({ kind }: { kind: TradeReportKind }) {
    const [report, setReport] = useState<{ data: TradeReport, period: ReportPeriod } | null>(null)
    const [loading, setLoading] = useState(false)
    const [error, setError] = useState<string | null>(null)
    const isSales = kind === 'sales'

    const submit = async (period: ReportPeriod) => {
        setLoading(true)
        setError(null)
        setReport(null)
        try {
            setReport({ data: await getTradeReport(kind, period), period })
        } catch (cause) {
            setError(getErrorMessage(cause, 'Не удалось сформировать отчёт'))
        } finally {
            setLoading(false)
        }
    }

    const columns: TableProps<TradeReportLine>['columns'] = [
        { title: isSales ? 'Дата отгрузки' : 'Дата приёмки', render: (_, row) => formatDate(row.operationDate) },
        { title: 'Заказ', dataIndex: 'orderId' },
        ...(!isSales ? [{ title: 'Приёмка', dataIndex: 'operationId' }] : []),
        { title: isSales ? 'Покупатель' : 'Поставщик', dataIndex: 'counterpartyName' },
        { title: 'Номенклатура', dataIndex: 'itemName' },
        { title: 'Количество', align: 'right', render: (_, row) => formatDecimal(row.quantity) },
        { title: 'Ед. изм.', dataIndex: 'unit' },
        { title: 'Цена за ед.', align: 'right', render: (_, row) => formatDecimal(row.unitPrice) },
        { title: 'Стоимость', align: 'right', render: (_, row) => formatDecimal(row.amount) },
    ]

    return (
        <Card>
            <Form<ReportPeriod> layout="vertical" disabled={loading} onFinish={submit}>
                <Flex align="end" gap="middle" wrap="wrap">
                    <Form.Item name="from" label="С даты" rules={[{ required: true, message: 'Укажите дату начала' }]}>
                        <Input type="date" />
                    </Form.Item>
                    <Form.Item name="to" label="По дату" rules={[{ required: true, message: 'Укажите дату окончания' }]}>
                        <Input type="date" />
                    </Form.Item>
                    <Form.Item>
                        <Button type="primary" htmlType="submit" loading={loading}>Сформировать отчёт</Button>
                    </Form.Item>
                </Flex>
            </Form>
            {error && <Alert showIcon type="error" title={error} />}
            {report && (
                <Flex vertical gap="middle">
                    <Typography.Text strong>
                        Итого за {formatDate(report.period.from)} – {formatDate(report.period.to)} — {formatDecimal(report.data.totalAmount)}
                    </Typography.Text>
                    {report.data.totalAmount === null && (
                        <Alert showIcon type="warning" title="Для части позиций нет зафиксированной цены" />
                    )}
                    <Table<TradeReportLine> rowKey={(row) => `${row.operationId}/${row.itemId}`} size="small"
                                            columns={columns} dataSource={report.data.lines} scroll={{ x: 'max-content' }}
                                            locale={{ emptyText: 'За выбранный период операций нет' }} />
                </Flex>
            )}
        </Card>
    )
}
