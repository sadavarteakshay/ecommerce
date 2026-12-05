#!/bin/sh
# Creates the topics the services use. Safe to run again (--if-not-exists).
# Inside compose it runs from the kafka-init service; from your machine run:
#   BOOTSTRAP=localhost:29092 deploy/kafka/create-topics.sh   (needs Kafka's CLI tools on PATH)
BOOTSTRAP="${BOOTSTRAP:-kafka:9092}"
KAFKA_TOPICS="${KAFKA_TOPICS_BIN:-/opt/kafka/bin/kafka-topics.sh}"

for topic in user.signed-up order.placed payment.succeeded; do
  "$KAFKA_TOPICS" --bootstrap-server "$BOOTSTRAP" --create --if-not-exists \
    --topic "$topic" --partitions 3 --replication-factor 1
done
"$KAFKA_TOPICS" --bootstrap-server "$BOOTSTRAP" --list
