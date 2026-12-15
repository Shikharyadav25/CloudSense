# CloudSense

CloudSense is a research project exploring how to reduce the delay users experience when a serverless function starts from zero running replicas.

Developers save project drafts. Admins inspect users and their projects. A separate Knative lab measures cold and warm requests to a sample checkout function.

## Run locally

Start Docker Desktop or Docker Engine with Compose. From the repository root, run the following in a macOS or Linux terminal with OpenSSL.

```sh
# First setup only, for a new database
if [ ! -e .env ]; then
  (umask 077 && printf 'DB_PASSWORD=%s\nADMIN_PASSWORD=%s\n' \
    "$(openssl rand -hex 24)" "$(openssl rand -hex 24)" > .env)
fi

docker compose up -d --build
```

Open [localhost:8080](http://localhost:8080) once the API starts. Create a developer account or sign in.

For admin access, sign in as `admin` using `ADMIN_PASSWORD` from the ignored `.env` file. If you already have a database, reuse your original passwords. Changing the file does not reset existing credentials.

| Task | Command |
| --- | --- |
| Follow startup logs | `docker compose logs -f api` |
| Stop and keep accounts | `docker compose down` |
| Restart after code changes | `docker compose up -d --build` |

## Workspaces

- **Developer** — Open **New deployment** and save a draft with a GitHub repository (`owner/repo`), branch and project name. Expand a project to inspect its details.
- **Admin** — Search or filter **Users**, then select an account to inspect its projects, analytics and billing. **Projects** lists drafts across all accounts.
- **Sandbox** — Test the shared checkout function. Two items at ₹249 each should total ₹498.

Drafts persist in PostgreSQL. GitHub authorization, builds, live deployments, traffic metrics and billing are pending. Analytics currently counts drafts and distinct repositories.

## How it works

```mermaid
flowchart TD
    Browser["Browser"] -->|UI and API requests| API["Spring Boot"]
    API -->|Accounts and drafts| DB[(PostgreSQL)]
    API -->|POST /quote| Local["Python checkout in Compose"]
    Test["Measurement script"] --> Gateway["Kourier"]
    Gateway --> Lab["Python checkout on Knative"]
```

By default, the web app calls the Compose container. Only the lab scales checkout to zero.

| Component | Source |
| --- | --- |
| Web interface | [HTML, CSS and JavaScript](src/main/resources/static/) |
| Accounts, projects and checkout API | [Spring Boot](src/main/java/com/cloudsense/) |
| Database schema | [Flyway migrations](src/main/resources/db/migration/) |
| Checkout calculation | [Python handler](checkout/app.py) |
| Runtime configuration | [Compose](compose.yaml) · [Knative service](checkout/service.yaml) |

## Measure cold and warm requests

With Docker running, install `kind` and `kubectl`. The following commands create or reuse the local `cloudsense-lab` cluster, install Knative Serving and Kourier, deploy checkout and run one comparison.

```sh
bash checkout/deploy.sh
bash checkout/measure.sh
```

The script waits for checkout to scale to zero, sends a request, then checks that a warm request reached the same instance. Both timings include routing and request processing. Repeat the measurement for more samples.

## Tests

Run the checkout tests with Python 3. The smoke test also requires the running Compose app and creates two developer accounts and project drafts. Run it against a disposable database with the same `ADMIN_PASSWORD` exported in your shell.

```sh
python3 -m unittest discover -s checkout
python3 smoke.py
```
