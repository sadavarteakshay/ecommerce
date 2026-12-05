# Kubernetes deployment

Plain manifests wired together with kustomize. One namespace (`ecommerce`) holds the six services, their
infrastructure (MySQL, Elasticsearch, Kafka, Mailpit) and an Ingress that sends all outside traffic to `api-gateway`.

| Folder / file | What it is |
|---|---|
| `namespace.yaml`, `config.yaml` | Namespace and the non-secret settings shared by every service |
| `secrets.example.yaml` | **Development** secrets (same defaults as docker-compose). Replace before real use, see the comment in the file |
| `infra/` | MySQL (StatefulSet + volume), Elasticsearch, Kafka (single broker, KRaft) with a job that creates the topics, Mailpit |
| `apps/` | One Deployment + Service per service, with readiness/liveness probes on `/actuator/health` and memory limits |
| `ingress.yaml` | Host `ecommerce.local` to `api-gateway:8080` |

## Run it on minikube

```bash
minikube start --cpus 4 --memory 8192
minikube addons enable ingress
kubectl apply -k deploy/k8s                       # pulls ghcr.io/sadavarteakshay/ecommerce-<service>:latest
kubectl -n ecommerce get pods -w                  # wait until everything is Running and Ready (a few minutes)
echo "$(minikube ip) ecommerce.local" | sudo tee -a /etc/hosts
curl http://ecommerce.local/products
```

The images are public only if you made the GHCR packages public (GitHub > Packages > each package > Settings). Otherwise
build locally and load them: `minikube image build -t ghcr.io/sadavarteakshay/ecommerce-order-service:latest order-service`
(repeat per service). On EKS use the same manifests, replace `secrets.example.yaml` by real secrets, point `config.yaml`
at your domain and use your cluster's ingress class.

## Tested automatically

The workflow **Kubernetes deploy test** (Actions tab, run by hand) builds the images, creates a kind cluster on a GitHub
runner, applies these manifests and runs `scripts/smoke-test.sh` against the cluster.

## Limits to know

- Single replica of everything, no autoscaling, MySQL/Kafka/Elasticsearch are one pod each: this is a learning setup.
- Stripe keys are empty by default, so orders stay `CREATED` until you add them to the secret.
- Prometheus and Grafana are not part of these manifests (the pods carry `prometheus.io/*` annotations for when you add them).
