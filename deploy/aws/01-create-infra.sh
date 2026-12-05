#!/usr/bin/env bash
# Creates the key pair, security group, RDS MySQL and EC2 instance. Not yet run against a real account.
set -euo pipefail

: "${DB_PASSWORD:?set DB_PASSWORD}"
REGION="${AWS_REGION:-ap-south-1}"
NAME="ecommerce"
KEY_FILE="$HOME/.ssh/${NAME}-key.pem"
MY_IP="$(curl -s https://checkip.amazonaws.com)/32"
export AWS_DEFAULT_REGION="$REGION"

echo "Using region $REGION, allowing SSH from $MY_IP"

VPC_ID=$(aws ec2 describe-vpcs --filters Name=isDefault,Values=true --query 'Vpcs[0].VpcId' --output text)

if [ ! -f "$KEY_FILE" ]; then
  aws ec2 create-key-pair --key-name "$NAME-key" --query KeyMaterial --output text > "$KEY_FILE"
  chmod 400 "$KEY_FILE"
fi

SG_ID=$(aws ec2 create-security-group --group-name "$NAME-sg" --description "ecommerce services" \
  --vpc-id "$VPC_ID" --query GroupId --output text)
aws ec2 authorize-security-group-ingress --group-id "$SG_ID" --protocol tcp --port 22 --cidr "$MY_IP"
aws ec2 authorize-security-group-ingress --group-id "$SG_ID" --protocol tcp --port 8081 --cidr 0.0.0.0/0
aws ec2 authorize-security-group-ingress --group-id "$SG_ID" --protocol tcp --port 8082 --cidr 0.0.0.0/0
# MySQL is reachable only from members of the same security group (the EC2 instance)
aws ec2 authorize-security-group-ingress --group-id "$SG_ID" --protocol tcp --port 3306 --source-group "$SG_ID"

aws rds create-db-instance \
  --db-instance-identifier "$NAME-db" \
  --engine mysql --engine-version 8.0 \
  --db-instance-class db.t3.micro \
  --allocated-storage 20 \
  --master-username admin --master-user-password "$DB_PASSWORD" \
  --vpc-security-group-ids "$SG_ID" \
  --no-publicly-accessible \
  --backup-retention-period 0

AMI=$(aws ssm get-parameter \
  --name /aws/service/ami-amazon-linux-latest/al2023-ami-kernel-default-x86_64 \
  --query Parameter.Value --output text)

INSTANCE_ID=$(aws ec2 run-instances --image-id "$AMI" --instance-type t3.micro \
  --key-name "$NAME-key" --security-group-ids "$SG_ID" \
  --user-data '#!/bin/bash
dnf install -y docker
systemctl enable --now docker
mkdir -p /usr/local/lib/docker/cli-plugins
curl -SL https://github.com/docker/compose/releases/latest/download/docker-compose-linux-x86_64 -o /usr/local/lib/docker/cli-plugins/docker-compose
chmod +x /usr/local/lib/docker/cli-plugins/docker-compose
usermod -aG docker ec2-user
mkdir -p /opt/ecommerce && chown ec2-user /opt/ecommerce' \
  --tag-specifications "ResourceType=instance,Tags=[{Key=Name,Value=$NAME}]" \
  --query 'Instances[0].InstanceId' --output text)

echo "Waiting for the instance and the database (RDS takes about 10 minutes)..."
aws ec2 wait instance-running --instance-ids "$INSTANCE_ID"
aws rds wait db-instance-available --db-instance-identifier "$NAME-db"

EC2_HOST=$(aws ec2 describe-instances --instance-ids "$INSTANCE_ID" \
  --query 'Reservations[0].Instances[0].PublicIpAddress' --output text)
RDS_ENDPOINT=$(aws rds describe-db-instances --db-instance-identifier "$NAME-db" \
  --query 'DBInstances[0].Endpoint.Address' --output text)

echo
echo "EC2_HOST=$EC2_HOST"
echo "RDS_ENDPOINT=$RDS_ENDPOINT"
