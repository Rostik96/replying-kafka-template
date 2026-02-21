# Project Instructions

## 🚨 CRITICAL RULES - READ FIRST 🚨

### MANDATORY: Documentation Rule for Environment Variables

**EVERY TIME you add or modify ANY environment variable in application.yaml, you MUST immediately:**

1. Add the environment variable to README.md
2. Provide Russian explanation
3. Include default value
4. Group under appropriate section

**NO EXCEPTIONS. NO DELAYS. This is NOT optional.**

**Format:**
```markdown
## Environment Variables

### Section Name
- `ENV_VARIABLE_NAME` – Russian explanation (по умолчанию: default_value)
```

**Example:**
```markdown
### Конфигурация LLM модели
- `LLM_MODEL_URL` – URL сервиса LLM модели (по умолчанию: http://localhost:8081/v1/responses)
- `LLM_MODEL_TIMEOUT` – максимальное время ожидания ответа от LLM модели (по умолчанию: PT10M)
```

**Enforcement:** If you modify application.yaml WITHOUT updating README.md, you have FAILED the task.

---

## Spring Boot Configuration Pattern

### @Value Injection with Environment Variable Binding

**Core Pattern:**

Java Configuration Template:
```java
@Configuration("serviceConfig")
class Config {
    @Bean
    RestClient serviceRestClient(
            @Value("${models.service.url}") String url,
            @Value("${models.service.read-timeout}") Duration readTimeout,
            @Value("${models.service.connection-timeout}") Duration connectionTimeout) {
        return RestClient.builder()
                .baseUrl(url)
                .requestFactory(new SimpleClientHttpRequestFactory() {{
                    setConnectTimeout(connectionTimeout);
                    setReadTimeout(readTimeout);
                }})
                .build();
    }
}
```

YAML Configuration Template:
```yaml
models:
  service:
    url: ${MODELS_SERVICE_URL:http://localhost:8080}
    read-timeout: ${MODELS_SERVICE_READ_TIMEOUT:PT30S}
    connection-timeout: ${MODELS_SERVICE_CONNECTION_TIMEOUT:PT10S}
```

**Environment Variable Naming Convention:**

Rule: Environment variables must use the complete YAML property path converted to SCREAMING_CASE format.

Pattern: {FULL_YAML_PATH_IN_SCREAMING_CASE}

Conversion Rules:
1. Full Path: Use complete YAML hierarchy path
2. Case Conversion: Convert to UPPERCASE
3. Separator: Use underscore (_) instead of dots (.)
4. Hyphens: Convert hyphens (-) to underscores (_)

Examples:
- YAML Property: models.service.url → Environment Variable: MODELS_SERVICE_URL ✅
- YAML Property: models.service.read-timeout → Environment Variable: MODELS_SERVICE_READ_TIMEOUT ✅
- YAML Property: models.service.url → Environment Variable: SERVICE_URL ❌ (incomplete path)

**Benefits:**
- Perfect IDE Navigation: Click on @Value("${property}") → jumps directly to YAML
- Type Safety: Direct type injection without manual conversion
- Explicit Dependencies: All configuration visible in method signature
- Environment Override: Easy to override with environment variables
- Consistent Naming: Predictable environment variable names

**Anti-Patterns to Avoid:**

Don't Use @ConfigurationProperties (except for complex Spring Boot classes like KafkaProperties):
```java
@ConfigurationProperties("models.service")
class Config {
    private String url;
    private Duration timeout;
}
```

Don't Use Incomplete Environment Variable Names:
```yaml
models:
  service:
    url: ${SERVICE_URL:http://localhost:8080}           # ❌ Missing MODELS_ prefix
    read-timeout: ${SERVICE_READ_TIMEOUT:PT30S}        # ❌ Missing MODELS_ prefix
```

**@ConfigurationProperties Exception:**

For complex Spring Boot configuration classes (e.g., KafkaProperties) with many nested properties, @ConfigurationProperties is acceptable:

