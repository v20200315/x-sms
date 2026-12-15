# x-sms

Short Message Service API. A Spring Boot resource server that validates Keycloak JWT access tokens and exposes a small REST surface for the SMS application.

## Stack

- Java 21
- Spring Boot 4.0.9
- Spring Security with OAuth2 Resource Server (JWT)
- MyBatis-Plus
- MySQL
- Maven Wrapper

## Requirements

- JDK 21
- Maven 3.9+ (or the included Maven Wrapper)
- MySQL with a database named `x_sms`
- A Keycloak realm that issues JWTs for this API (default issuer below)

## Configuration

The active profile defaults to `dev` in `src/main/resources/application.yaml`.

| Profile | File | Port |
| --- | --- | --- |
| `dev` | `application-dev.yaml` | 5052 |
| `test` | `application-test.yaml` | 5052 |
| `prod` | `application-prod.yaml` | 5052 |

Datasource URL, username, and password live in the profile files. The default database is `x_sms` on `localhost:3306`.

JWT validation uses these settings:

| Setting | Default |
| --- | --- |
| `KEYCLOAK_ISSUER_URI` | `http://localhost:8080/realms/x-company` |
| Audience | `x-sms-frontend` |

CORS allows `http://localhost:5175` with `Authorization`, `Content-Type`, and `Accept`.

Override the issuer when Keycloak is not on localhost:

```bash
export KEYCLOAK_ISSUER_URI=http://localhost:8080/realms/x-company
```

## Run

```bash
./mvnw spring-boot:run
```

On Windows:

```bat
mvnw.cmd spring-boot:run
```

Choose another profile:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=prod
```

Package a runnable jar:

```bash
./mvnw clean package
java -jar target/x-sms-1.0.0-SNAPSHOT.jar
```

## API

| Method | Path | Auth | Description |
| --- | --- | --- | --- |
| `GET` | `/` | public | Health-style status payload |
| `GET` | `/api/v1/users/me` | Bearer JWT | Current user from the access token (`sub`, `preferred_username`, `email`, issuer) |

Example:

```bash
curl -s http://localhost:5052/

curl -s http://localhost:5052/api/v1/users/me \
  -H "Authorization: Bearer $ACCESS_TOKEN"
```

`/api/**` requires a valid JWT. Other paths are public. The API is stateless and does not use cookie sessions.

## Test

```bash
./mvnw test
```
