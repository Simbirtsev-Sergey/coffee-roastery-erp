import type { CatalogItem } from './catalogs'
import { api } from './client'
import type { PurchaseOrderDetails, PurchaseOrderPage } from './procurement'

export const STOCK_LOCATION_LABELS = {
    RAW_MATERIAL_WAREHOUSE: 'Склад сырья',
    PRODUCTION: 'Производство',
    FINISHED_GOODS_WAREHOUSE: 'Склад готовой продукции',
}

export type StockLocation = keyof typeof STOCK_LOCATION_LABELS

export interface StockBalance {
    lotId: number
    lotNumber: string
    itemId: number
    itemName: string
    category: CatalogItem['category']
    unit: string
    expiresOn: string | null
    origin: 'PURCHASE_RECEIPT' | 'PACKAGING' | null
    quantity: string
    availableQuantity: string
}

export interface StockBalancePage {
    balances: StockBalance[]
    total: number
    pageSize: number
}

export async function getStockBalances(location: StockLocation, page: number, signal: AbortSignal): Promise<StockBalancePage> {
    const response = await api.get<StockBalancePage>('/warehouse/stock', { params: { location, page }, signal })
    return response.data
}

export interface PurchaseReceiptLine {
    itemId: number
    lotNumber: string
    quantity: string
    expiresOn: string | null
}

export async function getReceiptOrders(page: number, signal: AbortSignal): Promise<PurchaseOrderPage> {
    return (await api.get<PurchaseOrderPage>('/warehouse/receipt-orders', { params: { page }, signal })).data
}

export async function getReceiptOrder(orderId: number): Promise<PurchaseOrderDetails> {
    return (await api.get<PurchaseOrderDetails>(`/warehouse/receipt-orders/${orderId}`)).data
}

export async function postPurchaseReceipt(id: string, orderId: number, lines: PurchaseReceiptLine[]): Promise<void> {
    await api.post('/warehouse/purchase-receipts', { orderId, lines }, { headers: { 'Idempotency-Key': id } })
}

export async function postProductionTransfer(id: string, lotId: number, quantity: string): Promise<void> {
    await api.post('/warehouse/production-transfers', { lotId, quantity }, { headers: { 'Idempotency-Key': id } })
}

export async function postFinishedGoodsReceipt(id: string, lotId: number): Promise<void> {
    await api.post('/warehouse/finished-goods-receipts', { lotId }, { headers: { 'Idempotency-Key': id } })
}
