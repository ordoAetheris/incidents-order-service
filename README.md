# incidents-order-service

Production Incidents Training — Order Service

## Quick Start

```bash
docker-compose up -d --build
# Подождать 30 сек (app startup + DB init)
./load.sh                    # подать нагрузку
open http://localhost:3000   # Grafana (auto-login)
```

## Что это

Обычный order-service: Spring Boot + PostgreSQL + Redis. На ветке `main` — всё работает.
Каждая ветка `incident/*` содержит один production-баг. Задача: найти и починить.

## Список инцидентов

См. [INCIDENTS.md](INCIDENTS.md)

## Стек

- Java 21, Spring Boot 3.4, Spring Data JPA, Spring Data Redis
- PostgreSQL 16, Redis 7
- Prometheus + Grafana + Loki (мониторинг)
- Micrometer (метрики)

## Диагностические инструменты

```bash
# Thread dump
docker exec order-service-app-1 jcmd 1 Thread.print

# Heap dump
docker exec order-service-app-1 jcmd 1 GC.heap_dump /tmp/heap.hprof
docker cp order-service-app-1:/tmp/heap.hprof ./heap.hprof

# GC logs
docker cp order-service-app-1:/tmp/gc.log ./gc.log

# Loki logs
# Grafana → Explore → Loki → {container=~".*app.*"}
```
