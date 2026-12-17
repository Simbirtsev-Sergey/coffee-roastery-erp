# Резервное копирование и восстановление БД

Команды выполняйте на сервере из каталога с `compose.yaml`. Здесь `db` — сервис PostgreSQL, `coffee_erp` — имя базы. Подставьте свои значения, если они отличаются.

## Создать копию

```bash
umask 077
sudo docker compose exec -T db pg_dump -U postgres -d coffee_erp -Fc > coffee_erp.dump
test -s coffee_erp.dump
```

Храните файл копии вне каталога развёртывания.

## Восстановить

Восстановление заменит текущие данные. Сначала остановите приложение и сохраните отдельную копию текущей базы.

```bash
sudo docker compose stop web backend
sudo docker compose exec -T db pg_dump -U postgres -d coffee_erp -Fc > before_restore.dump
test -s before_restore.dump
sudo docker compose exec -T db pg_restore -U postgres -d coffee_erp --clean --if-exists --no-owner --no-acl < coffee_erp.dump
sudo docker compose up -d backend web
```

После запуска проверьте вход в приложение и данные. Если `pg_restore` сообщил об ошибках, проверьте их до запуска приложения.
