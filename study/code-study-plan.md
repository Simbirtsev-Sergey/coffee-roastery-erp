# Как научиться быстро ориентироваться в коде Coffee ERP за два дня

**Цель.** На вопрос «Где это реализовано?» за 15–20 секунд назвать файл и метод, объяснить, что там проверяется или рассчитывается, и открыть нужный участок в IDEA. План рассчитан примерно на 4,5 часа в день и привязан к ветке `creature-director-requirements`.

## Как разбирать каждую функцию

1. **Начни с действия.** Найди название кнопки или сообщение об ошибке через `Ctrl+Shift+F` в IntelliJ IDEA. Если знаешь HTTP-запрос, ищи его суффикс, например `/me/password`. В контроллере полный путь часто складывается из `@RequestMapping` над классом и аннотации над методом.
2. **Проследи вызов.** Обычно путь идёт от страницы в `frontend/src/pages` через `frontend/src/api` к контроллеру. У контроллера посмотри DTO с правилами валидации, у сервиса — бизнес-правило, у хранилища — SQL. В IDEA переходи к объявлению через `Ctrl+B`. Если открылся интерфейс, переходи к реализации через `Ctrl+Alt+B`.
3. **Запиши короткий ответ.** Подойдёт формат «правило → файл и метод → следующий вызов или таблица». Закрой файл и произнеси ответ вслух. Проверь, что можешь найти его снова по одному поисковому слову.

Если знаешь только действие в интерфейсе, открой вкладку **Network** в инструментах разработчика браузера и посмотри HTTP-метод и путь запроса на учебных данных. Для быстрого поиска из корня проекта пригодится такой запрос.

```bash
rg -n 'me/password|ChangePasswordRequest|handleValidation' frontend/src backend/src/main/java
```

## День 1. Каркас приложения, доступ и закупки

| Время | Тема | Упражнение и результат |
| --- | --- | --- |
| 25 мин | Маршруты и слои | Открой `/users`, `/production` и `/reports` в [App.tsx](../frontend/src/App.tsx). Найди ограничения маршрутов в [RequireRole.tsx](../frontend/src/auth/RequireRole.tsx) и правила API в [SecurityConfig.java](../backend/src/main/java/leti/coffeeroasteryerp/config/SecurityConfig.java). Назови, где искать пункт меню и где сервер проверяет роль. |
| 55 мин | Смена пароля и валидация | Пройди цепочку из примера ниже. Найди проверки длины, совпадения двух новых вводов, правильности текущего пароля и запрета повторно использовать его. В учебной среде проверь, где останавливается слишком короткий ввод и где обрабатывается неверный текущий пароль. |
| 55 мин | Вход, JWT и пользователи | Проследи вход и обновление сессии от [AuthController](../backend/src/main/java/leti/coffeeroasteryerp/controller/AuthController.java) до [AuthService](../backend/src/main/java/leti/coffeeroasteryerp/service/AuthService.java). Найди, кто добавляет `pwd_change`, кто выдаёт роль из токена и кто запрещает отключить последнего администратора с доступом. Объясни, как `UserDbStorage`, `BaseStorage` и `UserRowMappers` вместе читают пользователя. |
| 45 мин | Справочники и цены | В [CatalogsPage.tsx](../frontend/src/pages/CatalogsPage.tsx) посмотри, какие карточки видит каждая роль. Найди серверные операции контрагентов, номенклатуры, степеней обжарки, спецификаций и цен. Для одной операции проследи путь от формы до SQL. |
| 55 мин | Заказ поставщику и приёмка | Проследи «создать заказ → отправить → принять часть поставки». Назови, где фиксируется цена, где считается неполученное количество и где выбирается статус после приёмки. Найди обработку повторной отправки с тем же `Idempotency-Key`. |
| 25 мин | Повторение без подсказок | Ответь на вопросы 1–8 в конце. На поиск давай себе до 20 секунд. Запиши по одной поисковой фразе для каждого вопроса, на котором задержался. |

### Образец ответа про пароль

> Длина нового пароля проверяется на бэкенде в `ChangePasswordRequest.newPassword` через `@Size(min = 8, max = 32)`. Валидацию тела включает `@Valid` в `UserController.changePassword()` на `PUT /api/users/me/password`. Текущий пароль проверяет `UserService.changePassword()` через `PasswordEncoder.matches()`.

