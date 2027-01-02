# ADR-0005: Database per service
Status: Accepted

Decision: Each stateful service owns its database and migration history. Local compose uses one Postgres server with separate logical databases for cost-efficient development; production may use separate managed instances or clusters based on isolation and scale requirements.

Consequences: No cross-service foreign keys or direct SQL access. Read models are built from events. Backup/restore and migration ownership are per service.
