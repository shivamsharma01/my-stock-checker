# my-stock-checker

Indian stock (NSE/BSE) analysis tool built with **Spring Boot** and **Angular**. Enter a symbol to auto-fetch historical data via Yahoo Finance or upload a CSV, then run range stats, target/stop-loss simulation, charts, price bins, and metrics.

See [REQUIREMENTS.md](REQUIREMENTS.md) for the full feature spec and future roadmap.

## Prerequisites

- **JDK 17+**
- **Node.js** (LTS) and npm

## Production-style run (single port)

From the repo root:

```bash
chmod +x build.sh
./build.sh
cd backend
./mvnw spring-boot:run
```

Open **http://localhost:8080** (UI + API on the same origin).

## Development (hot reload)

```bash
# terminal 1
cd backend && ./mvnw spring-boot:run

# terminal 2
cd frontend && npm install && npm start
```

Open **http://localhost:4200**. `ng serve` proxies `/api` to **8080** via `frontend/proxy.conf.json`.

## Project layout

- [`backend/`](backend/) — Spring Boot REST API, serves built UI from `classpath:/static/`
- [`frontend/`](frontend/) — Angular SPA
- [`build.sh`](build.sh) — `ng build` + copy `dist/frontend/browser/*` → static resources
- [`REQUIREMENTS.md`](REQUIREMENTS.md) — MVP scope, CSV format, future features

## API overview

All endpoints are under `/api`:

| Method | Path | Purpose |
|--------|------|---------|
| GET | `/api/stocks/resolve?q=` | Symbol suggestions |
| GET | `/api/stocks/{symbol}/capability` | Auto-fetch vs CSV required |
| GET | `/api/stocks/{symbol}/bars?from=&to=` | OHLCV series |
| POST | `/api/stocks/{symbol}/csv` | CSV upload |
| GET | `/api/stocks/{symbol}/range-stats?from=&to=` | High/low + return |
| POST | `/api/stocks/trade-simulation` | Target/stop-loss simulation |
| GET | `/api/stocks/{symbol}/price-bins?from=&to=&binSize=` | Price histogram |
| GET | `/api/stocks/{symbol}/metrics?from=&to=` | CAGR, drawdown, volatility |
| GET | `/api/benchmark/^NSEI/bars?from=&to=` | NIFTY 50 benchmark |

## Data sources

- **Primary**: Yahoo Finance unofficial chart API (NSE `.NS`, BSE `.BO`)
- **Fallback**: User-provided CSV (see REQUIREMENTS.md for format)

Not financial advice. Yahoo data may be adjusted for splits/dividends.
