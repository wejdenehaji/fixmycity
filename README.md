# FixMyCity

Platform for reporting infrastructure problems in Tunisia (electricity, water,
internet, telecom, municipal). Citizens report and confirm incidents, and
organizations respond. Everything is public except private details.

## Services
| Service | Port | Role |
|---|---|---|
| discovery-server | 8761 | Eureka registry |
| api-gateway | 8080 | Single entry point |
| auth-service | 8081 | Users, login, JWT |
| report-service | 8082 | Citizen reports |
| incident-service | 8083 | Public incidents and statuses |
| organization-service | 8084 | Organizations and technicians |
| notification-service | 8085 | Notifications (WebFlux, SSE) |
| frontend | 3000 | React app |

Also: PostgreSQL (one database per service) and RabbitMQ.

## Run
    Copy-Item .env.example .env
    docker compose up --build -d
    Start-Process http://localhost:3000

## Demo accounts (password: Demo1234!)
- citizen1@demo.tn, citizen2@demo.tn (citizens)
- tt.admin@demo.tn (Tunisie Telecom administrator)
- tt.tech@demo.tn (technician)
- admin@demo.tn (platform admin)

## Event flow
report-service publishes ReportCreated, incident-service creates the incident
and publishes its own events, notification-service consumes them and pushes
notifications to the browser with SSE.
