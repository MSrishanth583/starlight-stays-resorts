# Render deployment

This repository is a backend only. Its public entry point is the API Gateway; it does not include a browser frontend.

## Resources and cost

The `render.yaml` Blueprint creates six Java services, one MySQL service, and a 1 GB persistent disk. It uses Render's smallest paid `0.5c-512mb` service plan so internal services and MySQL stay on Render's private network. At the current listed rate of $7 per instance per month and $0.25 per GB-month for disks, the starting estimate is about **$49.25/month** for seven instances plus the disk. Build minutes, bandwidth overages, and changes to Render pricing can affect the final bill. Render's free web services cannot receive private network traffic, and free services cannot attach persistent disks.

**Do not create the Blueprint until the account owner has reviewed and approved the displayed charges.** The Blueprint does not run on Vercel; Vercel does not host these always-on Spring Boot services as this architecture requires.

## Deploy after approval

1. Push this branch to the GitHub repository and open `render.yaml` in the repository root.
2. In Render, choose **New** → **Blueprint Instance** and select the repository and this branch.
3. Review the full resource and billing summary before creating the Blueprint.
4. If approved, create the resources. Render generates the MySQL and JWT secrets and shares them with only the services that need them.
5. Wait for MySQL and Eureka to become healthy, then the application services, then the API Gateway.
6. Use the Gateway's Render URL as the API base URL. Swagger UI is at `/swagger-ui.html`; health is at `/actuator/health`.

The MySQL database starts empty. Existing local database contents are not copied or modified. Seed demo properties and rooms through the API before demonstrating bookings.

## Secrets and existing Git history

The source settings now read production credentials from Render environment variables. Render generates a new database password and JWT secret during Blueprint creation. Credentials present in the original public commit must still be rotated at their issuing systems. Rewriting the public Git history is a separate operation and should be coordinated with anyone who cloned the repository.

## Local configuration

For local development, copy `.env.example` to `.env` and set values locally. Do not commit `.env`. Start MySQL and Eureka before the application services. Each service uses its existing database schema name.
