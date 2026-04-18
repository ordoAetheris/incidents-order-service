# Order Service — Production Incidents

## Как работать

1. `git checkout incident/<name>` — переключиться на ветку с багом
2. `docker-compose up -d --build` — собрать и запустить
3. `./load.sh` — подать нагрузку
4. Открыть Grafana: http://localhost:3000 → dashboard "Order Service — RED + JVM"
5. Наблюдать проблему на графиках
6. Диагностировать (thread dump, heap dump, GC logs, Loki logs)
7. Починить код в `app/src/`
8. `docker-compose up -d --build` → `./load.sh` → проверить что проблема ушла

## Инциденты

| # | Ветка | Симптом | Сложность | Инструмент |
|---|-------|---------|-----------|-----------|
| 01 | `incident/01-cache-stampede` | p99 spike каждые 5 мин | ★★☆ | Thread dump, Grafana latency |
| 02 | `incident/02-connection-leak` | Таймауты через 20 мин | ★★☆ | HikariCP metrics, thread dump |
| 03 | `incident/03-n-plus-one` | /reports p99 = 10s | ★☆☆ | SQL logs, Grafana latency |
| 04 | `incident/04-mdc-leak` | Heap растёт +30MB/час | ★★★ | Heap dump, MAT |
| 05 | `incident/05-gc-storm` | Full GC каждые 30 сек | ★★☆ | GC logs, Grafana GC panel |
| 06 | `incident/06-thread-exhaustion` | Все endpoints 503 | ★★☆ | Thread dump, Tomcat metrics |
| 07 | `incident/07-missing-index` | /orders/user p99 растёт с данными | ★☆☆ | EXPLAIN, Grafana latency |
| 08 | `incident/08-transaction-leak` | Pool exhausted через 10 мин | ★★★ | HikariCP metrics, code review |

## Инфраструктура

- **App:** http://localhost:8080
- **Grafana:** http://localhost:3000 (auto-login, no password)
- **Prometheus:** http://localhost:9090
- **Loki:** http://localhost:3100 (через Grafana Explore)
- **PostgreSQL:** localhost:5432 (postgres/postgres)
- **Redis:** localhost:6379
