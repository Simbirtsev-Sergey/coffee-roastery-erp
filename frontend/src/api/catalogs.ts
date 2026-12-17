import { api } from './client'

export const PARTY_TYPE_LABELS = {
    INDIVIDUAL: 'Физическое лицо',
    LEGAL_ENTITY: 'Юридическое лицо',
}

export const COUNTERPARTY_KIND_LABELS = { BUYER: 'Покупатель', SUPPLIER: 'Поставщик' }

export const ITEM_CATEGORY_LABELS = {
    GREEN_COFFEE: 'Зелёный кофе',
    ROASTED_COFFEE: 'Обжаренный кофе',
    PACKAGING: 'Упаковочные материалы',
    FINISHED_GOODS: 'Готовая продукция',
}

export interface NewCounterparty {
    name: string
    partyType: keyof typeof PARTY_TYPE_LABELS
    kind: keyof typeof COUNTERPARTY_KIND_LABELS
}

export interface NewCatalogItem {
    name: string
    category: keyof typeof ITEM_CATEGORY_LABELS
    unit: string
}

export type Counterparty = NewCounterparty & { id: number }
export type CatalogItem = NewCatalogItem & { id: number }

export interface Catalog {
    counterparties: Counterparty[]
    items: CatalogItem[]
}

export interface PurchasePriceRequest {
    supplierId: number
    itemId: number
    validFrom: string
    unitPrice: string
}

export type PurchasePrice = PurchasePriceRequest & { supplierName: string, itemName: string }
export type PurchasePriceKey = Omit<PurchasePriceRequest, 'unitPrice'>

export async function getCatalog(signal: AbortSignal): Promise<Catalog> {
    const response = await api.get<Catalog>('/catalogs', { signal })
    return response.data
}

export async function createCounterparty(data: NewCounterparty): Promise<void> {
    await api.post('/catalogs/counterparties', data)
}

export async function updateCounterparty(id: number, data: NewCounterparty): Promise<void> {
    await api.put(`/catalogs/counterparties/${id}`, data)
}

export async function deleteCounterparty(id: number): Promise<void> {
    await api.delete(`/catalogs/counterparties/${id}`)
}

export async function createCatalogItem(data: NewCatalogItem): Promise<void> {
    await api.post('/catalogs/items', data)
}

export async function updateCatalogItem(id: number, data: NewCatalogItem): Promise<void> {
    await api.put(`/catalogs/items/${id}`, data)
}

export async function deleteCatalogItem(id: number): Promise<void> {
    await api.delete(`/catalogs/items/${id}`)
}

export async function getPurchasePrices(signal: AbortSignal): Promise<PurchasePrice[]> {
    const response = await api.get<PurchasePrice[]>('/catalogs/purchase-prices', { signal })
    return response.data
}

export async function savePurchasePrice(data: PurchasePriceRequest): Promise<void> {
    await api.put('/catalogs/purchase-prices', data)
}

export async function deletePurchasePrice({ supplierId, itemId, validFrom }: PurchasePriceKey): Promise<void> {
    await api.delete('/catalogs/purchase-prices', { params: { supplierId, itemId, validFrom } })
}

export interface RoastDegreeRequest { name: string, lossPercent: string }
export type RoastDegree = RoastDegreeRequest & { id: number }

export async function getRoastDegrees(signal: AbortSignal): Promise<RoastDegree[]> {
    return (await api.get<RoastDegree[]>('/catalogs/roast-degrees', { signal })).data
}

export async function saveRoastDegree(id: number | null, data: RoastDegreeRequest): Promise<void> {
    if (id === null) await api.post('/catalogs/roast-degrees', data)
    else await api.put(`/catalogs/roast-degrees/${id}`, data)
}

export async function deleteRoastDegree(id: number): Promise<void> {
    await api.delete(`/catalogs/roast-degrees/${id}`)
}

export interface PackagingSpecificationRequest {
    finishedItemId: number
    roastedCoffeeId: number
    netWeightKg: string
    materials: { itemId: number, quantity: string }[]
}

export interface PackagingSpecification extends PackagingSpecificationRequest {
    id: number
    finishedItemName: string
    roastedCoffeeName: string
    materials: { itemId: number, itemName: string, unit: string, quantity: string }[]
}

export async function getPackagingSpecifications(signal: AbortSignal): Promise<PackagingSpecification[]> {
    return (await api.get<PackagingSpecification[]>('/catalogs/packaging-specifications', { signal })).data
}

export async function savePackagingSpecification(id: number | null, data: PackagingSpecificationRequest): Promise<void> {
    if (id === null) await api.post('/catalogs/packaging-specifications', data)
    else await api.put(`/catalogs/packaging-specifications/${id}`, data)
}

export async function deletePackagingSpecification(id: number): Promise<void> {
    await api.delete(`/catalogs/packaging-specifications/${id}`)
}
