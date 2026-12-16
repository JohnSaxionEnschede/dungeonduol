#!/usr/bin/env bash
# Installeert de DungeonDuol-server als systemd-service.
#
# Gebruik (vanuit de map van het project, op de server):
#     sudo bash server/install.sh
#
# Wat dit script doet:
#   1. bouwt de server-jar met de Gradle-wrapper (als jouw eigen gebruiker, niet als root)
#   2. maakt een systeemgebruiker "dungeonduol" zonder login
#   3. zet de jar in /opt/dungeonduol
#   4. maakt /etc/systemd/system/dungeonduol.service (Restart=always, -Xmx256m)
#   5. zet de service aan (start ook na een herstart) en start hem
set -euo pipefail

SERVICE_NAME="dungeonduol"
SERVICE_USER="dungeonduol"
INSTALL_DIR="/opt/dungeonduol"
PORT="24556"

if [[ $EUID -ne 0 ]]; then
    echo "Start dit script met sudo:  sudo bash server/install.sh" >&2
    exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
BUILD_USER="${SUDO_USER:-root}"

JAVA_BIN="$(readlink -f "$(command -v java || true)" || true)"
if [[ -z "$JAVA_BIN" || ! -x "$JAVA_BIN" ]]; then
    echo "Java is niet gevonden. Installeer Java 21, bijvoorbeeld: sudo apt install openjdk-21-jre-headless" >&2
    exit 1
fi
echo "==> Java: $JAVA_BIN"

echo "==> Server bouwen met de Gradle-wrapper (als gebruiker $BUILD_USER)"
chmod +x "$PROJECT_DIR/gradlew"
# weinig geheugen op de server: kleine heap, geen daemon die blijft draaien
GRADLE_JVM_ARGS="-Xmx384m -XX:MaxMetaspaceSize=256m"
sudo -u "$BUILD_USER" env GRADLE_OPTS="$GRADLE_JVM_ARGS" \
    "$PROJECT_DIR/gradlew" -p "$PROJECT_DIR" --no-daemon "-Dorg.gradle.jvmargs=$GRADLE_JVM_ARGS" \
    :server:jar
JAR="$PROJECT_DIR/server/build/libs/dungeonduol-server.jar"
if [[ ! -f "$JAR" ]]; then
    echo "Bouwen mislukt: $JAR bestaat niet" >&2
    exit 1
fi

echo "==> Systeemgebruiker $SERVICE_USER"
if ! id "$SERVICE_USER" >/dev/null 2>&1; then
    useradd --system --no-create-home --shell /usr/sbin/nologin "$SERVICE_USER"
fi

echo "==> Jar naar $INSTALL_DIR"
install -d -m 755 "$INSTALL_DIR"
install -m 644 "$JAR" "$INSTALL_DIR/dungeonduol-server.jar"

echo "==> systemd-service maken"
cat > "/etc/systemd/system/$SERVICE_NAME.service" <<EOF
[Unit]
Description=DungeonDuol multiplayer server
After=network-online.target
Wants=network-online.target

[Service]
Type=simple
User=$SERVICE_USER
Group=$SERVICE_USER
WorkingDirectory=$INSTALL_DIR
ExecStart=$JAVA_BIN -Xmx256m -jar $INSTALL_DIR/dungeonduol-server.jar $PORT
Restart=always
RestartSec=3
# beveiliging: de server hoeft nergens te schrijven
NoNewPrivileges=true
ProtectSystem=strict
ProtectHome=true
PrivateTmp=true

[Install]
WantedBy=multi-user.target
EOF

# Als ufw al aan staat: de gamepoort openzetten (ufw wordt niet zelf aangezet)
if command -v ufw >/dev/null 2>&1 && ufw status | grep -q "Status: active"; then
    echo "==> ufw: poort $PORT/tcp toestaan"
    ufw allow "$PORT/tcp"
fi

systemctl daemon-reload
systemctl enable "$SERVICE_NAME"
systemctl restart "$SERVICE_NAME"
sleep 2
systemctl --no-pager --lines=5 status "$SERVICE_NAME" || true

echo
echo "Klaar. Controleren:"
echo "  ss -tuln | grep $PORT"
echo "  journalctl -u $SERVICE_NAME -f"
