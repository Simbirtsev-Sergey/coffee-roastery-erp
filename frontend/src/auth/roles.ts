// Те же значения, что в enum Role на бэкенде.
export type Role =
    | 'ADMIN'
    | 'SALES_MANAGER'
    | 'PROCUREMENT_MANAGER'
    | 'STOREKEEPER'
    | 'PRODUCTION_MANAGER'
    | 'DIRECTOR'

// Названия ролей для показа в интерфейсе.
export const ROLE_LABELS: Record<Role, string> = {
    ADMIN: 'Администратор',
    SALES_MANAGER: 'Менеджер по продажам',
    PROCUREMENT_MANAGER: 'Менеджер по закупкам',
    STOREKEEPER: 'Кладовщик',
    PRODUCTION_MANAGER: 'Начальник производства',
    DIRECTOR: 'Руководитель',
}
