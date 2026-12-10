# Kubernetes deployment

Create `engineering-secrets` from your secret manager, replace example image references and the Kafka endpoint, then apply the namespace and secret before the remaining manifests. `postgres-redis.yaml` provides single-replica stateful examples with PVCs; use managed services for production, with tested backup/restore and high-availability plans. Add a NetworkPolicy and TLS/certificate automation appropriate to your cluster.
