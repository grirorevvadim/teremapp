# Teremapp

REST API для управления домами, квартирами, подключёнными услугами и временным доступом жильцов.

## Возможности

- Аутентификация пользователей с помощью JWT.
- Просмотр подключений дома и квартиры.
- Управление подключениями с проверкой прав пользователя.
- Выдача жильцам временного доступа к квартире.
- Получение списка поставщиков услуг.
- Публикация событий об изменении подключений в RabbitMQ после фиксации транзакции.

## Технологии

- Java 25
- Spring Boot 4.2
- Spring Web MVC, Spring Security, Spring Data JDBC
- PostgreSQL 15 и Flyway
- RabbitMQ
- Gradle

## Требования

- JDK 25
- Docker и Docker Compose

## Запуск локально

1. Запустите PostgreSQL и RabbitMQ:

   ```powershell
   docker compose -f src/main/resources/docker/docker-compose.yml up -d
   ```

   Compose-файл создаёт базу `devdb` с пользователем `usr` и паролем `pwd`. Приложение использует эти значения и подключения к сервисам на `localhost`.

2. Запустите приложение с демо-профилем:

   ```powershell
   .\gradlew.bat bootRun --args="--spring.profiles.active=demo"
   ```

   Демо-профиль включает JWT-конфигурацию и загружает демонстрационные данные через Flyway.

3. Откройте Swagger UI:

   [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)

### Демо-пользователи

Все демонстрационные пользователи используют пароль `demo123`:

| Email | Роль |
| --- | --- |
| `manager@demo.com` | `MANAGER` |
| `owner1@demo.com` | `USER` |
| `owner2@demo.com` | `USER` |
| `tenant@demo.com` | `USER` |

Эти учётные данные и JWT-секрет предназначены только для локальной демонстрации. Не используйте их в production.

## Аутентификация API

Получите токен запросом:

```http
POST /login
Content-Type: application/json
```

```json
{
  "email": "manager@demo.com",
  "password": "demo123"
}
```

Ответ содержит JWT:

```json
{
  "token": "<jwt>"
}
```

Передавайте токен в заголовке каждого защищённого запроса:

```http
Authorization: Bearer <jwt>
```

В токене находятся ID пользователя (`sub`), время выпуска и срок действия. Для демо-профиля срок действия составляет один час. Сервер проверяет подпись и срок действия токена; серверные сессии не используются. Токен подписан, но не зашифрован.

## API

Все перечисленные ниже маршруты требуют JWT, кроме `POST /login` и документации Swagger.

| Метод | Маршрут | Назначение |
| --- | --- | --- |
| `POST` | `/login` | Войти и получить JWT |
| `GET` | `/providers` | Получить список поставщиков |
| `GET` | `/houses/{houseId}/connections` | Получить подключения дома |
| `POST` | `/houses/{houseId}/connections` | Добавить подключение к дому |
| `GET` | `/apartments/{apartmentId}/connections` | Получить подключения квартиры и дома |
| `POST` | `/apartments/{apartmentId}/connections` | Добавить подключение к квартире |
| `PUT` | `/connections/{connectionId}` | Изменить подключение |
| `DELETE` | `/connections/{connectionId}` | Удалить подключение |
| `GET` | `/apartments/{apartmentId}/tenants` | Получить список пользователей с доступом |
| `POST` | `/apartments/{apartmentId}/tenants` | Выдать пользователю временный доступ |
| `DELETE` | `/apartments/{apartmentId}/tenants/{tenantId}` | Отозвать доступ пользователя |

Пример тела запроса для создания подключения:

```json
{
  "serviceName": "Интернет",
  "providerId": 3
}
```

Пример выдачи доступа на 30 дней:

```json
{
  "email": "tenant@demo.com",
  "days": 30
}
```

Доступ выдаётся существующему пользователю. Допустимый срок — от 30 до 365 дней.

## Миграции и демонстрационные данные

- `src/main/resources/db/migration` — схема базы данных.
- `src/main/resources/db/demo` — тестовые данные, загружаемые только с профилем `demo`.

## Тесты

Запустите тесты:

```powershell
.\gradlew.bat test
```

Интеграционные тесты используют Testcontainers, поэтому для них должен быть запущен Docker.
