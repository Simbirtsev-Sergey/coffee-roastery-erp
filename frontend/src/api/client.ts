import axios, { type InternalAxiosRequestConfig } from 'axios'

export const api = axios.create({ baseURL: '/api' })
export const authClient = axios.create({
    baseURL: '/api',
    withCredentials: true,
    xsrfCookieName: 'XSRF-TOKEN',
    xsrfHeaderName: 'X-XSRF-TOKEN',
})

interface SessionRequestConfig extends InternalAxiosRequestConfig {
    sessionVersion?: number
    retriedAfterRefresh?: boolean
}

let accessToken: string | null = null
let sessionVersion = 0
let refreshSession: (() => Promise<void>) | null = null
let onUnauthorized: (() => void) | null = null

export function setAccessToken(token: string | null) {
    if (token === null) {
        sessionVersion += 1
    }
    accessToken = token
}

export function isUnauthorized(error: unknown): boolean {
    return axios.isAxiosError(error) && error.response?.status === 401
}

export function configureSessionRecovery(refresh: () => Promise<void>, expire: () => void) {
    refreshSession = refresh
    onUnauthorized = expire

    return () => {
        refreshSession = null
        onUnauthorized = null
    }
}

function expireIfCurrent(token: string | null, version: number) {
    if (token && token === accessToken && version === sessionVersion) {
        setAccessToken(null)
        onUnauthorized?.()
    }
}

async function recoverAccessToken(token: string | null, version: number, error: unknown) {
    if (!isUnauthorized(error) || !token || !accessToken || version !== sessionVersion || !refreshSession) {
        throw error
    }

    // Другой запрос мог уже обновить токен, пока сервер готовил этот ответ 401.
    if (token === accessToken) {
        try {
            await refreshSession()
        } catch (refreshError) {
            if (isUnauthorized(refreshError)) {
                expireIfCurrent(token, version)
            }
            throw refreshError
        }
    }

    if (!accessToken || version !== sessionVersion) {
        throw error
    }
}

// Смена пароля тоже использует Bearer, но её HTTP-запрос меняет refresh-cookie.
// Восстановление выполняется после того, как запрос отпустил блокировку cookie.
export async function retryWithAccessToken<T>(send: (token: string | null) => Promise<T>): Promise<T> {
    const token = accessToken
    const version = sessionVersion
    try {
        return await send(token)
    } catch (error) {
        await recoverAccessToken(token, version, error)
        const newToken = accessToken
        try {
            return await send(newToken)
        } catch (retryError) {
            if (isUnauthorized(retryError)) {
                expireIfCurrent(newToken, version)
            }
            throw retryError
        }
    }
}

api.interceptors.request.use((config: SessionRequestConfig) => {
    config.sessionVersion ??= sessionVersion
    if (config.sessionVersion !== sessionVersion) {
        throw new axios.CanceledError('Сеанс уже завершён')
    }
    if (accessToken) {
        config.headers.Authorization = `Bearer ${accessToken}`
    } else {
        config.headers.delete('Authorization')
    }
    return config
})

api.interceptors.response.use(
    (response) => response,
    async (error: unknown) => {
        if (!axios.isAxiosError(error) || !isUnauthorized(error) || error.config?.signal?.aborted) {
            throw error
        }

        const config: SessionRequestConfig | undefined = error.config
        if (config?.sessionVersion !== sessionVersion) {
            throw error
        }

        const authorization = config.headers.get('Authorization')
        const token = typeof authorization === 'string' && authorization.startsWith('Bearer ')
            ? authorization.slice('Bearer '.length)
            : null

        if (config.retriedAfterRefresh) {
            expireIfCurrent(token, config.sessionVersion)
            throw error
        }

        await recoverAccessToken(token, config.sessionVersion, error)
        config.retriedAfterRefresh = true
        return api.request(config)
    },
)
