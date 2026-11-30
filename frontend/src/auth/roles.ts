// Те же значения, что в enum Role на бэкенде.
export type Role =
    | 'ADMIN'
    | 'MANAGER'
    | 'PROCUREMENT_MANAGER'
    | 'SALES_MANAGER'
    | 'STOREKEEPER'
    | 'TECHNOLOGIST'
    | 'ACCOUNTANT'

// Названия ролей для показа в интерфейсе.
export const ROLE_LABELS: Record<Role, string> = {
    ADMIN: 'Администратор',
    MANAGER: 'Руководитель',
    PROCUREMENT_MANAGER: 'Менеджер закупок',
    SALES_MANAGER: 'Менеджер продаж',
    STOREKEEPER: 'Кладовщик',
    TECHNOLOGIST: 'Технолог',
    ACCOUNTANT: 'Бухгалтер',
}
