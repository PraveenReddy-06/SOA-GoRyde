# GoRyde deploy kit (v2)
1. Copy Dockerfile.spring, Dockerfile.frontend, nginx.conf, docker-compose.yml, init-db.sql, .dockerignore to the REPO ROOT.
2. Fix Backend folder names in docker-compose.yml.
3. Frontend: axios baseURL must be relative (see chat), so calls go to /api/... on the same host.
4. Local test:  docker compose up --build   (needs .env with JWT_SECRET and DB_PASSWORD)
5. AWS: cd terraform; copy terraform.tfvars.example to terraform.tfvars; terraform init; terraform apply
