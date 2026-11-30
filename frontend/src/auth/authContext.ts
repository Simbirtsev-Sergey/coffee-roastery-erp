import { createContext, useContext } from 'react'
import type { CurrentUser } from '../api/auth'

// Что AuthProvider раздаёт всем компонентам приложения.
export interface AuthContextValue {
    // Текущий пользователь или null, если никто не вошёл.
    user: CurrentUser | null
    initializing: boolean
    loggingOut: boolean
    login: (login: string, password: string) => Promise<void>
    changePassword: (currentPassword: string, newPassword: string) => Promise<void>
    logout: () => Promise<boolean>
}

export const AuthContext = createContext<AuthContextValue | null>(null)

// Любой компонент получает данные о входе так: const { user, logout } = useAuth()
export function useAuth(): AuthContextValue {
    const context = useContext(AuthContext)
    if (!context) {
        throw new Error('useAuth нужно вызывать внутри <AuthProvider>')
    }
    return context
}
