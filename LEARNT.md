# WHAT I HAVE LEARNT IN THIS PROJECT #

## Spring profiles

I can create different profiles, one for prod, one for dev. For this, I create 2 other .properties files in src/main/resources : application-dev.properties and application-prod.properties. The name is always application-<profile>.properties.

In application.properties, I keep the values that never change between dev and prod. Each profile file only has what is different. If a key is in both, the profile wins.

To select the profile : SPRING_PROFILES_ACTIVE=dev (or prod). Without it, Spring uses "default" and here the app crashes because there is no datasource.

${VAR:value} in Spring = value used if VAR is missing. ${VAR} without default in prod = the app doesn't start (it tries to use "${VAR}" as is).

## Docker

Multi-stage Dockerfile : a first image with maven builds the jar, the final image only has the JRE and the jar. So the maven image vulnerabilities are not in the final image.

depends_on is not enough, the db needs a healthcheck + condition: service_healthy.

In compose the default value is ${VAR:-value} (not the same as Spring !).

## Secrets

Never put passwords in the image or in a committed file. .env in local (git ignored), GitHub secrets for the CI/CD.

## Docker-compose / CD

We can get 2 different docker compose, one for dev and one for prod. The one from the prod get the info of the basic docker-compose and we can use some cool stuff to reset (!reset) or change the values (!override). 

Then we need to indicate the source of the prod docker compose in the deploy.yml file. 

## Tests: Surefire vs Failsafe

Maven has two plugins to run tests :
- **Surefire** runs the unit tests (`*Test.java`) during the `test` phase. Fast, no database needed.
- **Failsafe** runs the integration tests (`*IT.java`) during the `integration-test` + `verify` phases. They start the Spring context and need a real database.

`mvn test` = unit tests only. `mvn verify` = unit + integration tests
Failsafe doesn't fail the build right away and the failure is reported in `verify`

## Running the tests in Docker

The `tests` service in docker-compose is built with `target: builder`: it stops at the first stage of the Dockerfile, the one with Maven + the sources.
It has `profiles: ["test"]`, so a normal `docker compose up` ignores it.

## CI (ci.yml, on every pull request to main)

- `concurrency` and `cancel-in-progress` stop the CI if I push again on the same PR.
- `needs: lint`: the other jobs only start when the lint passes
- **unit**: start `mvn test` (**Surefire**)
- **integration**: we copy the .env.example in .env and then we run `docker compose run --rm --build tests`. And we always cleanup with `if: always()` so `docker compose down -v` runs even if the tests failed.
- **security**, 2 scans :
    - **gitleaks** to check if secrets and passwords don't appear in the whole history
    - **Trivy** (`scan-type: fs`): looks for known vulnerabilities in the dependencies. Only HIGH/CRITICAL and `exit-code:1` makes the job fail.

## Prod: the container talks to the PostgreSQL of the VPS

In prod there is no db container (`db` gets `profiles: ["local"]`). The app uses the PostgreSQL installed directly on the VPS. 
From inside the container, `localhost` = the container itself, not the VPS. So:

- **docker0 / host.docker.internal**: docker0 is the bridge network interface that Docker creates on the host, with IP `172.17.0.1`. This is the VPS as seen from a container. `extra_hosts: "host.docker.internal=host-gateway"` adds that name to the container's /etc/hosts, so DATASOURCE_HOST=host.docker.internal works.
- **Fixed subnet**: the prod compose creates a network `family` with subnet `172.30.0.0/24`. Without that, Docker picks a random subnet.
- **listen_addresses** (postgresql.conf) = `'localhost,172.17.0.1'`: Postgres listens on localhost + docker0, never on the public IP.
- **pg_hba.conf** = who can connect to what. One line per project: `host <db> <user> 172.30.0.0/24 scram-sha-256` -> only the family subnet, only to its own db, with a password.
- **ufw**: the default policy is "deny incoming", and a packet from a container to the VPS is an INCOMING packet. So we need a rule to allow 5432/tcp from 172.30.0.0/24 to 172.17.0.1.
(In the other direction, Docker bypasses ufw when it publishes ports, so the app is published on `127.0.0.1:3006` only, and nginx is the only thing exposed.)
- So 3 layers have to agree: Postgres must listen(listen_addresses), accept (pg_hba), and the packet must get through (ufw)