| Что спрашивают | Где показать |
| --- | --- |
| Где форма проверяет длину и повтор пароля? | [ChangePasswordPage.tsx](../frontend/src/pages/ChangePasswordPage.tsx), поля `newPassword` и `confirm`. Вызов API находится в [api/auth.ts](../frontend/src/api/auth.ts), метод `changePassword()`. |
| Где сервер проверяет длину и возвращает ошибку? | [ChangePasswordRequest](../backend/src/main/java/leti/coffeeroasteryerp/dto/user/ChangePasswordRequest.java), поле `newPassword` с `@NotBlank` и `@Size`. [UserController](../backend/src/main/java/leti/coffeeroasteryerp/controller/UserController.java) включает проверку через `@Valid`, а [ErrorHandler](../backend/src/main/java/leti/coffeeroasteryerp/exception/ErrorHandler.java), метод `handleValidation()`, формирует ответ 400 при ошибке валидации DTO. |
| Где проверяется текущий пароль и сохраняется новый? | [UserService](../backend/src/main/java/leti/coffeeroasteryerp/service/UserService.java), метод `changePassword()`. Он проверяет текущий пароль и отличие нового, хеширует новый пароль и вызывает `updatePassword()` в [UserDbStorage](../backend/src/main/java/leti/coffeeroasteryerp/storage/user/UserDbStorage.java). В таблице `users` хранится `password_hash`. |

### Карта кода на первый день

| Вопрос | Откуда начать |
| --- | --- |
| Где появляются пункты бокового меню? | [AppLayout.tsx](../frontend/src/layout/AppLayout.tsx) → `NAV_ITEMS`. |
| Где проверяются логин, пароль и активность учётной записи? | [AuthService](../backend/src/main/java/leti/coffeeroasteryerp/service/AuthService.java) → `login()`. Поиск по логину выполняет `UserDbStorage.findByLogin()`. |
| Где проверяются JWT и роль пользователя? | [JwtConfig](../backend/src/main/java/leti/coffeeroasteryerp/config/JwtConfig.java) → `jwtDecoder()` и проверка `matchesActiveAccess()`. [SecurityConfig](../backend/src/main/java/leti/coffeeroasteryerp/config/SecurityConfig.java) → `securityFilterChain()` и `jwtAuthenticationConverter()`. Переход на форму смены временного пароля на фронте ищи в [RequireAuth.tsx](../frontend/src/auth/RequireAuth.tsx). |
| Где создаётся или сбрасывается временный пароль? | [UserService](../backend/src/main/java/leti/coffeeroasteryerp/service/UserService.java) → `registerUsers()`, `resetPassword()`, `notifyUser()`. Генерация в [TemporaryPasswordGenerator](../backend/src/main/java/leti/coffeeroasteryerp/service/TemporaryPasswordGenerator.java), отправка в [SmtpTemporaryPasswordNotifier](../backend/src/main/java/leti/coffeeroasteryerp/service/SmtpTemporaryPasswordNotifier.java). |
| Где защита последнего администратора? | [UserService](../backend/src/main/java/leti/coffeeroasteryerp/service/UserService.java) → `ensureAdminAccessRetained()`. Условие поиска другого администратора и блокировку операций смотри в [UserDbStorage](../backend/src/main/java/leti/coffeeroasteryerp/storage/user/UserDbStorage.java). |
| Как строка из PostgreSQL становится пользователем или ответом API? | [UserDbStorage](../backend/src/main/java/leti/coffeeroasteryerp/storage/user/UserDbStorage.java) передаёт маппер в [BaseStorage](../backend/src/main/java/leti/coffeeroasteryerp/storage/BaseStorage.java). [UserRowMappers](../backend/src/main/java/leti/coffeeroasteryerp/dal/mappers/UserRowMappers.java) выполняет `ResultSet → User`, а [UserMapper](../backend/src/main/java/leti/coffeeroasteryerp/mappers/UserMapper.java) преобразует `User → UserDto`. |
| Где меняются контрагенты и номенклатура? | [CatalogController](../backend/src/main/java/leti/coffeeroasteryerp/controller/CatalogController.java) → [CatalogService](../backend/src/main/java/leti/coffeeroasteryerp/service/CatalogService.java) → [CatalogDbStorage](../backend/src/main/java/leti/coffeeroasteryerp/storage/CatalogDbStorage.java). |
| Где редактируют степени, спецификации и цены? | [RoastDegreeController](../backend/src/main/java/leti/coffeeroasteryerp/controller/RoastDegreeController.java) и [PackagingSpecificationController](../backend/src/main/java/leti/coffeeroasteryerp/controller/PackagingSpecificationController.java) делегируют своим сервисам. Для цен открой `savePurchasePrice()` и `saveSalesPrice()` в [CatalogController](../backend/src/main/java/leti/coffeeroasteryerp/controller/CatalogController.java). |
| Где заказу поставщику назначается цена? | Представление `purchase_order_line_prices` в [schema.sql](../backend/src/main/resources/schema.sql) подбирает действующую цену. [PurchaseOrderService](../backend/src/main/java/leti/coffeeroasteryerp/service/PurchaseOrderService.java).sendOrder() вызывает `fixPrices()` в [PurchaseOrderStorage](../backend/src/main/java/leti/coffeeroasteryerp/storage/PurchaseOrderStorage.java). Там же ищи `remaining_quantity`. |
| Где проводится частичная приёмка и проверяется повтор запроса? | [WarehouseService](../backend/src/main/java/leti/coffeeroasteryerp/service/WarehouseService.java) → `receivePurchase()` и проверка `fullyReceived`. [WarehouseStockController](../backend/src/main/java/leti/coffeeroasteryerp/controller/WarehouseStockController.java) читает `Idempotency-Key`, [WarehouseOperationStorage](../backend/src/main/java/leti/coffeeroasteryerp/storage/WarehouseOperationStorage.java).startOperation() проверяет ключ и данные запроса. |

