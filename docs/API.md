## Администратор (`ADMIN`)

### Учётные записи

| Запрос | Что делает |
|---|---|
| `GET /api/users` | Получить список сотрудников |
| `POST /api/users` | Создать сотрудника, сгенерировать временный пароль и отправить письмо. В ответе — `user` и `emailSent` |
| `PUT /api/users/{id}` | Изменить ФИО, email и роль |
| `PATCH /api/users/{id}/status` | Заблокировать (`enabled: false`) или разблокировать (`enabled: true`) учётную запись |
| `POST /api/users/{id}/password-reset` | Сгенерировать и отправить новый временный пароль |
| `DELETE /api/users/{id}` | Удалить учётную запись с учётом правил защиты администраторов |

### Справочники

| Запрос | Что делает |
|---|---|
| `GET /api/catalogs` | Получить контрагентов и номенклатуру |
| `POST /api/catalogs/counterparties` | Добавить контрагента с типом лица и признаком покупателя или поставщика |
| `PUT /api/catalogs/counterparties/{id}` | Изменить контрагента |
| `DELETE /api/catalogs/counterparties/{id}` | Удалить контрагента |
| `POST /api/catalogs/items` | Добавить позицию номенклатуры с категорией и единицей измерения |
| `PUT /api/catalogs/items/{id}` | Изменить позицию номенклатуры |
| `DELETE /api/catalogs/items/{id}` | Удалить позицию номенклатуры |
| `GET /api/catalogs/purchase-prices` | Получить закупочные цены |
| `PUT /api/catalogs/purchase-prices` | Добавить или обновить закупочную цену по поставщику, позиции и дате начала действия |
| `DELETE /api/catalogs/purchase-prices` | Удалить цену по параметрам `supplierId`, `itemId`, `validFrom` |
| `GET /api/catalogs/sales-prices` | Получить базовые и индивидуальные цены продаж |
| `PUT /api/catalogs/sales-prices` | Добавить или обновить цену продажи. Для индивидуальной цены указывается `buyerId` |
| `DELETE /api/catalogs/sales-prices` | Удалить цену по параметрам `itemId`, `validFrom` и, для индивидуальной цены, `buyerId` |
| `GET /api/catalogs/roast-degrees` | Получить степени обжарки и нормативы ужарки |
| `POST /api/catalogs/roast-degrees` | Добавить степень обжарки |
| `PUT /api/catalogs/roast-degrees/{id}` | Изменить название и норматив ужарки |
| `DELETE /api/catalogs/roast-degrees/{id}` | Удалить степень обжарки |
| `GET /api/catalogs/packaging-specifications` | Получить спецификации фасовки |
| `POST /api/catalogs/packaging-specifications` | Добавить спецификацию с видом обжаренного кофе, массой нетто и нормами расхода упаковки |
| `PUT /api/catalogs/packaging-specifications/{id}` | Изменить спецификацию |
| `DELETE /api/catalogs/packaging-specifications/{id}` | Удалить спецификацию |

## Менеджер по закупкам (`PROCUREMENT_MANAGER`)

| Запрос | Что делает |
|---|---|
| `GET /api/procurement/order-options` | Получить поставщиков, зелёный кофе и упаковку для формы заказа |
| `GET /api/procurement/orders?page=1` | Получить список заказов поставщикам с пагинацией |
| `GET /api/procurement/orders/{id}` | Получить заказ, его позиции, цены, полученное и неполученное количество |
| `POST /api/procurement/orders` | Создать заказ с поставщиком, плановой датой поставки и позициями |
| `PUT /api/procurement/orders/{id}` | Изменить заказ в статусе «Создан» |
| `POST /api/procurement/orders/{id}/send` | Зафиксировать цены и перевести заказ в статус «Отправлен» |

## Кладовщик (`STOREKEEPER`)

| Запрос | Что делает |
|---|---|
| `GET /api/warehouse/stock?location=RAW_MATERIAL_WAREHOUSE&page=1` | Получить физические и доступные остатки по партиям в выбранном месте учёта |
| `GET /api/warehouse/receipt-orders?page=1` | Получить отправленные и частично полученные заказы, доступные для приёмки |
| `GET /api/warehouse/receipt-orders/{id}` | Получить позиции заказа и количество, которое ещё можно принять |
| `POST /api/warehouse/purchase-receipts` | Провести приёмку по заказу поставщику и зарегистрировать партии на складе сырья |
| `POST /api/warehouse/production-transfers` | Передать указанное количество сырья или упаковки из партии в производство |
| `POST /api/warehouse/finished-goods-receipts` | Переместить всю партию, выпущенную при фасовке, из производства на склад готовой продукции |

Для трёх складских `POST` требуется заголовок `Idempotency-Key` со значением UUID.

## Менеджер по продажам (`SALES_MANAGER`)

| Запрос | Что делает |
|---|---|
| `GET /api/sales/order-options` | Получить покупателей и готовую продукцию для формы заказа |
| `GET /api/sales/orders?page=1` | Получить список заказов покупателей с пагинацией |
| `GET /api/sales/orders/{id}` | Получить заказ, его позиции, цены и зарезервированные партии |
| `POST /api/sales/orders` | Создать заказ с покупателем, позициями и количеством упаковок |
| `PUT /api/sales/orders/{id}` | Изменить заказ в статусе «Создан» |
| `POST /api/sales/orders/{id}/confirm` | Подтвердить заказ, зафиксировать цены и зарезервировать партии по FEFO |
| `POST /api/sales/orders/{id}/cancel` | Отменить созданный или подтверждённый заказ и освободить резерв, если он был |
| `POST /api/sales/orders/{id}/ship` | Отгрузить подтверждённый заказ по резерву с проверкой срока годности партий |