## Startup order: PostgreSQL after Docker

At boot, if Postgres starts before Docker, docker0 (172.17.0.1) doesn't exist yet -> Postgres can't listen on it, it only listens on localhost, and the containers can't reach the db until Postgres is restarted.

The fix: writing a systemd drop-in `/etc/systemd/system/postgresql@.service.d/docker.conf` with :

```ini
[Unit]
After=docker.service
```

- Drop-in = small file that completes a unit without modifying the package's file (apt would overwrite it on update).
- `After=` = ordering only: "if both start, start docker first".

## CD 

On push to main, deploy.yml calls a reusable workflow (`uses: .../reusable-deploy.yml@main`) with the parameters of the project: the compose files to stack (`docker-compose.yaml docker-compose.prod.yaml`), the test service to run before deploying (`tests`), and the health URL (`/actuator/health` on 127.0.0.1:3006) to check that the new version really started.

## Images on ghcr + rollback

Now the CI builds the docker image, tags it with the full commit sha and pushes and pushes it on ghcr (`ghcr.io/lf2zetrei/family-back:<sha>`). The VPS doesn't build anymore: it pulls the image and runs it (`IMAGE_TAG` in the prod compose, `${IMAGE_TAG:?msg}` stopsthe compose if it's missing).
- A sha tag never moves, unlike `latest`: one image = one commit. To roll back, I redeploy an old sha (Actions → Deploy → Run workflow → full sha), no rebuild.
- The CI logs in to ghcr with `GITHUB_TOKEN` (no secret to create). The job needs `permissions: packages: write` (push) or `read` (pull).
- A step output is only visible in its job: to use it in another job, it must also be declared in the job's `outputs`.
- A job that calls a reusable workflow (`uses:`) can't have `env:`, values go through `with:`.
- A user input (the rollback sha) goes through `env:` and is validated, never pasted directly into a script.

## Hardening

- **Non-root container**: `USER 10001` in the Dockerfile. If the app is hacked, the attacker is not root in the container.
- **Memory limit**: `deploy.resources.limits.memory` in compose. The JVM only gives 25% of it to the heap by default → `-XX:MaxRAMPercentage=70`.
- **Pin actions to a commit sha** (`uses: action@<sha> # v1.2.3`): a tag can be moved to other code, a sha can't. Dependabot opens PRs to update them.
- **Known host key in a secret** (`VPS_KNOWN_HOSTS`) instead of `ssh-keyscan`, which trusts whatever key the server announces at scan time (man-in-the-middle). Hashed lines (`|1|...`) only match if `VPS_HOST` is the exact name/IP that was hashed.
- **Ruleset on main**: PR required + CI checks must pass on an up-to-date branch, so the deploy doesn't need to rerun the tests.

## Flyway

Dependencie to manage database. It need the source, password and name. We can create a migration by adding a file name "V<X>__action_on_db.sql".

## PSQL

- `gen_random_uuid()` exists natively since psql 13, no need for the uuid-ossp extension.
- The table is "users" and not "user" because user is a reserved word in psql.
- No `IF NOT EXISTS` in a migration : if the table is already there, something is wrong and I want Flyway to crash.
- UNIQUE stops the insert if the value is already in the table. But it sees `Lucas@mail.com` and `lucas@mail.com` as different -> extension `citext` = text that ignores upper/lower case. With `email citext UNIQUE` the second one is refused.
- CHECK = a rule checked by the db itself. `CHECK (length(trim(name)) > 0)` refuses an empty name or only spaces. For 2 conditions : `BETWEEN 1 AND 254` or `AND`.
- TIMESTAMPTZ = an absolute moment (UTC). TIMESTAMP has no timezone, so the value depends on the server/JVM that wrote it.
- `NOW()` (same as `CURRENT_TIMESTAMP`) gives the current date. As a DEFAULT, it only works at the INSERT, it doesn't update `updated_at` on an UPDATE.
- Once a migration is applied, I don't touch it anymore (Flyway checks its checksum). A fix = a new V2 file.

## Entity