```java
@Bean(autowireCandidate = false)
@ConfigurationProperties("spring.kafka")
KafkaProperties kafkaProperties() {
    return new KafkaProperties() {{
        getProducer().setValueSerializer(JsonSerializer.class);
    }};
}
```

This binds all properties under spring.kafka.* (bootstrap-servers, ssl.*, security.*, etc.) to the KafkaProperties object.

**Bean Injection: Name-Based Disambiguation**

When several beans of the same type exist, Spring needs a hint to choose one. You can avoid `@Qualifier` by matching the **injection point name** (constructor/method parameter or field) to the **bean name**.

- **Bean name** = `@Bean` method name (e.g. `inputLogCacheTtl`).
- **Injection point name** = parameter name or field name.

If they are equal, Spring selects that bean; `@Qualifier` is not needed.

```java
@Bean
Duration inputLogCacheTtl(
        @Value("${models.embedding.read-timeout}") Duration embeddingRT,
        @Value("${models.completions.read-timeout}") Duration completionsRT,
        @Value("${models.chat-completions.read-timeout}") Duration chatCompletionsRT) {
    return Stream.of(embeddingRT, completionsRT, chatCompletionsRT)
            .max(Duration::compareTo)
            .orElseThrow()
            .plus(Duration.ofMinutes(1));
}

@Bean
Cache<UUID, InputLogData> inputLogCache(Duration inputLogCacheTtl) {
    return Caffeine.newBuilder()
            .expireAfterWrite(inputLogCacheTtl)
            .maximumSize(50_000)
            .build();
}
```

Here, `inputLogCache` has a parameter `Duration inputLogCacheTtl`. The bean from `inputLogCacheTtl()` is named `inputLogCacheTtl`. Spring injects that bean without `@Qualifier`.

**When to use:** Prefer this over `@Qualifier("beanName")` when the parameter/field name can match the bean name — less boilerplate and one fewer import.

**Implementation Workflow:**

REQUIRED STEPS - FOLLOW IN ORDER:

Step 1: Modify Java configuration (@Value or @ConfigurationProperties)
Step 2: Modify application.yaml with environment variable bindings
Step 3: IMMEDIATELY update README.md with Russian documentation
Step 4: Verify all three files are consistent

**Checklist:**
- [ ] Use @Value method parameter injection (or @ConfigurationProperties for complex classes)
- [ ] Use full YAML path for environment variable names
- [ ] Convert to SCREAMING_CASE with underscores
- [ ] Test IDE navigation between YAML and Java files
- [ ] ⚠️ MANDATORY: Document ALL environment variables in README.md with Russian explanations

## Code Style

- Use Lombok annotations for boilerplate reduction
- Prefer constructor injection over field injection
- Use @Slf4j for logging
- Follow Spring Boot naming conventions
- Use Duration for timeout configurations (PT format: PT30S, PT10M)
- Write single if and if-else clauses without {} brackets
  - **Rule:** For single-statement if blocks (with or without else), omit curly braces
  - **When to apply:** 
    - Single `if` statement: When the if branch contains exactly one statement
    - If-else clause: Only when both if and else branches contain exactly one statement
  - **Examples:**
    ```java
    // ✅ Correct - single if statement, no braces
    if (condition)
        doSomething();
    
    // ✅ Correct - single if statement with return
    if (condition)
        return value;
    
    // ✅ Correct - single statement if-else, no braces
    if (condition)
        doSomething();
    else
        doSomethingElse();
    
    // ✅ Correct - single statement if-else with return
    if (condition)
        return value;
    else
        return defaultValue;
    
    // ❌ Incorrect - don't use braces for single if statement
    if (condition) {
        doSomething();
    }
    
    // ❌ Incorrect - multiple statements require braces
    if (condition) {
        doSomething();
        doAnotherThing();
    } else {
        doSomethingElse();
    }
    
    // ❌ Incorrect - don't use braces for single statements in if-else
    if (condition) {
        doSomething();
    } else {
        doSomethingElse();
    }
    ```
