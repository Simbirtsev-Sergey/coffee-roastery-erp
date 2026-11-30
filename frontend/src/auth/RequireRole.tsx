import { Navigate, Outlet } from 'react-router'
import { useAuth } from './authContext'
import type { Role } from './roles'

// Пускает на вложенные страницы только пользователей с одной из ролей.
// Остальных возвращает на главную. Используется внутри RequireAuth,
// поэтому здесь пользователь уже точно вошёл в систему.
export default function RequireRole({ roles }: { roles: Role[] }) {
    const { user } = useAuth()

    if (!user || !roles.includes(user.role)) {
        return <Navigate to="/" replace />
    }

    return <Outlet />
}
