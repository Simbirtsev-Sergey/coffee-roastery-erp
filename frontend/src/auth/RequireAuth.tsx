import { Spin } from 'antd'
import { Navigate, Outlet, useLocation } from 'react-router'
import { useAuth } from './authContext'
import CenteredPage from '../layout/CenteredPage'

// «Охранник» маршрутов на фронтенде. Оборачивает все страницы, кроме входа.
// Настоящая защита — на бэкенде, а здесь мы просто не показываем страницы,
// которые всё равно ответят 401/403.
export default function RequireAuth() {
    const { user, initializing } = useAuth()
    const location = useLocation()

    if (initializing) {
        return <CenteredPage title="Восстанавливаем вход"><Spin /></CenteredPage>
    }

    // Не вошёл → на страницу входа. Запоминаем, куда он шёл, чтобы вернуть после входа.
    if (!user) {
        return <Navigate to="/login" replace state={{ from: location.pathname + location.search + location.hash }} />
    }

    // Временный пароль → пока не сменит, никуда, кроме экрана смены пароля.
    if (user.mustChangePassword && location.pathname !== '/change-password') {
        return <Navigate to="/change-password" replace />
    }

    // Outlet — место, куда роутер подставит вложенную страницу.
    return <Outlet />
}