- Use `var` keyword instead of explicit type declarations for local variables when the type is clear from the initialization expression (e.g., `var client = RestClient.builder().baseUrl(url).build();` instead of `RestClient client = RestClient.builder().baseUrl(url).build();`)
- Use `org.springframework.util.StringUtils.hasText(String)` instead of manual null/empty checks
  - **Rule:** Always use `StringUtils.hasText()` to check if a String is not null, not empty, and contains at least one non-whitespace character
  - **When to apply:** Whenever checking if a String has meaningful content (not null, not empty, not blank)
  - **Examples:**
    ```java
    // ✅ Correct - use hasText()
    import static org.springframework.util.StringUtils.hasText;
    
    if (hasText(xForwardedFor))
        return Mono.just(xForwardedFor.split(",")[0].trim());
    
    // ❌ Incorrect - manual null/empty check
    if (xForwardedFor != null && !xForwardedFor.isEmpty())
        return Mono.just(xForwardedFor.split(",")[0].trim());
    
    // ❌ Incorrect - only null check
    if (xForwardedFor != null)
        return Mono.just(xForwardedFor.split(",")[0].trim());
    ```
  - **Note:** `hasText()` checks for null, empty, and whitespace-only strings in one call, making code more concise and consistent
- Use `java.util.Optional` for null-safe chaining instead of nested null checks
  - **Rule:** Prefer `Optional` with method chaining (`map`, `flatMap`, `orElse`) over nested `if` statements with null checks
  - **When to apply:** 
    - When you need to safely access nested properties that might be null
    - When you have multiple chained method calls where intermediate results might be null
    - When you need to provide a default value if any step in the chain returns null
  - **Examples:**
    ```java
    // ✅ Correct - use Optional for null-safe chaining
    return Optional.ofNullable(request.getRemoteAddress())
            .map(InetSocketAddress::getAddress)
            .map(InetAddress::getHostAddress)
            .map(Mono::just)
            .orElse(Mono.just("unknown"));
    
    // ❌ Incorrect - nested null checks
    var remoteAddress = request.getRemoteAddress();
    if (remoteAddress != null && remoteAddress.getAddress() != null)
        return Mono.just(remoteAddress.getAddress().getHostAddress());
    return Mono.just("unknown");
    
    // ❌ Incorrect - multiple if statements
    if (obj != null) {
        var nested = obj.getNested();
        if (nested != null) {
            var value = nested.getValue();
            if (value != null) {
                return value;
            }
        }
    }
    return defaultValue;
    ```
  - **Note:** `Optional` makes code more functional, readable, and reduces nesting. Use it when you have a chain of nullable operations that need a default fallback value.
- Use `String.formatted()` instead of `String.format()`
  - **Rule:** Prefer the instance method `String.formatted()` over the static method `String.format()` for string formatting
  - **When to apply:** Whenever formatting strings with placeholders
  - **Examples:**
    ```java
    // ✅ Correct - use formatted()
    return "%s = %s".formatted(path, value);
    
    // ✅ Correct - use formatted() with multiple arguments
    return "%s > %s".formatted(ptr, conditionConfig.getGt().getValue());
    
    // ❌ Incorrect - use String.format()
    return String.format("%s = %s", path, value);
    
    // ❌ Incorrect - use String.format()
    return String.format("%s > %s", ptr, conditionConfig.getGt().getValue());
    ```
  - **Note:** `String.formatted()` (available since Java 15) is more concise and follows modern Java style. It's an instance method on String literals, making the code more readable.

## Architecture

- Keep business logic in service layers
- Use RestClient for HTTP communication
- Separate connection-timeout (short: 10-30s) from read-timeout (long: based on expected processing time)
- Configure Tomcat timeouts for long-running requests (connection-timeout, keep-alive-timeout)

## Package Structure - Package by Feature

**Principle:** Organize code by feature/domain, not by technical layers (controller/service/repository).

