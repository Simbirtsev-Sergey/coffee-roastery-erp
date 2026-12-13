## API

| Запрос | Кому доступен | Что делает |
|---|---|---|
| `POST /api/auth/login` | всем | логин и пароль → токен и данные пользователя |
| `GET /api/auth/me` | вошедшим | «кто я и какая у меня роль», фронт вызывает при загрузке |
| `POST /api/auth/refresh` | по cookie | новый access-токен |
| `POST /api/auth/logout` | вошедшим | выход |
| `GET /api/users` | ADMIN | список пользователей с пагинацией |
| `POST /api/users` | ADMIN | создать пользователя (вместо нынешнего `/register`) |
| `PUT /api/users/{id}` | ADMIN | изменить ФИО, email, роль |
| `PATCH /api/users/{id}/status` | ADMIN | заблокировать или разблокировать |
| `POST /api/users/{id}/password-reset` | ADMIN | задать новый пароль |
| `PUT /api/users/me/password` | вошедшим | сменить свой пароль |
| `POST /api/auth/register` | — | удаляется |
| `ADMIN_PASSWORD=serg05` | — | это служебная информация |