## День 2. Производство, продажи и отчёты

| Время | Тема | Упражнение и результат |
| --- | --- | --- |
| 60 мин | От склада сырья до готовой продукции | Проследи передачу партии в производство, создание и завершение обжарки. Для фасовки найди место, где копируются нормы из спецификации, и место, где списываются материалы. Закончи приёмкой всей партии на склад готовой продукции. |
| 50 мин | Продажа и FEFO | Открой продажу от кнопки «Подтвердить» до сервиса и SQL. Найди подбор цены до подтверждения, фиксацию цены, порядок выбора партий, снятие резерва при отмене и проверку срока годности при отгрузке. |
| 45 мин | Отчёты руководителя | Сопоставь четыре вкладки с методами API. Для продаж и закупок найди дату проведения и источник цены. Для остатков и обжарки объясни, какие строки входят в отчёт и из какого запроса их берут. |
| 35 мин | Проверка на одном сценарии | Возьми учебный пример и проговори маршрут целиком: отправили заказ на 20 кг → приняли 12 кг → передали сырьё → обжарили → расфасовали → приняли готовую партию → отгрузили. На каждом шаге назови метод, изменение статуса или запись движения. |
| 55 мин | Репетиция защиты | Ответь на все вопросы ниже в случайном порядке. Сначала назови точку в коде вслух, затем открой её за 20 секунд. Для сложного вопроса добавь, в каком слое лежит правило и что произойдёт при ошибке. |
| 25 мин | Повтор слабых мест | Повтори вопросы с ошибками через 10–15 минут. В конце проверь, что можешь уверенно разобрать два сценария целиком — смену пароля и подтверждение продажи. |

### Карта кода на второй день

