import type { Catalog } from './catalogs'
import { api } from './client'

export type SalesStatus = 'CREATED' | 'CONFIRMED' | 'CANCELLED' | 'SHIPPED'
export type SalesAction = 'confirm' | 'cancel' | 'ship'

export const SALES_STATUS_LABELS: Record<SalesStatus, string> = {
    CREATED: 'Создан', CONFIRMED: 'Подтверждён', CANCELLED: 'Отменён', SHIPPED: 'Отгружен',
}

export interface SalesOrderRequest {
    buyerId: number
    lines: { itemId: number, quantity: string }[]
}

export interface SalesOrder {
    id: number
    buyerId: number
    buyerName: string
    orderDate: string
    status: SalesStatus
    totalAmount: string | null
}

export interface SalesOrderLine {
    itemId: number
    itemName: string
    quantity: string
    unitPrice: string | null
    amount: string | null
}

export interface SalesReservation {
    lotId: number
    lotNumber: string
    itemName: string
    expiresOn: string | null
    quantity: string
    active: boolean
}

export interface SalesOrderDetails {
    order: SalesOrder
    lines: SalesOrderLine[]
    reservations: SalesReservation[]
}

export interface SalesOrderPage {
    orders: SalesOrder[]
    total: number
    pageSize: number
}

export interface SalesPriceRequest {
    buyerId: number | null
    itemId: number
    validFrom: string
    unitPrice: string
}

export type SalesPrice = SalesPriceRequest & { buyerName: string | null, itemName: string }
export type SalesPriceKey = Omit<SalesPriceRequest, 'unitPrice'>

export async function getSalesPrices(signal: AbortSignal): Promise<SalesPrice[]> {
    return (await api.get<SalesPrice[]>('/catalogs/sales-prices', { signal })).data
}

export async function saveSalesPrice(values: SalesPriceRequest): Promise<void> {
    await api.put('/catalogs/sales-prices', values)
}

export async function deleteSalesPrice({ buyerId, itemId, validFrom }: SalesPriceKey): Promise<void> {
    await api.delete('/catalogs/sales-prices', { params: { buyerId, itemId, validFrom } })
}

export async function getSalesOptions(signal: AbortSignal): Promise<Catalog> {
    return (await api.get<Catalog>('/sales/order-options', { signal })).data
}

export async function getSalesOrders(page: number, signal: AbortSignal): Promise<SalesOrderPage> {
    return (await api.get<SalesOrderPage>('/sales/orders', { params: { page }, signal })).data
}

export async function getSalesOrder(id: number): Promise<SalesOrderDetails> {
    return (await api.get<SalesOrderDetails>(`/sales/orders/${id}`)).data
}

export async function createSalesOrder(values: SalesOrderRequest): Promise<number> {
    return (await api.post<{ id: number }>('/sales/orders', values)).data.id
}

export async function updateSalesOrder(id: number, values: SalesOrderRequest): Promise<void> {
    await api.put(`/sales/orders/${id}`, values)
}

export async function changeSalesStatus(id: number, action: SalesAction): Promise<void> {
    await api.post(`/sales/orders/${id}/${action}`)
}
