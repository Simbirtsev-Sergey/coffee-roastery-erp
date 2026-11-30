import { api } from './client'
import type { Role } from '../auth/roles'

export interface NewUserRequest {
    login: string
    fullName: string
    email: string
    role: Role
}

export interface UserDto {
    id: number
    login: string
    fullName: string
    email: string
    role: Role
    enabled: boolean
    createdAt: string
}


export async function createUser(data: NewUserRequest): Promise<UserDto> {
    const response = await api.post<UserDto>('/users', data)
    return response.data
}

export async function getUsers(signal?: AbortSignal): Promise<UserDto[]> {
    const response = await api.get<UserDto[]>('/users', { signal })
    return response.data
}
