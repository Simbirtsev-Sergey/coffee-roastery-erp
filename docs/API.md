## API

### Роли

| Код | Роль |
|---|---|
| `ADMIN` | Администратор |
| `SALES_MANAGER` | Менеджер по продажам |
| `PROCUREMENT_MANAGER` | Менеджер по закупкам |
| `STOREKEEPER` | Кладовщик |
| `PRODUCTION_MANAGER` | Начальник производства |
| `DIRECTOR` | Руководитель |

В существующей БД при запуске бэкенда `MANAGER` заменяется на `DIRECTOR`, `TECHNOLOGIST` — на `PRODUCTION_MANAGER`. Учётные записи с прежней ролью `ACCOUNTANT` и их refresh-сессии удаляются.

### Эндпоинты

| Запрос | Кому доступен | Что делает |
|---|---|---|
| `POST /api/auth/login` | всем | логин и пароль → токен и данные пользователя |
| `GET /api/auth/me` | вошедшим | «кто я и какая у меня роль», фронт вызывает при загрузке |
| `POST /api/auth/refresh` | по cookie | новый access-токен |
| `POST /api/auth/logout` | вошедшим | выход |
| `GET /api/users` | ADMIN | список пользователей с пагинацией |
| `POST /api/users` | ADMIN | создать пользователя (вместо нынешнего `/register`) |
| `PUT /api/users/{id}` | ADMIN | изменить ФИО, email и роль через поля `fullName`, `email`, `role` |
| `DELETE /api/users/{id}` | ADMIN | удалить учётную запись |
| `PATCH /api/users/{id}/status` | ADMIN | установить статус `{"enabled": false}` для блокировки или `{"enabled": true}` для разблокировки |
| `POST /api/users/{id}/password-reset` | ADMIN | задать новый пароль |
| `PUT /api/users/me/password` | вошедшим | сменить свой пароль |
| `GET /api/catalogs` | ADMIN | получить контрагентов и номенклатуру |
| `POST /api/catalogs/counterparties` | ADMIN | добавить контрагента через `name`, `partyType` и `kind` |
| `PUT /api/catalogs/counterparties/{id}` | ADMIN | обновить наименование, тип лица и вид контрагента |
| `DELETE /api/catalogs/counterparties/{id}` | ADMIN | удалить контрагента, свободного от ссылок заказов и цен |
| `POST /api/catalogs/items` | ADMIN | добавить позицию через `name`, `category` и `unit` |
| `PUT /api/catalogs/items/{id}` | ADMIN | изменить наименование, категорию и единицу измерения |
| `DELETE /api/catalogs/items/{id}` | ADMIN | удалить позицию, свободную от ссылок |
| `GET /api/catalogs/purchase-prices` | ADMIN | получить справочник закупочных цен |
| `PUT /api/catalogs/purchase-prices` | ADMIN | сохранить цену по `supplierId`, `itemId`, `validFrom` и `unitPrice` |
| `DELETE /api/catalogs/purchase-prices?supplierId=1&itemId=2&validFrom=2026-01-01` | ADMIN | удалить запись о закупочной цене с указанной датой начала действия |
| `GET /api/catalogs/sales-prices` | ADMIN | получить базовые и индивидуальные продажные цены |
| `PUT /api/catalogs/sales-prices` | ADMIN | сохранить цену по `buyerId`, `itemId`, `validFrom` и `unitPrice` |
| `DELETE /api/catalogs/sales-prices?itemId=2&validFrom=2026-01-01` | ADMIN | удалить базовую цену либо индивидуальную при добавлении `buyerId` |
| `GET /api/catalogs/roast-degrees` | ADMIN | получить степени обжарки |
| `POST /api/catalogs/roast-degrees` | ADMIN | добавить степень по `name` и `lossPercent` |
| `PUT /api/catalogs/roast-degrees/{id}` | ADMIN | изменить название и норматив ужарки |
| `DELETE /api/catalogs/roast-degrees/{id}` | ADMIN | удалить степень обжарки |
| `GET /api/catalogs/packaging-specifications` | ADMIN | получить спецификации фасовки и нормы упаковочных материалов |
| `POST /api/catalogs/packaging-specifications` | ADMIN | создать спецификацию для одной позиции готовой продукции |
| `PUT /api/catalogs/packaging-specifications/{id}` | ADMIN | изменить кофе, массу нетто и нормы упаковки |
| `DELETE /api/catalogs/packaging-specifications/{id}` | ADMIN | удалить спецификацию фасовки |
| `GET /api/sales/order-options` | SALES_MANAGER | получить покупателей и готовую продукцию |
| `GET /api/sales/orders?page=1` | SALES_MANAGER | получить список заказов по 20 записей на страницу |
| `GET /api/sales/orders/{id}` | SALES_MANAGER | получить заказ, цены, стоимость и партии его резерва |
| `POST /api/sales/orders` | SALES_MANAGER | создать заказ по `buyerId` и `lines` с полями `itemId`, `quantity` |
| `PUT /api/sales/orders/{id}` | SALES_MANAGER | изменить заказ со статусом `CREATED` |
| `POST /api/sales/orders/{id}/confirm` | SALES_MANAGER | зафиксировать цены и зарезервировать продукцию по FEFO |
| `POST /api/sales/orders/{id}/cancel` | SALES_MANAGER | отменить созданный или подтверждённый заказ и освободить резерв |
| `POST /api/sales/orders/{id}/ship` | SALES_MANAGER | отгрузить весь подтверждённый заказ по зарезервированным партиям |
| `GET /api/procurement/order-options` | PROCUREMENT_MANAGER | получить поставщиков, зелёный кофе и упаковочные материалы |
| `POST /api/procurement/orders` | PROCUREMENT_MANAGER | создать заказ через `supplierId`, `plannedDeliveryDate` и `lines` с полями `itemId`, `quantity` |
| `GET /api/procurement/orders?page=1` | PROCUREMENT_MANAGER | получить список заказов по 20 записей на страницу |
| `GET /api/procurement/orders/{id}` | PROCUREMENT_MANAGER | получить заказ и его позиции |
| `PUT /api/procurement/orders/{id}` | PROCUREMENT_MANAGER | изменить поставщика, плановую дату и позиции заказа со статусом `CREATED` |
| `POST /api/procurement/orders/{id}/send` | PROCUREMENT_MANAGER | зафиксировать цены позиций и перевести заказ в `SENT` |
| `GET /api/warehouse/stock?location=RAW_MATERIAL_WAREHOUSE&page=1` | STOREKEEPER | получить физические остатки партий по месту учёта, 20 строк на страницу |
| `GET /api/warehouse/receipt-orders?page=1` | STOREKEEPER | получить список отправленных и частично полученных заказов |
| `GET /api/warehouse/receipt-orders/{id}` | STOREKEEPER | получить позиции заказа и неполученные количества |
| `POST /api/warehouse/purchase-receipts` | STOREKEEPER | провести приёмку по `orderId` и `lines` с полями `itemId`, `lotNumber`, `quantity`, `expiresOn` (необязательно) |
| `POST /api/warehouse/production-transfers` | STOREKEEPER | провести передачу со склада сырья в производство по `lotId` и `quantity` |
| `POST /api/warehouse/finished-goods-receipts` | STOREKEEPER | принять всю партию готовой продукции из производства по `lotId` |

