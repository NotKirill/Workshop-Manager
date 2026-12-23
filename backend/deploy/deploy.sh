#!/usr/bin/env bash
# Runs on the server (from deploy.yml): switches both images to a tag and starts them;
# goes back to the previous ones if the app doesn't get healthy.
# By hand: docker login ghcr.io, then bash deploy.sh ghcr.io/notkirill/workshop-manager <tag>
set -euo pipefail

IMAGE="${1:?Usage: deploy.sh <image without tag> <tag>}"
TAG="${2:?Usage: deploy.sh <image without tag> <tag>}"
WAIT_SECONDS=300

cd "$(dirname "$0")"

env_value() { sed -n "s|^$1=||p" .env; }

# Settings deploy.yml may send from GitHub variables (settings.env)
SETTINGS="REGISTRATION_MODE PUBLIC_PAGE_ENABLED PUBLIC_CONTACT"

# Replaces the variable in .env, or adds it
set_env() {
    if grep -q "^$1=" .env; then
        sed -i "s|^$1=.*|$1=$2|" .env
    else
        echo "$1=$2" >> .env
    fi
}

start() {
    docker compose up -d --remove-orphans
    docker compose up -d --wait --wait-timeout "$WAIT_SECONDS" app
}

# Writes the settings from deploy.yml into .env
apply_settings() {
    [ -f settings.env ] || return 0
    while IFS='=' read -r name value; do
        case " $SETTINGS " in
            *" $name "*) ;;
            *) echo "Not a setting deploys may change: $name" >&2; exit 1 ;;
        esac
        if ! [[ $value =~ ^[A-Za-z0-9@._:/+?=#%~-]+$ ]]; then
            echo "$name: only letters, digits and @._:/+?=#%~- are allowed" >&2
            exit 1
        fi
        set_env "$name" "$value"
        echo "$name set from GitHub"
    done < settings.env
    rm settings.env
}

# A running nginx keeps the config file it started with, even after a reload
update_nginx() {
    if docker compose exec -T nginx cat /etc/nginx/conf.d/default.conf | cmp -s - nginx/workshop-manager.conf; then
        return 0
    fi
    if ! docker compose run --rm --no-deps -T nginx nginx -t; then
        echo "The app is deployed, but the new nginx config is broken: nginx keeps running with the old one" >&2
        return 1
    fi
    docker compose restart nginx
    echo "nginx restarted with the new config"
}

apply_settings

PREVIOUS_APP=$(env_value APP_IMAGE)
PREVIOUS_STEAMCMD=$(env_value STEAMCMD_IMAGE)

echo "Deploying $IMAGE:$TAG (now: ${PREVIOUS_APP:-nothing})"
# Pull first, so a wrong tag leaves .env as is
docker pull --quiet "$IMAGE:$TAG"
docker pull --quiet "$IMAGE-steamcmd:$TAG"
set_env APP_IMAGE "$IMAGE:$TAG"
set_env STEAMCMD_IMAGE "$IMAGE-steamcmd:$TAG"

if ! start; then
    echo "The application did not get healthy. Services:" >&2
    docker compose ps -a >&2
    docker compose ps -a --format '{{.Service}} {{.Health}}' | while read -r service health; do
        [[ $health == healthy ]] && continue
        echo "Last log lines of $service:" >&2
        docker compose logs --tail 100 "$service" >&2
    done
    if [[ -n $PREVIOUS_APP ]]; then
        echo "Going back to $PREVIOUS_APP" >&2
        set_env APP_IMAGE "$PREVIOUS_APP"
        set_env STEAMCMD_IMAGE "$PREVIOUS_STEAMCMD"
        start
    fi
    exit 1
fi

update_nginx

# Old releases
docker image prune -af --filter until=168h > /dev/null

# First deploy: replace the self-signed placeholder
ISSUER=$(openssl x509 -in "$(env_value TLS_CERT_DIR)/fullchain.pem" -noout -issuer)
if [[ $ISSUER != *"Let's Encrypt"* ]]; then
    sudo workshop-cert
fi

echo "Deployed $IMAGE:$TAG"
