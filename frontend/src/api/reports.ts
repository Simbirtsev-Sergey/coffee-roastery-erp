import { api } from './client'
import type { RoastingTask } from './production'
import type { StockLocation } from './warehouse'

export type TradeReportKind = 'sales' | 'purchases'

export interface ReportPeriod {
    from: string
    to: string
}

export interface TradeReportLine {
    operationId: number
    orderId: number
    operationDate: string
    counterpartyName: string
    itemId: number
    itemName: string
    unit: string
    quantity: string
    unitPrice: string | null
    amount: string | null
}

export interface TradeReport {
    lines: TradeReportLine[]
    totalAmount: string | null
}

export interface StockReportRow {
    location: StockLocation
    lotId: number
    lotNumber: string
    itemId: number
    itemName: string
    unit: string
    quantity: string
}

export async function getTradeReport(kind: TradeReportKind, period: ReportPeriod): Promise<TradeReport> {
    return (await api.get<TradeReport>(`/reports/${kind}`, { params: period })).data
}

export async function getStockReport(signal: AbortSignal): Promise<StockReportRow[]> {
    return (await api.get<StockReportRow[]>('/reports/stock', { signal })).data
}

export async function getRoastingReport(signal: AbortSignal): Promise<RoastingTask[]> {
    return (await api.get<RoastingTask[]>('/reports/roasting', { signal })).data
}