При блокировке, снятии роли или удалении последнего активного администратора с постоянным паролем сервер возвращает `409 Conflict`. Удалить учётную запись первого администратора, заданную `ADMIN_LOGIN`, может её владелец, если в системе останется другой администратор с доступом.

Для спецификации фасовки передаются `finishedItemId`, `roastedCoffeeId`, `netWeightKg` и `materials` со строками `itemId`, `quantity`. Масса указывается в килограммах. Количество материала — расход на одну упаковку в его единице измерения. Масса, количества и `lossPercent` для степени обжарки передаются десятичными строками.

Дата поставки передаётся строкой `YYYY-MM-DD`, количество — десятичной строкой. Создание заказа возвращает `201 Created` с идентификатором, статусом `CREATED` и плановой датой поставки.

При изменении заказа передаётся такое же тело запроса, как при создании. Сервер возвращает `204 No Content` при успехе, `404 Not Found` для отсутствующего заказа и `409 Conflict`, если статус заказа уже изменился.

Для заказа в статусе `CREATED` применяется последняя цена по поставщику и позиции с `validFrom` не позднее даты создания заказа по московскому времени. При отсутствии цены `unitPrice` и `amount` соответствующей позиции равны `null`, как и `totalAmount` заказа. Цены, суммы и количества передаются десятичными строками.

Отправка заказа возвращает `204 No Content` при успехе и `409 Conflict`, если заказ в другом статусе, отсутствует дата, позиции или цены. Повторный запрос для `SENT` возвращает `204` с сохранением уже зафиксированных цен. Поля `receivedQuantity` и `remainingQuantity` по каждой позиции учитывают только приёмки в статусе `POSTED`.

В справочнике продажных цен базовая цена имеет `buyerId: null`. В заказе цена определяется на дату создания по московскому времени. Сначала выбирается последняя действующая индивидуальная цена покупателя, при её отсутствии — последняя базовая. Количество упаковок передаётся строкой с положительным целым числом. Цена и сумма передаются десятичными строками, а при отсутствии цены итог заказа равен `null`.

При подтверждении годные партии со склада готовой продукции резервируются от ближайшего срока годности к дальнему, при равном сроке — по идентификатору партии. Дата срока годности включается в период годности. При отгрузке сервер заново проверяет все партии резерва по московской дате. Незавершённый или просроченный резерв и нехватка годного остатка возвращают `409 Conflict` без частичного проведения. Повтор подтверждения, отмены или отгрузки в уже достигнутом целевом статусе возвращает `204`.

Места учёта для остатков — `RAW_MATERIAL_WAREHOUSE`, `PRODUCTION`, `FINISHED_GOODS_WAREHOUSE`. API возвращает партию, номенклатуру, срок годности и физический остаток `quantity` десятичной строкой. Остаток рассчитывается по движениям партии в выбранном месте: приход записывается положительным количеством, списание — отрицательным. При нулевом остатке строка отсутствует.

Доступный остаток `availableQuantity` равен физическому за вычетом активных резервов. Сервер проверяет доступное количество и списывает партию под блокировкой её строки.

Складские POST-запросы требуют заголовок `Idempotency-Key` с UUID. Тот же ключ и данные повторно возвращают `204` без новых движений. Превышение неполученного или доступного количества, а также повторная приёмка готовой партии с новым ключом возвращают `409`. Приёмка готовой продукции принимает партии с источником `PACKAGING`, которые создаёт операция завершения фасовки по FR-046.