**Rules:**
1. **Feature-based packaging:** All classes related to one feature/domain belong in the same package
2. **Flat structure:** No sub-packages within a feature package (KISS principle)
3. **All classes in one package:** Entity, DTO, Repository, Service, Controller - all in the same flat package
4. **Shared configs separately:** Only common/shared configurations go to separate packages (e.g., `config`)

**Structure Pattern:**
```
src/main/java/com/example/app
├── Application.java
├── config
│   └── RedisConfig.java          # Shared configurations
└── {feature}                      # Feature package (e.g., article, user, order)
    ├── {Feature}Entity.java      # JPA Entity
    ├── {Feature}DTO.java         # Data Transfer Object
    ├── {Feature}Repository.java  # Repository interface
    ├── {Feature}Service.java     # Service class
    └── {Feature}Controller.java  # REST Controller
```

**Example:**
```
src/main/java/dev/rost/redis
├── RedisApplication.java
├── config
│   └── RedisConfig.java
└── article                        # Feature: article management
    ├── Article.java              # Entity
    ├── Comment.java              # Related Entity
    ├── ArticleInfo.java          # DTO
    ├── ArticleRepository.java    # Repository
    ├── ArticleService.java       # Service
    └── ArticleController.java    # Controller
```

**Anti-Patterns to Avoid:**

❌ **Don't organize by layers (Package by Layer):**
```
src/main/java/com/example/app
├── controller
│   └── ArticleController.java
├── service
│   └── ArticleService.java
├── repository
│   └── ArticleRepository.java
└── entity
    └── Article.java
```

❌ **Don't use sub-packages within feature:**
```
src/main/java/com/example/app/article
├── controller
│   └── ArticleController.java
├── service
│   └── ArticleService.java
├── repository
│   └── ArticleRepository.java
└── entity
    └── Article.java
```

**Benefits:**
- ✅ Easy navigation: All code for one feature in one place
- ✅ High cohesion: Related classes grouped together
- ✅ Low coupling: Features are self-contained
- ✅ Easy to isolate/remove features
- ✅ Scalable: Easy to add new features
- ✅ KISS: Minimal nesting, simple structure

**Implementation:**
- Create feature package: `com.example.app.{feature}`
- Put ALL classes (Entity, DTO, Repository, Service, Controller) directly in feature package
- NO sub-packages within feature (controller/, service/, etc.)
- Use clear naming: `{Feature}Controller`, `{Feature}Service`, etc.
- Shared configurations go to `config` package

## Documentation Helper Prompt

Use this prompt to document any bean's environment variables:

```
Document all environment variables for the bean `{BEAN_NAME}` in the project README.md with Russian explanations.

Instructions:
1. Find the bean `{BEAN_NAME}` in the codebase
2. Identify how configuration is bound:
   - If using @Value("${property}") - extract property name directly
   - If using @ConfigurationProperties("prefix") - find the target class and analyze its structure
3. For @ConfigurationProperties beans:
   - The annotation value (e.g., "spring.kafka") is the YAML prefix
   - Find the class that @ConfigurationProperties is applied to (or the return type if on @Bean method)
   - Analyze all fields in this class and all nested objects
   - Each field maps to a YAML property: prefix.field-name
   - Nested objects add another level: prefix.nested.field-name
   - Environment variable names follow: {FULL_YAML_PATH_IN_SCREAMING_CASE}
4. Check YAML files to find which properties have default values
5. Add all found environment variables to README.md with Russian explanations
6. Preserve the order of properties as they appear in the configuration class or YAML
7. DO NOT sort alphabetically

Example output:
### Конфигурация Kafka для логирования
- `LOGGING_KAFKA_ENABLED` – включить/выключить отправку логов в Kafka (по умолчанию: false)
- `LOGGING_KAFKA_BOOTSTRAP_SERVERS` – адреса серверов Kafka для отправки логов (по умолчанию: localhost:9092)
- `LOGGING_KAFKA_TOPIC` – название топика Kafka для записи логов (по умолчанию: proxy-light-logs)
```

