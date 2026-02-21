# Replying Kafka Template

Шаблон приложения с паттерном **request–reply** через Apache Kafka: один сервис (requester) отправляет запросы в топик и ожидает ответы из топика ответов, второй сервис (replier) потребляет запросы и публикует ответы.

## Основные возможности

- **Requester** — REST API для отправки сообщений; запрос уходит в Kafka, ответ приходит из топика ответов (синхронный стиль через `ReplyingKafkaTemplate`).
- **Replier** — потребитель топика запросов; обрабатывает сообщения и отправляет ответы в топик ответов.
- Поддержка **SSL** для подключения к Kafka (keystore/truststore).
- Интеграция с **Docker Compose** для локального запуска Kafka.
- Health-индикаторы: readiness (requester) и liveness (replier) с проверкой доступа к топикам и кластеру Kafka.
- **Распределённая трассировка** через Micrometer Tracing + OpenTelemetry (OTLP) с автоматической propagation через Kafka-заголовки.

## Требования

- **Java 25**
- **Maven 3.6+**
- **Docker** и **Docker Compose** — для запуска Kafka (опционально, если Kafka уже развёрнута отдельно)

## Быстрый старт

### 1. Сборка проекта

```bash
mvn clean install
```

### 2. Запуск Kafka (Docker Compose)

Из корня проекта (или с указанием пути к `docker/compose.yaml`):

```bash
docker compose -f docker/compose.yaml up -d
```

Убедитесь, что в `docker/tls/` лежат keystore и truststore для SSL (см. раздел про TLS ниже).

### 3. Запуск приложений

**Replier** (порт 8081):

```bash
cd replier && mvn spring-boot:run
```

**Requester** (порт по умолчанию 8080):

```bash
cd requester && mvn spring-boot:run
```

При использовании `spring-boot-docker-compose` Kafka поднимается автоматически при старте приложения, если указан `spring.docker.compose.file`.

### 4. Проверка работы

Отправка сообщения и получение ответа:

```bash
curl -X POST http://localhost:8080/api/message -H "Content-Type: text/plain" -d "Hello"
```

Ожидаемый ответ (пример): `from #Replier with love: Hello`

---

## Переменные окружения

В проекте конфигурация задаётся через `application.yaml`. Любое свойство можно переопределить переменной окружения в формате **SCREAMING_CASE** по полному пути свойства (например, `spring.application.name` → `SPRING_APPLICATION_NAME`). Ниже перечислены основные переменные для обоих модулей.

### Requester (модуль requester)

#### Приложение

- `SPRING_APPLICATION_NAME` — имя приложения (по умолчанию: requester)

#### Kafka-топики и наблюдение

- `KAFKA_REQUEST_TOPIC` — топик для отправки запросов (по умолчанию: in)
- `KAFKA_REPLY_TOPIC` — топик для получения ответов (по умолчанию: out)
- `KAFKA_OBSERVATION_ENABLED` — включить наблюдение (трассировку) для Kafka-продюсера и консьюмера (по умолчанию: true)

#### Kafka (Spring Kafka)

- `SPRING_KAFKA_SECURITY_PROTOCOL` — протокол безопасности при подключении к брокеру (по умолчанию: SSL)
- `SPRING_KAFKA_CONSUMER_GROUP_ID` — идентификатор группы потребителя для топика ответов (по умолчанию: случайный UUID)
- `SPRING_KAFKA_SSL_KEY_STORE_LOCATION` — путь к keystore (JKS) для клиента (по умолчанию: file:${user.dir}/docker/tls/kafka.keystore.jks)
- `SPRING_KAFKA_SSL_KEY_STORE_PASSWORD` — пароль keystore (по умолчанию: changeit)
- `SPRING_KAFKA_SSL_TRUST_STORE_LOCATION` — путь к truststore (JKS) (по умолчанию: file:${user.dir}/docker/tls/kafka.truststore.jks)
- `SPRING_KAFKA_SSL_TRUST_STORE_PASSWORD` — пароль truststore (по умолчанию: changeit)

#### Docker Compose

- `SPRING_DOCKER_COMPOSE_FILE` — путь к файлу Docker Compose для автоматического запуска инфраструктуры (по умолчанию: docker/compose.yaml)

#### Actuator / Health

- `MANAGEMENT_ENDPOINT_HEALTH_SHOW_DETAILS` — показывать детали в health (по умолчанию: always)
- Группа readiness включает: readinessState, requestTopicAccess, replyTopicAccess.

#### Трассировка (OpenTelemetry)

