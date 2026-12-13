import { App as AntApp, ConfigProvider } from 'antd'
import ruRu from 'antd/locale/ru_RU'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router'
import AuthProvider from './auth/AuthProvider'
import RequireAuth from './auth/RequireAuth'
import RequireRole from './auth/RequireRole'
import AppLayout from './layout/AppLayout'
import CatalogsPage from './pages/CatalogsPage'
import ChangePasswordPage from './pages/ChangePasswordPage'
import HomePage from './pages/HomePage'
import LoginPage from './pages/LoginPage'
import ProductionPage from './pages/ProductionPage'
import PurchaseOrdersPage from './pages/PurchaseOrdersPage'
import ReportsPage from './pages/ReportsPage'
import SalesOrdersPage from './pages/SalesOrdersPage'
import UsersPage from './pages/UsersPage'
import WarehouseReceiptsPage from './pages/WarehouseReceiptsPage'
import WarehouseStockPage from './pages/WarehouseStockPage'

// Порядок обёрток:
//   ConfigProvider — русский язык и цвета Ant Design;
//   AntApp         — даёт компонентам всплывающие сообщения (App.useApp().message);
//   AuthProvider   — кто вошёл в систему (useAuth());
//   BrowserRouter  — адреса страниц в браузере.
export default function App() {
    return (
        <ConfigProvider locale={ruRu} theme={{ token: { colorPrimary: '#d19149' } }}>
            <AntApp>
                <AuthProvider>
                    <BrowserRouter>
                        <Routes>
                            {/* Открыта всем */}
                            <Route path="/login" element={<LoginPage />} />

                            {/* Всё остальное — только после входа */}
                            <Route element={<RequireAuth />}>
                                <Route path="/change-password" element={<ChangePasswordPage />} />

                                {/* Рабочие страницы внутри каркаса с меню */}
                                <Route element={<AppLayout />}>
                                    <Route path="/" element={<HomePage />} />

                                    {/* Только для администратора */}
                                    <Route element={<RequireRole roles={['ADMIN']} />}>
                                        <Route path="/users" element={<UsersPage />} />
                                    </Route>
                                    <Route element={<RequireRole roles={['PRODUCTION_MANAGER', 'DIRECTOR', 'PROCUREMENT_MANAGER']} />}>
                                        <Route path="/catalogs" element={<CatalogsPage />} />
                                    </Route>
                                    <Route element={<RequireRole roles={['PRODUCTION_MANAGER']} />}>
                                        <Route path="/production" element={<ProductionPage />} />
                                    </Route>
                                    <Route element={<RequireRole roles={['DIRECTOR']} />}>
                                        <Route path="/reports" element={<ReportsPage />} />
                                    </Route>
                                    <Route element={<RequireRole roles={['PROCUREMENT_MANAGER']} />}>
                                        <Route path="/purchase-orders" element={<PurchaseOrdersPage />} />
                                    </Route>
                                    <Route element={<RequireRole roles={['SALES_MANAGER']} />}>
                                        <Route path="/sales/orders" element={<SalesOrdersPage />} />
                                    </Route>
                                    <Route element={<RequireRole roles={['STOREKEEPER']} />}>
                                        <Route path="/warehouse/stock" element={<WarehouseStockPage />} />
                                        <Route path="/warehouse/purchase-receipts" element={<WarehouseReceiptsPage />} />
                                    </Route>
                                </Route>
                            </Route>

                            {/* Неизвестный адрес → на главную */}
                            <Route path="*" element={<Navigate to="/" replace />} />
                        </Routes>
                    </BrowserRouter>
                </AuthProvider>
            </AntApp>
        </ConfigProvider>
    )
}
