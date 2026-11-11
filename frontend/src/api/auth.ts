import { api } from './client'

export interface RegisterRequest {
    login: string
    fullName: string
    email: string
    password: string
}

export interface UserDto {
    id: number
    login: string
    fullName: string
    email: string
    role: string | null
    enabled: boolean
    createdAt: string
}

export async function register(data: RegisterRequest): Promise<UserDto> {
    const response = await api.post<UserDto>('/auth/register', data)
    return response.data
}