- `ddl-auto=validate` : Hibernate compares my entity with the table at startup and doesn't start if they don't match. So for citext I need `columnDefinition = "citext"`.
- `@GeneratedValue` on a UUID is enough. IDENTITY is for auto-increment numbers.
- java.time instead of java.sql : `LocalDate` for a DATE (birthday, no hour), `Instant` for a TIMESTAMPTZ.
- Hibernate sends ALL the columns in the INSERT, even null ones -> the db DEFAULT is not used and NOT NULL crashes. So :
    - `@CreationTimestamp` + `updatable = false` on createdAt (set once, never changed)
    - `@UpdateTimestamp` on updatedAt (set at insert and at every update, so NO updatable = false here)
- No `@Data` on an entity : its toString prints everything, so the password hash would go in the logs. I use `@Getter` `@Setter` and `@ToString` with `@ToString.Exclude` on passwordHash.
- camelCase in Java (`createdAt`), Lombok makes `getCreatedAt()` from it. `@Column(name = "created_at")` makes the link with the db.
- Validation : the entity refuses before the db, so I get a clear message instead of a SQL error.
    - `@NotBlank` = not null, not empty, not only spaces (no need for @NotNull + @NotEmpty). We can add a message with `message = "..."`.
    - `@Email` checks the mail format.
    - `@Size(max = 254)` to match the db CHECK. `@Column(length = 100)` only describes the column, it checks nothing.
- The password regex doesn't go in the entity : the entity stores the hash (with `$ . /`), the regex would refuse every hash. It goes on the object that receives the plain password (DTO).


## Swagger / OpenAPI

- springdoc = the lib that reads my controllers and generates the OpenAPI spec (`/v3/api-docs`) + the Swagger UI (`/swagger-ui.html`). springdoc 3.x for Spring Boot 4 (2.x is for Boot 3).
- An `OpenAPI` bean for the title/version + a `bearerAuth` security scheme -> Swagger shows an "Authorize" button where I paste my access token.
- Disabled in prod (`springdoc.api-docs.enabled=false`, `springdoc.swagger-ui.enabled=false`): the map of my API is not public.
- Its paths must be in `permitAll()`, all of them: `/swagger-ui.html` alone gives a blank page because its JS/CSS under `/swagger-ui/**` get a 401.

## @ConfigurationProperties

