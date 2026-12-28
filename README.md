# testing-demo

[![java-ci](https://github.com/IbaiZJ/testing-demo/actions/workflows/java-ci.yml/badge.svg)](https://github.com/IbaiZJ/testing-demo/actions/workflows/java-ci.yml)

Practice repository for Lab 7 of Applied DevOps: automated testing and the CI/CD pipeline.

`java-app/` contains **LendIt**, a small Spring Boot application that lends items to borrowers:

- An item can only be lent if it exists and is available.
- A borrower may have at most 3 active loans.
- A returned item becomes available again.
- Items kept for more than 14 days have a late fee of 0.50 per day, up to 10.00.

## Tests

| Level | Maven group | What it needs |
|-------|-------------|---------------|
| Unit | `unit` | Nothing |
| Integration | `integration` | Nothing: the tests start the application |
| End-to-end | `e2e` | The application running, and its address in `BASE_URL` |
| UI | `ui` | The same, and a Playwright browser |

```bash
cd java-app
./mvnw verify -Dgroups=unit          # also checks the coverage of the domain (80%)
./mvnw test -Dgroups=integration

docker build -t lendit:local .
docker run -d --name lendit -p 8080:8080 lendit:local
BASE_URL=http://localhost:8080 ./mvnw test -Dgroups=e2e
```

The pipeline runs the four levels and scans the image for vulnerabilities on every pull request.

## Published versions

The published image is built and tested once, in `main`. After that it only receives new names, so the digest is the same in every channel.

| Channel | Created by | Tags in GHCR | Tags in Docker Hub |
|---------|------------|--------------|--------------------|
| dev | Push to `main` | `0.3.0-dev.N`, `dev` | - |
| rc | Git tag `v0.3.0-rc.1` | `0.3.0-rc.1`, `rc` | - |
| release | Git tag `v0.3.0`, after a manual approval | `0.3.0`, `0.3`, `0`, `latest` | The same |

Images: [GHCR](https://github.com/IbaiZJ/testing-demo/pkgs/container/testing-demo%2Flendit-java) and [Docker Hub](https://hub.docker.com/r/ibaizj/lendit).
