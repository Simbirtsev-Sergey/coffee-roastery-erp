# API ERP-lite 

## Общие API для всех ролей

| Метод | Маршрут | Назначение |
|---|---|---|
| `GET` | `/api/auth/csrf` | Получить CSRF-cookie для входа, обновления сеанса и выхода |
| `POST` | `/api/auth/login` | Войти по логину и паролю |
| `POST` | `/api/auth/refresh` | Обновить токен доступа по refresh-cookie |
| `POST` | `/api/auth/logout` | Завершить сеанс |
| `GET` | `/api/auth/me` | Получить данные текущего пользователя |
| `PUT` | `/api/users/me/password` | Изменить свой пароль |

## Администратор (`ADMIN`)

| Метод | Маршрут | Назначение |
|---|---|---|
| `GET` | `/api/users` | Получить список пользователей |
| `POST` | `/api/users` | Создать пользователя |
| `PUT` | `/api/users/{id}` | Изменить ФИО, email или роль пользователя |
| `PATCH` | `/api/users/{id}/status` | Заблокировать или разблокировать пользователя |
| `POST` | `/api/users/{id}/password-reset` | Сбросить пароль пользователя |
| `DELETE` | `/api/users/{id}` | Удалить пользователя |

## Руководитель (`DIRECTOR`)

| Метод | Маршрут | Назначение |
|---|---|---|
| `GET` | `/api/catalogs` | Получить контрагентов и номенклатуру |
| `POST` | `/api/catalogs/counterparties` | Создать контрагента |
| `PUT` | `/api/catalogs/counterparties/{id}` | Изменить контрагента |
| `DELETE` | `/api/catalogs/counterparties/{id}` | Удалить контрагента |
| `POST` | `/api/catalogs/items` | Создать позицию номенклатуры |
| `PUT` | `/api/catalogs/items/{id}` | Изменить позицию номенклатуры |
| `DELETE` | `/api/catalogs/items/{id}` | Удалить позицию номенклатуры |
| `GET` | `/api/reports/sales?from=YYYY-MM-DD&to=YYYY-MM-DD` | Получить отчёт по продажам за период |
| `GET` | `/api/reports/purchases?from=YYYY-MM-DD&to=YYYY-MM-DD` | Получить отчёт по закупкам за период |
| `GET` | `/api/reports/stock` | Получить отчёт по текущим остаткам |
| `GET` | `/api/reports/roasting` | Получить отчёт по завершённым обжаркам |

В отчёте по продажам период определяется по дате отгрузки, а в отчёте по закупкам — по дате приёмки. Обе даты считаются по Москве.

## Менеджер по закупкам (`PROCUREMENT_MANAGER`)

| Метод | Маршрут | Назначение |
|---|---|---|
| `GET` | `/api/catalogs` | Получить контрагентов и номенклатуру для работы с ценами |
| `GET` | `/api/catalogs/purchase-prices` | Получить закупочные цены |
| `PUT` | `/api/catalogs/purchase-prices` | Сохранить закупочную цену |
| `DELETE` | `/api/catalogs/purchase-prices?supplierId={id}&itemId={id}&validFrom=YYYY-MM-DD` | Удалить закупочную цену |
| `GET` | `/api/catalogs/sales-prices` | Получить продажные цены |
| `PUT` | `/api/catalogs/sales-prices` | Сохранить базовую или индивидуальную продажную цену |
| `DELETE` | `/api/catalogs/sales-prices?itemId={id}&validFrom=YYYY-MM-DD` | Удалить продажную цену. Для индивидуальной цены добавь `buyerId` |
| `GET` | `/api/procurement/order-options` | Получить поставщиков и позиции для заказа |
| `GET` | `/api/procurement/orders?page=1` | Получить список заказов поставщикам |
| `GET` | `/api/procurement/orders/{id}` | Получить заказ поставщику и его позиции |
| `POST` | `/api/procurement/orders` | Создать заказ поставщику |
| `PUT` | `/api/procurement/orders/{id}` | Изменить созданный заказ |
| `POST` | `/api/procurement/orders/{id}/send` | Отправить заказ и зафиксировать цены позиций |

## Кладовщик (`STOREKEEPER`)

