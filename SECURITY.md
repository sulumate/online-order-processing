# Security policy

## Supported code

Security fixes target the current `main` branch and active feature branches.

## Reporting a vulnerability

Please use GitHub's private vulnerability reporting feature when it is available. Do not open a public issue containing credentials, exploitable details or personal data.

Include the affected endpoint or component, the expected behavior, reproduction steps using fictional data and the impact. A minimal proof of concept is helpful; real customer data is not.

## Demo credentials

Credentials documented in the README are intentionally local demo accounts. They are not suitable for a hosted environment. Production-like deployments must:

- set a unique `JWT_SECRET` of at least 32 bytes;
- disable demo account seeding;
- provide database secrets through a secret manager;
- restrict `ALLOWED_ORIGINS` to the deployed frontend;
- terminate TLS at a trusted proxy;
- review actuator and OpenAPI exposure.