| Вопрос | Откуда начать |
| --- | --- |
| Где сырьё перемещается в производство? | [WarehouseService](../backend/src/main/java/leti/coffeeroasteryerp/service/WarehouseService.java) → `transferToProduction()`, затем `move()` и записи в `stock_movements`. |
| Где создаётся задание на обжарку и рассчитывается ужарка? | [ProductionService](../backend/src/main/java/leti/coffeeroasteryerp/service/ProductionService.java) → `createRoastingTask()`, `updateActualMass()`, `completeRoastingTask()`. Плановую массу и процент фактической ужарки вычисляет запрос `findRoastingTasks()` в [ProductionDbStorage](../backend/src/main/java/leti/coffeeroasteryerp/storage/production/ProductionDbStorage.java). |
| Где сохраняется спецификация для конкретного задания на фасовку? | [ProductionDbStorage](../backend/src/main/java/leti/coffeeroasteryerp/storage/production/ProductionDbStorage.java) → `createPackagingTask()` копирует нормы в `packaging_task_requirements`. `findPackagingRequirements()` считает плановый расход. |
| Где списываются материалы и принимается готовая партия? | [ProductionService](../backend/src/main/java/leti/coffeeroasteryerp/service/ProductionService.java) → `completePackagingTask()` проверяет партии и расход, регистрирует выпуск. [WarehouseService](../backend/src/main/java/leti/coffeeroasteryerp/service/WarehouseService.java).receiveFinishedGoods() перемещает всю партию на склад готовой продукции. |
| Где выбирается индивидуальная или базовая цена продажи? | Представление `sales_order_line_prices` в [schema.sql](../backend/src/main/resources/schema.sql). После подтверждения используется `fixed_unit_price`, который записывает `SalesOrderStorage.fixPrices()`. |
| Где реализован FEFO, то есть выбор партии с ближайшим сроком годности? | [SalesOrderService](../backend/src/main/java/leti/coffeeroasteryerp/service/SalesOrderService.java) → `confirm()` сортирует подходящие партии по сроку годности, `reserveLine()` распределяет резерв. Подходящие партии и блокировки смотри в [SalesStockStorage](../backend/src/main/java/leti/coffeeroasteryerp/storage/SalesStockStorage.java).lockEligibleLots(). |
| Где отменяется резерв и почему может не пройти отгрузка? | [SalesOrderService](../backend/src/main/java/leti/coffeeroasteryerp/service/SalesOrderService.java) → `cancel()` освобождает резерв, `ship()` повторно проверяет срок годности и проводит списание. Движения записывает `SalesStockStorage.writeShipmentMovement()`. |
| Где считаются физический остаток и доступное количество? | В [schema.sql](../backend/src/main/resources/schema.sql) представление `stock_balances` суммирует движения, а `active_stock_reservations` суммирует активный резерв. [StockBalanceStorage](../backend/src/main/java/leti/coffeeroasteryerp/storage/StockBalanceStorage.java).findBalances() вычисляет доступное количество вычитанием резерва. |
| Где выбираются строки отчётов и считается общий итог? | [ReportController](../backend/src/main/java/leti/coffeeroasteryerp/controller/ReportController.java) → [ReportService](../backend/src/main/java/leti/coffeeroasteryerp/service/ReportService.java) → [ReportDbStorage](../backend/src/main/java/leti/coffeeroasteryerp/storage/report/ReportDbStorage.java). Методы `findSales()` и `findPurchases()` отбирают позиции по дате отгрузки или приёмки, `withTotal()` в сервисе суммирует стоимость строк. `findStock()` читает физические остатки. Отчёт по обжарке использует `ProductionDbStorage.findCompletedRoastingTasks()`. |

**Сверка с ТЗ.** Для ответа о текущем коде начни с реализации, затем сравни её с [функциональными требованиями](../docs/func-requirements.md). Например, в ТЗ указан вход по рабочему email, а `AuthService.login()` в этой ветке ищет пользователя по полю `login`. Если на защите спросят про срок действия временного пароля, отдельно проверь код выдачи пароля и входа. Срок действия access- или refresh-токена относится к сессии.

## Самопроверка в конце двух дней

1. Где сервер проверяет, что новый пароль содержит 8–32 символа?
2. Где проверяется совпадение нового пароля и повторного ввода, а где — правильность старого?
3. Почему запрос с ошибкой валидации возвращает 400 и где формируется сообщение?
4. Где проверяется, что пользователь не заблокирован, и кто запрещает ему доступ при обязательной смене пароля?
5. Где защищён последний действующий администратор?
6. Кто создаёт `User` из строки результата, а кто формирует `UserDto`?
7. Когда и где фиксируется закупочная цена?
8. Где вычисляется неполученное количество и как предотвращается двойная приёмка?
9. Где коэффициент нормативной ужарки фиксируется и где рассчитывается фактический?
10. Где задание на фасовку получает копию спецификации?
11. Где рассчитывается физический остаток партии и чем он отличается от доступного?
12. Где выбираются партии по FEFO и где проверяется их годность при отгрузке?
13. Как найти SQL отчёта о закупках и убедиться, что он использует дату приёмки?
14. Где в отчёте по обжарке отсеиваются незавершённые задания?
15. Где закрыт доступ к API отчётов для остальных ролей?

**Критерий готовности.** Ответь правильно хотя бы на 12 из 15 вопросов и открой нужный файл за 20 секунд для каждого правильного ответа. Смена пароля, права доступа и FEFO должны входить в число уверенных ответов.
