import { authClient, retryWithAccessToken } from './client'
import type { Role } from '../auth/roles'

// Типы повторяют DTO бэкенда: LoginRequest, LoginResponse, CurrentUserDto,
// ChangePasswordRequest.

export interface LoginRequest {
    login: string
    password: string
}

export interface LoginResponse {
    accessToken: string
    mustChangePassword: boolean
}

export interface CurrentUser {
    id: number
    login: string
    fullName: string
    email: string
    role: Role
    mustChangePassword: boolean
}

export interface ChangePasswordRequest {
    currentPassword: string
    newPassword: string
}

let cookieQueue = Promise.resolve()

function withRefreshCookieLock<T>(action: () => Promise<T>): Promise<T> {
    // На одном origin вкладки используют одну refresh-cookie.
    if (navigator.locks) {
        return navigator.locks.request('coffee-erp-refresh-cookie', action)
    }

    const result = cookieQueue.then(action)
    cookieQueue = result.then(() => undefined, () => undefined)
    return result
}

function postAuth<T>(path: string, data?: LoginRequest): Promise<T> {
    return withRefreshCookieLock(async () => {
        await authClient.get('/auth/csrf')
        const response = await authClient.post<T>(path, data)
        return response.data
    })
}

export function login(data: LoginRequest): Promise<LoginResponse> {
    return postAuth<LoginResponse>('/auth/login', data)
}

export function refresh(): Promise<LoginResponse> {
    return postAuth<LoginResponse>('/auth/refresh')
}

export function logout(): Promise<void> {
    return postAuth<void>('/auth/logout')
}

export async function getMe(accessToken: string): Promise<CurrentUser> {
    // Этот запрос может выполняться внутри refresh, поэтому идёт мимо перехватчика 401.
    const response = await authClient.get<CurrentUser>('/auth/me', {
        headers: { Authorization: `Bearer ${accessToken}` },
    })
    return response.data
}

export function changePassword(data: ChangePasswordRequest): Promise<LoginResponse> {
    return retryWithAccessToken((token) => withRefreshCookieLock(async () => {
        const response = await authClient.put<LoginResponse>('/users/me/password', data, {
            headers: token ? { Authorization: `Bearer ${token}` } : {},
        })
        return response.data
    }))
}
