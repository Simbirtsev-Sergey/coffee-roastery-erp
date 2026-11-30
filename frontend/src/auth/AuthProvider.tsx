import { useCallback, useEffect, useMemo, useRef, useState, type ReactNode } from 'react'
import { App } from 'antd'
import * as authApi from '../api/auth'
import type { CurrentUser } from '../api/auth'
import { configureSessionRecovery, isUnauthorized, setAccessToken } from '../api/client'
import { getErrorMessage } from '../api/errors'
import { AuthContext, type AuthContextValue } from './authContext'

// Хранит, кто вошёл в систему, и умеет входить, менять пароль и выходить.
// Оборачивает всё приложение (см. App.tsx), поэтому useAuth() доступен везде.
export default function AuthProvider({ children }: { children: ReactNode }) {
    const [user, setUser] = useState<CurrentUser | null>(null)
    const [initializing, setInitializing] = useState(true)
    const [loggingOut, setLoggingOut] = useState(false)
    const activeUserId = useRef<number | null>(null)
    const refreshInFlight = useRef<Promise<void> | null>(null)
    const logoutInProgress = useRef(false)
    const { message } = App.useApp()

    const startSession = useCallback(async (token: string) => {
        const currentUser = await authApi.getMe(token)
        if (activeUserId.current !== null && activeUserId.current !== currentUser.id) {
            // Другая вкладка могла войти под другим сотрудником через общую cookie.
            setAccessToken(null)
        }
        activeUserId.current = currentUser.id
        setAccessToken(token)
        setUser(currentUser)
    }, [])

    const refreshSession = useCallback(() => {
        if (logoutInProgress.current) {
            return Promise.reject(new Error('Выполняется выход из системы'))
        }

        refreshInFlight.current ??= authApi.refresh()
            .then(({ accessToken }) => startSession(accessToken))
            .finally(() => { refreshInFlight.current = null })

        return refreshInFlight.current
    }, [startSession])

    const login = useCallback(async (loginValue: string, password: string) => {
        const response = await authApi.login({ login: loginValue, password })
        await startSession(response.accessToken)
    }, [startSession])

    const changePassword = useCallback(async (currentPassword: string, newPassword: string) => {
        const response = await authApi.changePassword({ currentPassword, newPassword })
        // Старый токен мог быть с pwd_change = true, поэтому переходим на новый.
        await startSession(response.accessToken)
    }, [startSession])

    const logout = useCallback(async () => {
        if (logoutInProgress.current) {
            return false
        }
        logoutInProgress.current = true
        setLoggingOut(true)

        try {
            if (refreshInFlight.current) {
                // Выход должен получить cookie, которую мог только что сменить refresh.
                await Promise.allSettled([refreshInFlight.current])
            }
            await authApi.logout()
            setAccessToken(null)
            activeUserId.current = null
            setUser(null)
            return true
        } catch (error) {
            message.error(getErrorMessage(error, 'Не удалось выйти из системы'))
            return false
        } finally {
            logoutInProgress.current = false
            setLoggingOut(false)
        }
    }, [message])

    useEffect(() => {
        return configureSessionRecovery(refreshSession, () => {
            activeUserId.current = null
            setUser(null)
            message.warning('Сеанс истёк, войдите снова')
        })
    }, [refreshSession, message])

    useEffect(() => {
        let active = true
        void refreshSession()
            .catch((error: unknown) => {
                if (active && !isUnauthorized(error)) {
                    message.error(getErrorMessage(error, 'Не удалось восстановить сеанс'))
                }
            })
            .finally(() => {
                if (active) {
                    setInitializing(false)
                }
            })
        return () => { active = false }
    }, [refreshSession, message])

    const value = useMemo<AuthContextValue>(
        () => ({ user, initializing, loggingOut, login, changePassword, logout }),
        [user, initializing, loggingOut, login, changePassword, logout],
    )

    return <AuthContext value={value}>{children}</AuthContext>
}
