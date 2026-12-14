# Kafka Consumer Lag Runbook

Applies to all consumer groups on the shared Kafka cluster (`kafka-prod`, 6 brokers, MSK).

## Alert: Consumer lag above threshold

The alert fires when lag for a consumer group is above 10,000 messages for 10 minutes. For `payments.initiated` the threshold is 1,000 messages, because delays there delay customer payments.

### Diagnose

1. Check lag per partition:
   `kafka-consumer-groups.sh --bootstrap-server $BROKERS --describe --group <group-id>`
2. If lag is on **one partition only**, a single consumer is stuck, often on a poison message. Check the consumer logs for repeated deserialisation or processing exceptions at the same offset.
3. If lag is on **all partitions**, consumers are too slow or the producer rate has spiked. Compare the producer rate on the "Kafka - Topics" dashboard.

### Fix

- **Poison message:** our consumers retry 3 times with backoff and then send the message to the dead-letter topic `<topic>.DLT`. If a consumer is still stuck, the retry configuration is wrong. Restart the pod as a temporary fix and raise a defect.
- **Slow consumers:** scale the deployment up. The useful maximum is the partition count (`payments.initiated` has 12 partitions), because extra consumers stay idle.
- **Rebalancing storms:** if the logs show repeated `Revoking previously assigned partitions`, processing is taking longer than `max.poll.interval.ms` (5 minutes). Reduce `max.poll.records` from 500 to 100.

## Replaying from the dead-letter topic

After the root cause is fixed, replay with the internal `dlt-replayer` job:
`kubectl create job --from=cronjob/dlt-replayer dlt-replay-$(date +%s) -n platform`
Replays must be approved by the owning team, because some events (e.g. payments) must not be processed twice without an idempotency check.
