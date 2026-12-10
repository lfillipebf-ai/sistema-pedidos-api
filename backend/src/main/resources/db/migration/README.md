# Database migrations

Production schema changes are versioned with Flyway in this directory.

- Add a new file using the next version, for example `V2__add_customer_phone.sql`.
- Never edit a migration that has already been applied to a shared database.
- Keep Hibernate in `validate` mode outside the test profile; it must validate the schema, not mutate it.
- The H2 test profile creates an isolated schema for fast tests. The PostgreSQL CI job enables Flyway and Hibernate validation to verify the real database schema.
