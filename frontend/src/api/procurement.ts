import type { Catalog } from './catalogs'
import { api } from './client'

export interface PurchaseOrderRequest {
    supplierId: number
    plannedDeliveryDate: string
    lines: { itemId: number, quantity: string }[]
}

export interface CreatedPurchaseOrder {
    id: number
    status: 'CREATED'
    plannedDeliveryDate: string
}

export interface PurchaseOrder {
    id: number
    supplierId: number
    supplierName: string
    orderDate: string
    plannedDeliveryDate: string
    status: string
    totalAmount: string | null
}

export interface PurchaseOrderLine {
    itemId: number
    itemName: string
    unit: string
    quantity: string
    unitPrice: string | null
    amount: string | null
    receivedQuantity: string
    remainingQuantity: string
}

export interface PurchaseOrderDetails {
    order: PurchaseOrder
    lines: PurchaseOrderLine[]
}

export interface PurchaseOrderPage {
    orders: PurchaseOrder[]
    total: number
    pageSize: number
}

export async function getPurchaseOrderOptions(signal: AbortSignal): Promise<Catalog> {
    const response = await api.get<Catalog>('/procurement/order-options', { signal })
    return response.data
}

export async function createPurchaseOrder(data: PurchaseOrderRequest): Promise<CreatedPurchaseOrder> {
    const response = await api.post<CreatedPurchaseOrder>('/procurement/orders', data)
    return response.data
}

export async function getPurchaseOrders(page: number, signal: AbortSignal): Promise<PurchaseOrderPage> {
    const response = await api.get<PurchaseOrderPage>('/procurement/orders', { params: { page }, signal })
    return response.data
}

export async function getPurchaseOrder(id: number): Promise<PurchaseOrderDetails> {
    const response = await api.get<PurchaseOrderDetails>(`/procurement/orders/${id}`)
    return response.data
}

export async function updatePurchaseOrder(id: number, data: PurchaseOrderRequest): Promise<void> {
    await api.put(`/procurement/orders/${id}`, data)
}

export async function sendPurchaseOrder(id: number): Promise<void> {
    await api.post(`/procurement/orders/${id}/send`)
}
