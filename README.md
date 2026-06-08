# Room Booking Service

Backend-сервис на Java 17 + Spring Boot 3 для бронирования аудиторий и переговорных комнат.

## Предметная область

Сервис управляет комнатами, расписанием доступности, оборудованием, пользователями, бронированиями, блокировками комнат и уведомлениями. Основной инвариант: у одной комнаты не может быть двух активных броней с пересекающимися интервалами времени.

## Что реализовано

- Все endpoint'ы находятся под `/api/v1/...`.
- CRUD для 3 агрегатов: `Room`, `Equipment`, `RoomSchedule`.
- 6 бизнес-операций:
  1. создать бронь комнаты;
  2. отменить бронь;
  3. перенести бронь;
  4. подтвердить бронь;
  5. назначить оборудование комнате;
  6. заблокировать комнату на период.
- 2 списочных endpoint'а с `page`, `size`, `sort=field,asc|desc` и совместными опциональными фильтрами:
  - `GET /api/v1/rooms`: `status`, `minCapacity`, `location`;
  - `GET /api/v1/bookings`: `status`, `roomId`, `from`, `to`.
- Безопасная сортировка через whitelist полей, чтобы пользователь не мог передать произвольное поле в `Sort`.
- Единый JSON-формат ошибок через `@RestControllerAdvice`.
- Flyway SQL-миграции PostgreSQL. Тестовые данные находятся в `V2__seed.sql` и вставляются через `INSERT ... ON CONFLICT`.
- JWT Security с ролями `USER` и `ADMIN`.
- Events + Async: события создания/отмены брони и асинхронный обработчик.
- Scheduling: задача завершения прошедших подтверждённых броней.
- Caching: кеширование чтения комнат и оборудования, инвалидация при изменении.
- Actuator: `health`, `info`, `metrics`.
- Dockerfile + docker-compose для запуска приложения и PostgreSQL.
- Тесты: unit-тесты Mockito, `@DataJpaTest` на PostgreSQL Testcontainers, интеграционные тесты API и конкурентный тест.

## Схема сущностей

```mermaid
erDiagram
    USERS ||--o{ BOOKINGS : creates
    USERS ||--o{ NOTIFICATIONS : receives
    ROOMS ||--o{ BOOKINGS : has
    ROOMS ||--o{ ROOM_SCHEDULES : has
    ROOMS ||--o{ ROOM_BLOCKS : has
    ROOMS ||--o{ ROOM_EQUIPMENT : contains
    EQUIPMENT ||--o{ ROOM_EQUIPMENT : assigned
    BOOKINGS ||--o{ NOTIFICATIONS : produces

    USERS {
        bigint id PK
        string email UK
        string password
        string role
    }
    ROOMS {
        bigint id PK
        string name UK
        int capacity
        string location
        string status
        bigint version
    }
    BOOKINGS {
        bigint id PK
        bigint room_id FK
        bigint user_id FK
        timestamp start_time
        timestamp end_time
        string status
        bigint version
    }
    ROOM_BLOCKS {
        bigint id PK
        bigint room_id FK
        timestamp start_time
        timestamp end_time
        string reason
    }
    EQUIPMENT {
        bigint id PK
        string name UK
    }
    ROOM_EQUIPMENT {
        bigint id PK
        bigint room_id FK
        bigint equipment_id FK
        int quantity
    }
    ROOM_SCHEDULES {
        bigint id PK
        bigint room_id FK
        string day_of_week
        time available_from
        time available_to
    }
    NOTIFICATIONS {
        bigint id PK
        bigint user_id FK
        bigint booking_id FK
        string type
        boolean sent
    }
```

## Локальный запуск

Нужен PostgreSQL с базой `room_booking`, пользователем `room_user` и паролем `room_password`.

```bash
mvn spring-boot:run
```

Swagger UI:

```text
http://localhost:8080/swagger-ui.html
```

Actuator:

```text
http://localhost:8080/actuator/health
http://localhost:8080/actuator/info
```

## Запуск через Docker

```bash
docker compose up --build
```

`docker-compose.yml` поднимает PostgreSQL, ждёт healthcheck базы и затем запускает приложение. Flyway-миграции применяются при старте приложения.

## Тестовые пользователи

Пароль для обоих пользователей: `password`.

```text
admin@example.com / password / ADMIN
user@example.com  / password / USER
```

В seed-миграции пароль задан как `{noop}password`, чтобы учебный проект и интеграционные тесты были полностью воспроизводимы без Java-инициализации данных. В боевом проекте пароль нужно хранить только в BCrypt/Argon2-хэше.

