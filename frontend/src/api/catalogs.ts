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

export async function getCatalog(signal: AbortSignal): Promise<Catalog> {
    const response = await api.get<Catalog>('/catalogs', { signal })
    return response.data
}

export async function createCounterparty(data: NewCounterparty): Promise<void> {
    await api.post('/catalogs/counterparties', data)
}

export async function createCatalogItem(data: NewCatalogItem): Promise<void> {
    await api.post('/catalogs/items', data)
}
