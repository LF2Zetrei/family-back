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



