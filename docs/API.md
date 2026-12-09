## API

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
| `POST /api/catalogs/items` | ADMIN | добавить позицию через `name`, `category` и `unit` |
| `GET /api/catalogs/purchase-prices` | ADMIN | получить справочник закупочных цен |
| `PUT /api/catalogs/purchase-prices` | ADMIN | сохранить цену по `supplierId`, `itemId`, `validFrom` и `unitPrice` |
| `GET /api/procurement/order-options` | PROCUREMENT_MANAGER | получить поставщиков, зелёный кофе и упаковочные материалы |
| `POST /api/procurement/orders` | PROCUREMENT_MANAGER | создать заказ через `supplierId`, `plannedDeliveryDate` и `lines` с полями `itemId`, `quantity` |
| `GET /api/procurement/orders?page=1` | PROCUREMENT_MANAGER | получить список заказов по 20 записей на страницу |
| `GET /api/procurement/orders/{id}` | PROCUREMENT_MANAGER | получить заказ и его позиции |
| `PUT /api/procurement/orders/{id}` | PROCUREMENT_MANAGER | изменить поставщика, плановую дату и позиции заказа со статусом `CREATED` |
| `POST /api/procurement/orders/{id}/send` | PROCUREMENT_MANAGER | зафиксировать цены позиций и перевести заказ в `SENT` |

При блокировке, снятии роли или удалении последнего активного администратора с постоянным паролем сервер возвращает `409 Conflict`. Удалить учётную запись первого администратора, заданную `ADMIN_LOGIN`, может её владелец, если в системе останется другой администратор с доступом.

Дата поставки передаётся строкой `YYYY-MM-DD`, количество — десятичной строкой. Создание заказа возвращает `201 Created` с идентификатором, статусом `CREATED` и плановой датой поставки.

При изменении заказа передаётся такое же тело запроса, как при создании. Сервер возвращает `204 No Content` при успехе, `404 Not Found` для отсутствующего заказа и `409 Conflict`, если статус заказа уже изменился.

Для заказа в статусе `CREATED` применяется последняя цена по поставщику и позиции с `validFrom` не позднее даты создания заказа по московскому времени. При отсутствии цены `unitPrice` и `amount` соответствующей позиции равны `null`, как и `totalAmount` заказа. Цены, суммы и количества передаются десятичными строками.

Отправка заказа возвращает `204 No Content` при успехе и `409 Conflict`, если заказ в другом статусе, отсутствует дата, позиции или цены. Повторный запрос для `SENT` возвращает `204` с сохранением уже зафиксированных цен. Поля `receivedQuantity` и `remainingQuantity` по каждой позиции учитывают только приёмки в статусе `POSTED`.
