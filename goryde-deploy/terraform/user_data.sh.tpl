#!/bin/bash
set -eux
exec > /var/log/goryde-bootstrap.log 2>&1

apt-get update -y
apt-get install -y ca-certificates curl git
curl -fsSL https://get.docker.com | sh
usermod -aG docker ubuntu

cd /opt
git clone ${repo_url} goryde
cd goryde

cat > .env <<ENV
JWT_SECRET=${jwt_secret}
DB_PASSWORD=${db_password}
ENV

docker compose up -d --build
