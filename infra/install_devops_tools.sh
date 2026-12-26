#!/usr/bin/env bash
# Installe les outils de la chaîne sur la VM Ubuntu 22.04.
# Lancé par "vagrant up" (provision) ou à la main : sudo bash install_devops_tools.sh
set -euo pipefail
export DEBIAN_FRONTEND=noninteractive

echo "== JDK 21, Maven, Git"
apt-get update
apt-get install -y fontconfig openjdk-21-jdk maven git curl ca-certificates

echo "== Node.js 24 (Angular 22 demande Node 22.22.3, 24.15 ou plus)"
curl -fsSL https://deb.nodesource.com/setup_24.x | bash -
apt-get install -y nodejs

echo "== Docker et Docker Compose"
install -m 0755 -d /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
chmod a+r /etc/apt/keyrings/docker.asc
. /etc/os-release
echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $VERSION_CODENAME stable" \
  > /etc/apt/sources.list.d/docker.list
apt-get update
apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin

echo "== Jenkins LTS (clé de signature 2026)"
curl -fsSL https://pkg.jenkins.io/debian-stable/jenkins.io-2026.key -o /usr/share/keyrings/jenkins-keyring.asc
echo "deb [signed-by=/usr/share/keyrings/jenkins-keyring.asc] https://pkg.jenkins.io/debian-stable binary/" \
  > /etc/apt/sources.list.d/jenkins.list
apt-get update
apt-get install -y jenkins

echo "== kubectl et Minikube"
KUBECTL_VERSION=$(curl -fsSL https://dl.k8s.io/release/stable.txt)
curl -fsSLo /tmp/kubectl "https://dl.k8s.io/release/${KUBECTL_VERSION}/bin/linux/amd64/kubectl"
install -m 0755 /tmp/kubectl /usr/local/bin/kubectl
curl -fsSLo /tmp/minikube https://storage.googleapis.com/minikube/releases/latest/minikube-linux-amd64
install -m 0755 /tmp/minikube /usr/local/bin/minikube
rm -f /tmp/kubectl /tmp/minikube

echo "== Droits Docker pour Jenkins et l'utilisateur vagrant"
usermod -aG docker jenkins
if id vagrant >/dev/null 2>&1; then usermod -aG docker vagrant; fi

echo "== Réglage noyau demandé par SonarQube"
echo "vm.max_map_count=524288" > /etc/sysctl.d/99-sonarqube.conf
sysctl --system >/dev/null

systemctl enable --now docker jenkins
systemctl restart jenkins

echo "== Versions installées"
java -version 2>&1 | head -1
mvn -version | head -1
node --version
docker --version
docker compose version
kubectl version --client | head -1
minikube version | head -1
echo "Mot de passe initial de Jenkins :"
cat /var/lib/jenkins/secrets/initialAdminPassword 2>/dev/null || echo "voir /var/lib/jenkins/secrets/initialAdminPassword"