- `MANAGEMENT_OPENTELEMETRY_TRACING_EXPORT_OTLP_ENDPOINT` — URL эндпоинта OTLP Collector для отправки трейсов (по умолчанию: http://localhost:4318/v1/traces)
- `MANAGEMENT_TRACING_SAMPLING_PROBABILITY` — доля запросов для трассировки, от 0.0 до 1.0 (по умолчанию: 1.0)

---

### Replier (модуль replier)

#### Сервер и приложение

- `SERVER_PORT` — порт HTTP-сервера (по умолчанию: 8081)
- `SPRING_APPLICATION_NAME` — имя приложения (по умолчанию: replier)

#### Kafka-топики и наблюдение

- `KAFKA_REQUEST_TOPIC` — топик входящих запросов (по умолчанию: in)
- `KAFKA_REPLY_TOPIC` — топик для отправки ответов (по умолчанию: out)
- `KAFKA_OBSERVATION_ENABLED` — включить наблюдение (трассировку) для Kafka-продюсера и консьюмера (по умолчанию: true)

#### Kafka (Spring Kafka)

- `SPRING_KAFKA_SECURITY_PROTOCOL` — протокол безопасности (по умолчанию: SSL)
- `SPRING_KAFKA_CONSUMER_GROUP_ID` — идентификатор группы потребителя (по умолчанию: replier-group)
- `SPRING_KAFKA_SSL_KEY_STORE_LOCATION` — путь к keystore (по умолчанию: file:${user.dir}/docker/tls/kafka.keystore.jks)
- `SPRING_KAFKA_SSL_KEY_STORE_PASSWORD` — пароль keystore (по умолчанию: changeit)
- `SPRING_KAFKA_SSL_TRUST_STORE_LOCATION` — путь к truststore (по умолчанию: file:${user.dir}/docker/tls/kafka.truststore.jks)
- `SPRING_KAFKA_SSL_TRUST_STORE_PASSWORD` — пароль truststore (по умолчанию: changeit)

#### Docker Compose

- `SPRING_DOCKER_COMPOSE_FILE` — путь к файлу Docker Compose (по умолчанию: docker/compose.yaml)

#### Actuator / Health

- `MANAGEMENT_ENDPOINT_HEALTH_SHOW_DETAILS` — показывать детали в health (по умолчанию: always)
- Группа liveness включает: livenessState, kafka (проверка кластера и топика ответов).

#### Трассировка (OpenTelemetry)

- `MANAGEMENT_OPENTELEMETRY_TRACING_EXPORT_OTLP_ENDPOINT` — URL эндпоинта OTLP Collector для отправки трейсов (по умолчанию: http://localhost:4318/v1/traces)
- `MANAGEMENT_TRACING_SAMPLING_PROBABILITY` — доля запросов для трассировки, от 0.0 до 1.0 (по умолчанию: 1.0)

---

### Общие замечания по Kafka

- Адрес брокера (`spring.kafka.bootstrap-servers`) при запуске через Docker Compose может подставляться автоматически; иначе задайте переменную `SPRING_KAFKA_BOOTSTRAP_SERVERS` (например, `localhost:9092` для внешнего SSL-листенера).

---

## Структура проекта

```
replying-kafka-template/
├── pom.xml                 # Родительский POM (Spring Boot 4.0.3, Java 25)
├── docker/
│   ├── compose.yaml                # Kafka (KRaft + SSL), kcat, OTel Collector, Jaeger
│   └── otel-collector-config.yaml  # Конфигурация OpenTelemetry Collector
├── requester/             # Сервис-инициатор запросов
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/example/requester/
│       │   ├── RequesterApp.java   # Точка входа
│       │   ├── Config.java         # ReplyingKafkaTemplate, health-индикаторы топиков
│       │   └── Controller.java    # POST /api/message
│       └── resources/
│           └── application.yaml
└── replier/               # Сервис-обработчик запросов
    ├── pom.xml
    └── src/main/
        ├── java/com/example/replier/
        │   ├── ReplierApp.java     # Точка входа
        │   ├── Config.java         # Kafka AdminClient
        │   ├── Replier.java        # @KafkaListener: request-topic → reply-topic
        │   └── KafkaHealthIndicator.java
        └── resources/
            └── application.yaml
```

- **requester**: REST → отправка в `request-topic` → ожидание ответа из `reply-topic` через `ReplyingKafkaTemplate`.
- **replier**: чтение из `request-topic`, обработка, запись ответа в `reply-topic` (через `@SendTo`).

---

## API и использование

### Requester

| Метод | Путь           | Описание |
|-------|-----------------|----------|
| POST  | `/api/message`  | Тело запроса (text/plain) — текст сообщения. Сообщение отправляется в топик запросов; ответ возвращается из топика ответов и отдаётся в теле ответа. |

Пример:

```bash
curl -X POST http://localhost:8080/api/message -H "Content-Type: text/plain" -d "Hello"
```

### Replier

Внешнего HTTP API нет: сервис только потребляет топик `request-topic` (по умолчанию `in`) и публикует ответы в `reply-topic` (по умолчанию `out`).

### Health

- **Requester**: группа `readiness` — проверка доступа к топикам запросов и ответов и readiness state.
- **Replier**: группа `liveness` — проверка состояния Kafka (кластер, топик ответов, партиции).

Точки Actuator заданы в `application.yaml` (например, `management.endpoint.health.show-details: always`).

---

## Разработка и сборка

### Сборка

```bash
mvn clean install
```

### Запуск модулей

```bash
# Replier (должен быть запущен до requester)
mvn -pl replier spring-boot:run

# Requester (в другом терминале)
mvn -pl requester spring-boot:run
```

### TLS для Kafka

В `application.yaml` указаны пути к JKS-хранилищам в `docker/tls/`. Для локального окружения необходимо сгенерировать или положить в `docker/tls/` файлы, ожидаемые конфигурацией Kafka в Docker Compose (keystore/truststore), и при необходимости изменить пароли через переменные `SPRING_KAFKA_SSL_*`.

---

## Зависимости (основные)

- Spring Boot 4.0.3 (Web, Kafka, Actuator, Docker Compose)
- Apache Kafka Client (через spring-boot-starter-kafka)
- Spring Boot Micrometer Tracing OpenTelemetry (распределённая трассировка)
- OpenTelemetry OTLP Exporter (экспорт трейсов в Collector)
- Lombok, Commons Collections4, Zalando Faux Pas (requester)

---

Документация по переменным окружения приведена в формате, согласованном с правилами проекта в [AGENTS.md](AGENTS.md).
