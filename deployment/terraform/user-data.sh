#!/bin/bash
set -euxo pipefail

export DEBIAN_FRONTEND=noninteractive

# Install required packages
apt-get update
apt-get install -y ca-certificates curl

# Configure Docker official repository
install -m 0755 -d /etc/apt/keyrings

curl -fsSL https://download.docker.com/linux/ubuntu/gpg \
  -o /etc/apt/keyrings/docker.asc

chmod a+r /etc/apt/keyrings/docker.asc

echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo "$VERSION_CODENAME") stable" \
  > /etc/apt/sources.list.d/docker.list

# Install Docker and Docker Compose
apt-get update
apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin

# Enable Docker
systemctl enable --now docker

# Grant Docker access to Ubuntu user
usermod -aG docker ubuntu

# Create application directory
mkdir -p /opt/aegis-soa
chown ubuntu:ubuntu /opt/aegis-soa
chmod 750 /opt/aegis-soa

# Verify installation
docker --version
docker compose version

echo "Aegis infrastructure setup completed"