- Instead of `@Value("${...}")` everywhere: a `record` with `@ConfigurationProperties(prefix = "jwt")` -> Spring fills it with every `jwt.*` key.
- `jwt.access-token-ttl` in the properties = `accessTokenTtl` in Java (a `-` is not valid in a Java name).
- `Duration` instead of an int of ms: `15m`, `30d` are understood. A bare number = milliseconds. (2592000000 doesn't even fit in an int.)
- `@Validated` + `@NotBlank`/`@NotNull` -> the app refuses to start if a value is missing, with a clear message.
- It needs `@ConfigurationPropertiesScan` on the main class, otherwise Spring ignores the record.

## JWT with the Spring resource server

- My old snippet (jjwt 0.11) was outdated and from another lib than the one in my pom. One JWT lib only.
- I use the OAuth2 resource server of Spring Security: Spring already has the filter that reads `Authorization: Bearer`, validates the token and fills the SecurityContext -> no custom filter to write (that's where the security bugs usually are).
- `JwtConfig` = a factory with 3 beans: the `SecretKey`, the `JwtEncoder` (to sign), the `JwtDecoder` (Spring uses it alone to check incoming tokens).
- The secret is random and Base64-encoded (`openssl rand -base64 32`), decoded with `Base64.getDecoder()`, never `getBytes()` on a sentence. HS256 needs at least 32 bytes.
- The decoder is locked on HS256 (`macAlgorithm`) and checks `exp` + `iss` with `JwtValidators.createDefaultWithIssuer(...)`.
- Claims of my access token:
    - `sub` = user id, not the email (the email can change)
    - `jti` = a random UUID, so a token can be blacklisted at logout
    - `iss`, `iat`, `exp`, with one `Instant now` computed once
- `JwsHeader.with(MacAlgorithm.HS256)` is mandatory with a secret key, otherwise Nimbus looks for an RSA key ("Failed to select a JWK signing key").
- `encode(...)` returns a `Jwt` object -> `.getTokenValue()` to get the String.

## Reading a JWT (the `Jwt` object)

- `JwtClaimsSet` is only to build a token (encoder side), it has no parser.
- What I get from it:
    - `jwt.getSubject()` = `sub` = the user id as a String -> `UUID.fromString(...)`.
    - `jwt.getId()` = `jti` -> what goes in the blacklist.
    - `jwt.getExpiresAt()` = `exp` as an `Instant`.
    - `jwt.getTokenValue()` = the whole token String (not what I blacklist).
- Right import: `org.springframework.security.oauth2.jwt.Jwt`. Not `OAuth2ResourceServerProperties.Jwt` (that's the config properties class, no `getId()` / `getSubject()`).

## JWT blacklist

- Saving the `jti` at logout is not enough: the token is still accepted until someone checks the blacklist on every request.
- The check goes in the decoder, not in a custom filter: my own `OAuth2TokenValidator<Jwt>`, added next to the default validators with `DelegatingOAuth2TokenValidator`.
- Refused token -> `OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", ...))` -> 401 sent by Spring Security, with the reason in the `WWW-Authenticate` header (no JSON body).
- I store the `exp` of the token with it: once expired, the token is refused anyway, so the row can be deleted.
- Cleanup: `@EnableScheduling` once + `@Scheduled(fixedRate = ...)` on a method of a bean. A delete query needs `@Modifying` + `@Transactional`.
- Adding a `NOT NULL` column to a table that already has rows fails -> handle the old rows in the migration (here they were useless, so `DELETE`).

## Hashing the refresh tokens

- A refresh token in clear text in the database = if the database leaks, anyone can log in with it for 30 days, no password needed. So the database only keeps a hash.
- The client gets the raw token, the database keeps the hash. On `/refresh`: hash what the client sends, then search with it.
- SHA-256, not BCrypt: BCrypt adds a random salt (same input -> different hash), so `findByToken` could never find it. And a random token can't be guessed, it doesn't need a slow hash like a password.
- If hashing fails -> throw, never fall back to storing the raw token.
- Catch only the exception I expect (`NoSuchAlgorithmException`), not `Exception`: otherwise another bug hides behind the wrong message.

## /users/me

- The user id comes from the token (`jwt.getSubject()`), never from the URL: with `/users/{id}`, changing the id in the URL = reading someone else's profile (IDOR).
- `@AuthenticationPrincipal Jwt jwt` in the controller = the token already checked by Spring Security.
- The controller depends on the interface (`UserService`), not on `UserServiceImpl`: Spring finds the implementation alone.

## Rate limiting the login

- The global nginx limit (10 req/s per IP) stops floods, not brute force: still ~800 000 tries a day. The login needs its own, much stricter limit.
- Limit per IP AND per email: per IP alone, an attacker with many IPs can still target one account.
- Token bucket (Bucket4j): each try takes a token, tokens come back over time. Empty bucket -> 429 Too Many Requests + `Retry-After` header.
- Check the limit first in `login`, before the database and BCrypt: a blocked attacker costs nothing and learns nothing, even with the right password.
- One bucket per key in a Caffeine `Cache`, not a `HashMap`: entries expire, the size is capped. A map that keeps every email tried = a memory leak an attacker can trigger.
- Normalize the key (`trim().toLowerCase()`), otherwise each uppercase variant of an email gets its own bucket.
- In memory = one instance only. With several instances, each one counts on its own -> the buckets must move to a shared store (PostgreSQL or Redis).
- Behind nginx, `getRemoteAddr()` is nginx's IP -> `server.forward-headers-strategy=native` to read `X-Forwarded-For`. A misspelled property is ignored without any error.

## Optional

- `.get()` on an empty `Optional` doesn't return `null`, it throws `NoSuchElementException` -> never `.get()` then `!= null`.
- `orElseThrow(() -> ...)`: the value or an exception.
- `orElseGet(() -> ...)`: the value, or the lambda builds one (only called when empty).
- `orElse(x)`: `x` is always created, even when not used -> `orElseGet` when building an object.
- `createRefreshToken`: `findByUserId(...).orElseGet(() -> new token for this user)`, then set token + expiry, then `save` -> UPDATE if it existed, INSERT otherwise.

## Java things I mixed up

- A service injects the bean (`JwtEncoder`), never the `@Configuration` that makes it.
- In a `@Configuration`, a dependency can be a parameter of the `@Bean` method -> no `@Autowired` field.
- An annotation (`@GeneratedValue`) is an instruction for JPA on a field, not a value I can pass to a method.
- `get...` methods read a value, they don't set it.
- `setJwtValidator(...)` returns `void`: I can't `return` it -> create, configure, then return.
- Two objects can't be added with `+` (only numbers and Strings).

## SecurityConfig

- One `SecurityFilterChain` bean: CSRF disabled (the token is in a header the front adds itself, not a cookie the browser sends alone), sessions STATELESS, then the routes.
- Paths always start with `/`.
- `permitAll()` for: `/api/auth/**` (no token needed to get a token), Swagger, `/actuator/health` (the CD checks it, a 401 there = failed deploy + rollback). Not `/actuator/**`: some endpoints show my config.
- `anyRequest().authenticated()` last: Spring takes the first rule that matches.
- Security runs before the routing: an unknown URL without token gives 401, not 404.
- "Using generated security password" in the logs = my SecurityConfig is not loaded.

## Records for the DTOs

- A DTO only carries data -> `record` instead of a class with Lombok.
- `public record LoginRequest(@NotBlank String email, @NotBlank String password) {}`: the components are parameters -> commas, no `;`.
- The validation annotations go directly on the components, `@Valid` still works. Jackson builds the record with its constructor.
- No Lombok at all in a record:
    - `@Getter` useless, `@AllArgsConstructor` = the canonical constructor already exists.
    - `@Setter` / `@NoArgsConstructor` impossible: the fields are `final` (immutable).
- Accessors are `email()`, not `getEmail()` -> every `getXxx()` on a DTO breaks. The entities stay classes with `@Getter` (JPA needs a no-args constructor and setters).
- No default value on a field (`tokenType = "Bearer"`) -> an extra constructor that delegates to the canonical one, first line: `this(accessToken, email, refreshToken, "Bearer");`.
- Java has no named arguments: `this(tokenType = "Bearer")` doesn't exist, the arguments are positional.
- An extra constructor can't assign `this.x = ...` itself, and `this(x)` with the same signature calls itself (recursive).

## My own validation annotations (common/validation)

- Same rules everywhere -> one annotation that groups them: `@ValidPassword` = `@NotBlank` + `@Size` + `@Pattern`.
- Shape: `public @interface ValidX`, the rules on top, `@Constraint(validatedBy = {})` (no Java code, only grouped rules), `@Target` (FIELD, PARAMETER, RECORD_COMPONENT), `@Retention(RUNTIME)`, and `message` / `groups` / `payload` (mandatory, copied as is).
- `@ReportAsSingleViolation` -> only the message of my annotation is returned, the inner messages are ignored.
- The form of the value and "is it mandatory" are two different things:
    - `@Size` and `@Pattern` accept `null`, `@NotBlank` doesn't.
    - `@ValidName` has no `@NotBlank`, otherwise `UpdateUserRequest` can't skip the name (partial update) -> `@NotBlank @ValidName` where the name is required.
- `@ValidPassword` only on a NEW password. Login and `currentPassword` -> `@NotBlank` only (old passwords must still work if the rules change).
- Never `@ValidPassword` on `passwordHash`: a BCrypt hash has `.` and `/`, Hibernate validates the entity before every save -> 500 on every register.
- In the entity, `@ValidXxx` only replaces the `jakarta.validation` annotations, never `@Column` or `@ToString.Exclude`:
    - without `columnDefinition = "citext"`, `ddl-auto=validate` refuses to start (found citext, expecting varchar).
    - without `@ToString.Exclude`, the hash ends up in the logs.
- DTO validation = clean 400 with my message. Entity validation = safety net, gives a 500.
- `\p{L}` = any letter, accents included (`[A-Za-z]` refuses "Hélène").

## Exceptions and GlobalExceptionHandler

- The HTTP status is NOT decided in the exception file anymore (no `@ResponseStatus` on `UserNotFoundException`). The exception only says what happened, `GlobalExceptionHandler` decides the status -> all the codes in one place.
- The service throws an exception with a meaning (`EmailAlreadyUsedException`, `InvalidCredentialsException`...), never a plain `RuntimeException` (= always a 500). Controllers and services never talk about HTTP codes.
- My exceptions: `extends RuntimeException` + `super("message")` in the constructor (that's what `getMessage()` returns).
- `HttpStatus.BAD_REQUEST` (400) vs `HttpStatus.UNAUTHORIZED` (401):
    - 400 = the request itself is wrong: a field doesn't pass `@Valid`, broken JSON. The front shows the form errors.
    - 401 = the request is fine but the identity is not proven: wrong password, invalid or expired refresh token. On a 401 from `/refresh` the front sends the user back to the login page.
    - The name is a trap: `UNAUTHORIZED` means "not authenticated". "I know who you are but you can't" = 403 `FORBIDDEN`.
- `@RestControllerAdvice` = watches all the controllers. `@ExceptionHandler(X.class)` = this method handles X, the parameter is the exception thrown.
- One method for several exceptions: `@ExceptionHandler({A.class, B.class})`, the parameter is their common parent (`RuntimeException`).
- `ProblemDetail.forStatusAndDetail(status, detail)` = the standard error format (RFC 9457): `status`, `title`, `detail`. Extra info with `problem.setProperty("errors", map)`.
- 400 of `@Valid` = `MethodArgumentNotValidException` -> map field -> message from `ex.getBindingResult().getFieldErrors()` (`getField()`, `getDefaultMessage()`).
- Never send `ex.getMessage()` of an exception I don't own: broken JSON -> parser internals, 500 -> maybe SQL. Fixed message for the client, `log.error("...", ex)` for me (`@Slf4j`).
- The 401 "no token" doesn't go through the advice: Spring Security answers before the controller.
- The IDE quick fix "Create class MethodArgumentNotValidException" made a fake class in my package with the same name as Spring's -> never thrown, the handler never catches anything. If the class exists in Spring, find the import.
- To add a header (`Retry-After`), the handler returns a `ResponseEntity<ProblemDetail>` instead of a `ProblemDetail`.

## Writing tests

- Integration test (`*IT`, Failsafe, real database) = checks the pieces work together. Unit test (`*Test`, Surefire, no Spring) = checks one piece in all its cases, fast.
- `@SpringBootTest` + `@AutoConfigureMockMvc` -> `MockMvc` sends fake HTTP requests to the whole app.
- `post(...)`, `status()`, `jsonPath(...)` come from static imports (`import static ...`).
- The database is not reset between runs -> a unique email per test.
- To reuse a token, the test plays the front: read the response body, `JsonPath.read(body, "$.refreshToken")`.
- Check the body too (`jsonPath("$.detail").value(...)`, `.exists()`), not only the status. When Spring Security answers (no body), check the `WWW-Authenticate` header to know which 401 it is.
- `@ParameterizedTest` + `@ValueSource` = one test run for each value. `@NullSource` for `null`, a normal `@Test` when the value isn't a constant.
- To test an annotation alone: a small record that carries it + `Validator.validate(...)`.
- A test that stays green when I break the code on purpose protects nothing.
- In a unit test I create the object myself with `new`: JUnit doesn't inject anything (no Spring), `@RequiredArgsConstructor` on a test class fails.
- To change one property for a test class: `@SpringBootTest(properties = "...")`. A `src/test/resources/application.properties` would replace the whole main file. Same properties in every class = Spring reuses the same context.

## Debugging tips

- `cannot find symbol` at `[17,6]` = line 17, column 6 -> usually a missing import.
- `cannot be applied to given types` = the method exists but not with these arguments.
- A lot of `cannot find symbol` on getters = Lombok cascade: fix the real error first, the getters come back.
- Maven compiles incrementally and can say BUILD SUCCESS on old classes -> `./mvnw clean compile` when it looks weird.
- `docker compose up` reuses the old image -> `docker compose up -d --build` after every code change. "Found 0 JPA repository" + "No migrations found" = old image.
- `./mvnw spring-boot:run` doesn't read `.env` (only compose does), and without a profile `application-dev.properties` is ignored.
- "Request header is too large" = too many cookies for `localhost` in the browser -> private window or `127.0.0.1`.
