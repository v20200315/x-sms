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

### Verification-code HMAC secret

Startup requires `x-sms.security.verification-code.secret`, which reads `SMS_VERIFICATION_HMAC_SECRET`
from the environment. The value must be non-blank and at least 32 UTF-8 bytes.

For local development, set a randomly generated secret before starting the application:

```bash
export SMS_VERIFICATION_HMAC_SECRET="$(openssl rand -base64 32)"
```

In production, generate a separate random secret and inject it from your secret manager as
`SMS_VERIFICATION_HMAC_SECRET`. Keep it out of source control and use the same value across
replicas. Changing the secret invalidates codes issued with the previous one.

### Mock SMS delivery

The verification workflow uses a mock SMS provider. It logs the recipient phone number and a
masked message, makes no external calls, and does not send an actual SMS.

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
| `POST` | `/api/v1/sms/verifications` | public | Request a verification code |
| `POST` | `/api/v1/sms/verifications/verify` | public | Verify a submitted code |

Example:

```bash
curl -s http://localhost:5052/

curl -s http://localhost:5052/api/v1/users/me \
  -H "Authorization: Bearer $ACCESS_TOKEN"
```

`/api/**` requires a valid JWT, except the two SMS verification posts. Those are public because registration, login, and password reset happen before a token exists. The API is stateless and does not use cookie sessions.

### SMS verification

```bash
curl -i http://localhost:5052/api/v1/sms/verifications \
  -H 'Content-Type: application/json' \
  -d '{"phone":"13800138000","purpose":"REGISTRATION"}'

curl -i http://localhost:5052/api/v1/sms/verifications/verify \
  -H 'Content-Type: application/json' \
  -d '{"phone":"13800138000","purpose":"REGISTRATION","code":"123456"}'
```

The request response reports `expiresIn: 300` and `retryAfter: 60`, both in seconds.
`retryAfter` is advisory; it is not enforced as a rate limit.
Verification returns `200` for a match or `422` for an incorrect or unavailable code.
Invalid request data returns `400`. With the mock provider, `123456` is only an example:
the generated code is neither returned nor visible in the logs.

## Test

Unit tests need JDK 21. If `java -version` is not 21, Maven compiles against the wrong JDK and the build fails. Point `JAVA_HOME` at a JDK 21 install, then run the suite from the project root:

```bash
export JAVA_HOME="$HOME/.sdkman/candidates/java/21.0.12-tem"
export PATH="$JAVA_HOME/bin:$PATH"
./mvnw test
```

Run one test class:

```bash
./mvnw test -Dtest=VerificationCodeTest
```

In IntelliJ, set the project SDK to JDK 21, open the test class, and use the run icon next to the class or a single test method.
