# Municipal Service — Bonus (Monitoring, CI/CD & Kubernetes)

## 1. Monitoring (Prometheus + Grafana)
```bash
cd Backend/new-backend/monitoring
docker compose -f docker-compose.monitoring.yml up -d
```
- **Metrics endpoint:** `http://localhost:8085/actuator/prometheus`
- **Prometheus:** `http://localhost:9090`
- **Grafana:** `http://localhost:3000` (`admin` / `admin`) — add Prometheus data source `http://prometheus:9090`

## 2. CI/CD (GitHub Actions)
- Workflow: `.github/workflows/municipal-ci.yml`
- Automatically builds `config-server`, `new-backend`, `smartcity-web`, and verifies Docker image builds on push/PR.

## 3. Kubernetes (Minikube / KillerCoda)
```bash
docker build -t smartcity/municipal-service:latest Backend/new-backend
kubectl apply -f Backend/new-backend/k8s/municipal-service.yaml
kubectl get pods -l app=municipal-service
kubectl get svc municipal-service
```
- Configured with **2 replicas** (load balancing & fault tolerance), **ConfigMap**, **readiness/liveness probes** (`/actuator/health`), and **NodePort `30085`**.