| Метод | Маршрут | Назначение |
|---|---|---|
| `GET` | `/api/warehouse/stock?location=PRODUCTION&page=1` | Получить остатки по партиям в указанном месте |
| `GET` | `/api/warehouse/receipt-orders?page=1` | Получить заказы поставщикам, доступные для приёмки |
| `GET` | `/api/warehouse/receipt-orders/{id}` | Получить позиции заказа и количество к приёмке |
| `POST` | `/api/warehouse/purchase-receipts` | Провести приёмку поставки |
| `POST` | `/api/warehouse/production-transfers` | Передать сырьё или упаковку в производство |
| `POST` | `/api/warehouse/finished-goods-receipts` | Принять партию готовой продукции из производства на склад |

Значения `location` — `RAW_MATERIAL_WAREHOUSE`, `PRODUCTION`, `FINISHED_GOODS_WAREHOUSE`. Для всех трёх складских `POST`-запросов обязателен заголовок `Idempotency-Key` со значением UUID. При повторе той же операции используй тот же ключ.

## Начальник производства (`PRODUCTION_MANAGER`)

| Метод | Маршрут | Назначение |
|---|---|---|
| `GET` | `/api/catalogs` | Получить номенклатуру |
| `POST` | `/api/catalogs/items` | Создать позицию номенклатуры |
| `PUT` | `/api/catalogs/items/{id}` | Изменить позицию номенклатуры |
| `DELETE` | `/api/catalogs/items/{id}` | Удалить позицию номенклатуры |
| `GET` | `/api/catalogs/roast-degrees` | Получить степени обжарки |
| `POST` | `/api/catalogs/roast-degrees` | Добавить степень обжарки |
| `PUT` | `/api/catalogs/roast-degrees/{id}` | Изменить степень обжарки |
| `DELETE` | `/api/catalogs/roast-degrees/{id}` | Удалить степень обжарки |
| `GET` | `/api/catalogs/packaging-specifications` | Получить спецификации фасовки |
| `POST` | `/api/catalogs/packaging-specifications` | Создать спецификацию фасовки |
| `PUT` | `/api/catalogs/packaging-specifications/{id}` | Изменить спецификацию фасовки |
| `DELETE` | `/api/catalogs/packaging-specifications/{id}` | Удалить спецификацию фасовки |
| `GET` | `/api/production/lots` | Получить доступные партии кофе и упаковки в производстве |
| `GET` | `/api/production/roasting-tasks` | Получить задания на обжарку |
| `POST` | `/api/production/roasting-tasks` | Создать задание на обжарку |
| `PUT` | `/api/production/roasting-tasks/{id}/actual-mass` | Указать фактическую массу до и после обжарки |
| `POST` | `/api/production/roasting-tasks/{id}/complete` | Завершить обжарку и создать партию обжаренного кофе |
| `GET` | `/api/production/packaging-tasks` | Получить задания на фасовку |
| `GET` | `/api/production/packaging-tasks/{id}` | Получить задание и нормы расхода |
| `POST` | `/api/production/packaging-tasks` | Создать задание на фасовку |
| `POST` | `/api/production/packaging-tasks/{id}/complete` | Завершить фасовку и создать партию готовой продукции |

## Менеджер по продажам (`SALES_MANAGER`)

| Метод | Маршрут | Назначение |
|---|---|---|
| `GET` | `/api/sales/order-options` | Получить покупателей и готовую продукцию для заказа |
| `GET` | `/api/sales/orders?page=1` | Получить список заказов покупателей |
| `GET` | `/api/sales/orders/{id}` | Получить заказ, позиции и резервы по партиям |
| `POST` | `/api/sales/orders` | Создать заказ покупателя |
| `PUT` | `/api/sales/orders/{id}` | Изменить созданный заказ |
| `POST` | `/api/sales/orders/{id}/confirm` | Подтвердить заказ, зафиксировать цены и зарезервировать продукцию |
| `POST` | `/api/sales/orders/{id}/cancel` | Отменить заказ и освободить резерв при его наличии |
| `POST` | `/api/sales/orders/{id}/ship` | Отгрузить подтверждённый заказ и списать продукцию из зарезервированных партий |