## Получение JWT

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@example.com","password":"password"}'
```

Дальше токен передаётся так:

```text
Authorization: Bearer <token>
```

## Curl-примеры

### CRUD 1: создать комнату

```bash
curl -X POST http://localhost:8080/api/v1/rooms \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"name":"D-404","description":"Room for seminars","capacity":20,"location":"Building D","status":"AVAILABLE"}'
```

### CRUD 2: обновить оборудование

```bash
curl -X PUT http://localhost:8080/api/v1/equipment/1 \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"name":"Projector","description":"4K projector"}'
```

### CRUD 3: создать расписание комнаты

```bash
curl -X POST http://localhost:8080/api/v1/room-schedules \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"roomId":1,"dayOfWeek":"WEDNESDAY","availableFrom":"08:00:00","availableTo":"20:00:00"}'
```

### Список комнат с фильтрами и безопасной сортировкой

```bash
curl "http://localhost:8080/api/v1/rooms?status=AVAILABLE&minCapacity=5&location=Building&page=0&size=10&sort=capacity,desc" \
  -H "Authorization: Bearer <token>"
```

### Список бронирований с фильтрами

```bash
curl "http://localhost:8080/api/v1/bookings?status=PENDING&roomId=1&from=2026-06-10T00:00:00&to=2026-06-30T23:59:59&page=0&size=10&sort=startTime,asc" \
  -H "Authorization: Bearer <token>"
```

### Бизнес-операция 1: создать бронь

```bash
curl -X POST http://localhost:8080/api/v1/bookings \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"roomId":1,"userId":2,"startTime":"2026-06-15T10:00:00","endTime":"2026-06-15T11:00:00","comment":"Seminar"}'
```

### Бизнес-операция 2: отменить бронь

```bash
curl -X POST http://localhost:8080/api/v1/bookings/1/cancel \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"reason":"Plans changed"}'
```

### Бизнес-операция 3: перенести бронь

```bash
curl -X POST http://localhost:8080/api/v1/bookings/1/reschedule \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"startTime":"2026-06-15T12:00:00","endTime":"2026-06-15T13:00:00"}'
```

### Бизнес-операция 4: подтвердить бронь

```bash
curl -X POST http://localhost:8080/api/v1/bookings/1/confirm \
  -H "Authorization: Bearer <admin-token>"
```

### Бизнес-операция 5: назначить оборудование комнате

```bash
curl -X POST http://localhost:8080/api/v1/bookings/assign-equipment \
  -H "Authorization: Bearer <admin-token>" \
  -H "Content-Type: application/json" \
  -d '{"roomId":1,"equipmentId":1,"quantity":1}'
```

### Бизнес-операция 6: заблокировать комнату

```bash
curl -X POST http://localhost:8080/api/v1/bookings/block-room \
  -H "Authorization: Bearer <admin-token>" \
  -H "Content-Type: application/json" \
  -d '{"roomId":1,"startTime":"2026-06-20T10:00:00","endTime":"2026-06-20T12:00:00","reason":"Repair"}'
```

## Архитектурные решения

### Конкурентный сценарий

Выбран `PESSIMISTIC_WRITE` lock на строке комнаты. При создании и переносе брони сервис сначала вызывает `RoomRepository.lockById(...)`, затем внутри той же транзакции проверяет пересечение активных броней и блокировок. Если два запроса одновременно бронируют одну комнату на один интервал, один запрос фиксирует бронь, второй после освобождения lock повторно проверяет пересечение и получает `409 Conflict`.

Альтернативы:

- `@Version` optimistic locking: проще для обновления одной записи, но хуже отражает инвариант пересечения интервалов.
- Уникальный индекс БД: для интервалов времени в PostgreSQL можно сделать exclusion constraint, но для учебного проекта пессимистическая блокировка проще и прозрачнее.

### Инфраструктурные пункты

1. **Security** — JWT, роли `USER`/`ADMIN`, закрыты все endpoint'ы кроме login, Swagger и Actuator health/info.
2. **Events** — публикация `BookingCreatedEvent` и `BookingCancelledEvent`.
3. **Async** — обработчик события создания брони работает через `@Async`.
4. **Scheduling** — `BookingCompletionScheduler` переводит прошедшие подтверждённые брони в `COMPLETED`.
5. **Caching** — чтение комнат и оборудования кешируется, create/update/delete инвалидируют кеш.
6. **Actuator** — доступны health/info/metrics.

### Транзакции и multi-table сценарии

- `createBooking`: в одной транзакции создаёт запись в `bookings` и `notifications`.
- `cancelBooking`: меняет статус в `bookings` и создаёт запись в `notifications`.
- `rescheduleBooking`, `confirmBooking`, `assignEquipment`, `blockRoom`, CRUD-сервисы также размечены `@Transactional` там, где меняют данные.

## Тестирование

Запуск:

```bash
mvn clean test
```

Что проверяется:

- `BookingServiceTest`: unit-тесты JUnit 5 + Mockito. Проверяют успешное создание брони, сохранение уведомления, публикацию события и конфликт при пересечении.
- `RoomRepositoryTest`: `@DataJpaTest` + PostgreSQL Testcontainers. Проверяет сложный запрос фильтрации комнат по статусу, вместимости и локации.
- `BookingApiIntegrationTest`: `@SpringBootTest` + Testcontainers + реальные HTTP-запросы. Проверяет позитивный API-сценарий, негативный `400` и конкурентный API-сценарий `201 + 409`.
- `BookingConcurrencyIT`: сервисный конкурентный сценарий с `CountDownLatch`; дополнительно проверяет, что в БД осталась только одна активная бронь.

