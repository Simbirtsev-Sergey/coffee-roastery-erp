import { api } from './client'
import type { CatalogItem } from './catalogs'

export const PRODUCTION_STATUS_LABELS = { CREATED: 'Создано', COMPLETED: 'Завершено' }

type Status = keyof typeof PRODUCTION_STATUS_LABELS

export interface ProductionLot {
    id: number
    itemId: number
    itemName: string
    category: CatalogItem['category']
    unit: string
    number: string
    available: string
}

export interface NewRoastingTask {
    greenLotId: number
    roastDegreeId: number
    plannedGreenKg: string
}

export interface RoastingActualMass {
    actualGreenKg?: string | null
    actualRoastedKg?: string | null
}

export interface RoastingTask extends RoastingActualMass {
    id: number
    greenLotNumber: string
    greenCoffeeName: string
    roastDegree: string
    lossPercent: string
    plannedGreenKg: string
    plannedRoastedKg: string
    actualLossPercent: string | null
    status: Status
    outputLotNumber: string | null
}

export interface NewPackagingTask {
    finishedItemId: number
    plannedPacks: number
}

export interface CompletePackagingTask {
    actualPacks: number
    expiresOn: string
    lines: { lotId: number, quantity: string }[]
}

export interface PackagingTask {
    id: number
    finishedItemName: string
    plannedPacks: number
    actualPacks: number | null
    status: Status
    outputLotNumber: string | null
    expiresOn: string | null
}

export interface PackagingRequirement {
    itemId: number
    itemName: string
    unit: string
    quantity: string
    plannedQuantity: string
}

export interface PackagingDetails {
    task: PackagingTask
    requirements: PackagingRequirement[]
}

export async function getProductionLots(signal: AbortSignal): Promise<ProductionLot[]> {
    return (await api.get<ProductionLot[]>('/production/lots', { signal })).data
}

export async function getRoastingTasks(signal: AbortSignal): Promise<RoastingTask[]> {
    return (await api.get<RoastingTask[]>('/production/roasting-tasks', { signal })).data
}

export async function createRoastingTask(request: NewRoastingTask): Promise<void> {
    await api.post('/production/roasting-tasks', request)
}

export async function updateRoastingMass(id: number, request: RoastingActualMass): Promise<void> {
    await api.put(`/production/roasting-tasks/${id}/actual-mass`, request)
}

export async function completeRoastingTask(id: number, roastedItemId: number): Promise<void> {
    await api.post(`/production/roasting-tasks/${id}/complete`, { roastedItemId })
}

export async function getPackagingTasks(signal: AbortSignal): Promise<PackagingTask[]> {
    return (await api.get<PackagingTask[]>('/production/packaging-tasks', { signal })).data
}

export async function getPackagingTask(id: number): Promise<PackagingDetails> {
    return (await api.get<PackagingDetails>(`/production/packaging-tasks/${id}`)).data
}

export async function createPackagingTask(request: NewPackagingTask): Promise<void> {
    await api.post('/production/packaging-tasks', request)
}

export async function completePackagingTask(id: number, request: CompletePackagingTask): Promise<void> {
    await api.post(`/production/packaging-tasks/${id}/complete`, request)
}
