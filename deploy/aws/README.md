# Deploying to AWS (free plan)

> **Status: not run yet.** These scripts and steps were written without an AWS account, so none of
> them has been executed. Expect small fixes on the first real run, and commit them as you go.

The target is the simplest thing that works on the AWS free plan:

```
Internet -> EC2 (t3.micro, Docker + compose) -> RDS MySQL (db.t3.micro, private)
                 |-- user-service    :8082
                 `-- product-service :8081
```

## 0. Before you start (Akshay)

1. Sign up for an AWS account (a card is required) and choose the free plan with credits.
2. **Set a budget alert first**: Billing -> Budgets -> Create budget -> Zero spend (or USD 5).
3. Create an IAM user for the CLI (not the root user) and run `aws configure`.
4. Install the AWS CLI v2 locally. Pick one region (the scripts default to `ap-south-1`).

## 1. Create the infrastructure

```bash
export AWS_REGION=ap-south-1
export DB_PASSWORD='choose-a-strong-password'   # never commit this
./deploy/aws/01-create-infra.sh
```

Creates a key pair, a security group (SSH from your IP, ports 8081 and 8082 open, MySQL only from
the instance), an RDS MySQL 8 instance and an EC2 instance. It prints the instance IP and the RDS endpoint.

## 2. Deploy the services

```bash
export EC2_HOST=<ip printed above>
export RDS_ENDPOINT=<endpoint printed above>
./deploy/aws/02-deploy.sh
```

Copies `deploy/aws/compose.prod.yml` to the instance and starts the services using the images that CI
publishes to GHCR (`ghcr.io/sadavarteakshay/ecommerce-*`). Make the two GHCR packages public first
(GitHub -> Packages -> package settings), or run `docker login ghcr.io` on the instance.

## 3. Check it

```bash
curl http://$EC2_HOST:8081/products
curl http://$EC2_HOST:8082/actuator/health
```

## 4. Tear everything down (do this when you are done)

```bash
./deploy/aws/99-destroy.sh
```

## Costs and limits to know about

- Free plan credits run out and RDS/EC2 hours are limited; always run the destroy script when not using it.
- The public IP changes when the instance stops. Use an Elastic IP only if you need a stable address.
- This setup has no HTTPS or load balancer. Add an Application Load Balancer and ACM certificate later (auto scaling comes with it).
- Secrets live in `/opt/ecommerce/.env` on the instance (mode 600). Move them to SSM Parameter Store when you harden it.
