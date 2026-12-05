#!/usr/bin/env bash
# Deletes everything 01-create-infra.sh created, so nothing keeps billing.
set -euo pipefail

REGION="${AWS_REGION:-ap-south-1}"
NAME="ecommerce"
export AWS_DEFAULT_REGION="$REGION"

IDS=$(aws ec2 describe-instances --filters "Name=tag:Name,Values=$NAME" Name=instance-state-name,Values=pending,running,stopped \
  --query 'Reservations[].Instances[].InstanceId' --output text)
if [ -n "$IDS" ]; then
  aws ec2 terminate-instances --instance-ids $IDS
  aws ec2 wait instance-terminated --instance-ids $IDS
fi

aws rds delete-db-instance --db-instance-identifier "$NAME-db" --skip-final-snapshot --delete-automated-backups || true
aws rds wait db-instance-deleted --db-instance-identifier "$NAME-db" || true

SG_ID=$(aws ec2 describe-security-groups --filters "Name=group-name,Values=$NAME-sg" \
  --query 'SecurityGroups[0].GroupId' --output text)
[ "$SG_ID" != "None" ] && aws ec2 delete-security-group --group-id "$SG_ID" || true
aws ec2 delete-key-pair --key-name "$NAME-key" || true
rm -f "$HOME/.ssh/$NAME-key.pem"
echo "Everything deleted."
