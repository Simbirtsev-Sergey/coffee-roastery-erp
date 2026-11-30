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

export async function getUsers(signal?: AbortSignal): Promise<UserDto[]> {
    const response = await api.get<UserDto[]>('/users', { signal })
    return response.data
}
