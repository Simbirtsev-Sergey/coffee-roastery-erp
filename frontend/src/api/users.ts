import { api } from './client'
import type { Role } from '../auth/roles'

export interface NewUserRequest {
    login: string
    fullName: string
    email: string
    role: Role
}

export type UpdateUserRequest = Pick<NewUserRequest, 'fullName' | 'email' | 'role'>

export interface UserDto {
    id: number
    login: string
    fullName: string
    email: string
    role: Role
    enabled: boolean
    createdAt: string
}


export interface UserCredentialsResponse {
    user: UserDto
    emailSent: boolean
}

export async function createUser(data: NewUserRequest): Promise<UserCredentialsResponse> {
    const response = await api.post<UserCredentialsResponse>('/users', data)
    return response.data
}

export async function resetPassword(userId: number): Promise<UserCredentialsResponse> {
    const response = await api.post<UserCredentialsResponse>(
        `/users/${userId}/password-reset`,
    )
    return response.data
}

export async function updateUserStatus(userId: number, enabled: boolean): Promise<void> {
    await api.patch(`/users/${userId}/status`, { enabled })
}

export async function updateUser(userId: number, data: UpdateUserRequest): Promise<void> {
    await api.put(`/users/${userId}`, data)
}

export async function deleteUser(userId: number): Promise<void> {
    await api.delete(`/users/${userId}`)
}

export async function getUsers(signal?: AbortSignal): Promise<UserDto[]> {
    const response = await api.get<UserDto[]>('/users', { signal })
    return response.data
}
