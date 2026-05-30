# my-stock-checker — Requirements

## Overview

Web app for analyzing **Indian stocks (NSE/BSE)**. User enters a symbol; the app decides whether multi-year historical data can be fetched automatically or whether a CSV upload is required.

---

## MVP (implemented)

### 1. Stock lookup and data capability

- **Input**: Symbol or partial name (e.g. `RELIANCE`, `TCS`, `SBIN`)
- **Normalization**: NSE → `{SYMBOL}.NS`, BSE → `{SYMBOL}.BO` (Yahoo Finance tickers)
- **Probe**: Fetch a short range from Yahoo; if OHLCV exists with ≥1 year span → **auto-fetch**; else → **CSV required**
- **Response fields**: `dataSource` (`YAHOO` | `CSV`), `exchange`, `yahooTicker`, `availableFrom`, `availableTo`, `barCount`, `message`

### 2. High / low over a date range

- **Inputs**: symbol, `fromDate`, `toDate`
- **Outputs**: highest high (+ date), lowest low (+ date), period open/close, total return %

### 3. Target / stop-loss trade simulation

- **Inputs**: symbol, `buyDate`, `buyPrice`, `targetPrice`, `stopLossPrice`
- **Logic**: Scan each trading day **after** buy date using daily High/Low
- **Same-day rule**: **Stop-loss checked before target** (conservative). If both could trigger on the same day, stop-loss wins.
- **Outcomes**: `TARGET_HIT` | `STOP_LOSS_HIT` | `NEITHER` (still open at end of data)
- **Also reports**: hit date, days held, max favorable/adverse excursion, unrealized P&L if open

### 4. Visual performance + volume

- Line chart (Close) + volume bar chart
- Optional NIFTY 50 (`^NSEI`) normalized benchmark overlay
- Date range synced with other tools

### 5. Price-range bins (histogram)

- **Inputs**: `binSize` (e.g. 10), optional `basePrice` (default: period low rounded down to bin boundary)
- **Buckets**: `[x, x+binSize)`, `[x+binSize, x+2*binSize)`, …
- **Metric**: Number of **trading days** with Close in each bin

### 6. Additional MVP analytics

- **CAGR** and simple period return
- **Max drawdown** (% and peak/trough dates)
- **Volatility** (annualized std dev of daily log returns)
- **Volume stats**: average volume, top 5 volume spike days

---

## CSV fallback contract

Required columns (case-insensitive headers):

```csv
Date,Open,High,Low,Close,Volume
2020-01-02,100.5,105.0,99.0,103.2,1234567
```

- **Date formats**: `yyyy-MM-dd`, `dd-MM-yyyy`, `dd/MM/yyyy`
- Upload stored in **in-memory cache** keyed by symbol (MVP; no database)
- Row-level validation errors returned on bad uploads

---

## Data source limitations

| Source | Pros | Cons |
|--------|------|------|
| Yahoo Finance (unofficial) | Free, multi-year for most NSE `.NS` symbols | Unofficial API; may break; split/dividend adjusted by default |
| User CSV | Accurate for your broker/NSE export | Manual effort |

- No free **official** NSE/BSE multi-year EOD API for arbitrary Java integration
- BSE `.BO` coverage on Yahoo is spottier than NSE
- When Yahoo fails (delisted, illiquid, wrong symbol): upload CSV from NSE bhavcopy, broker export, or spreadsheet

---

## Trade simulation rules (detailed)

For each bar where `date > buyDate`:

1. If `low <= stopLossPrice` → **STOP_LOSS_HIT** on that date (exit)
2. Else if `high >= targetPrice` → **TARGET_HIT** on that date (exit)
3. Else continue to next day

If neither level is touched before data ends → **NEITHER** with unrealized P&L using last close.

**Note**: Without intraday tick data, same-day ordering is an assumption. The conservative stop-first rule avoids overstating wins.

---

## Future roadmap (not in MVP)

### User-requested

1. **Portfolio database** — Store symbol, quantity, buy price, buy date; dashboard for overall P&L and per-holding profit/loss
2. **AI stock comparisons** — Natural-language comparison of 2+ stocks (returns, volatility, drawdown, correlation)
3. **AI buy/hold/skip suggestions** — Advisory assistant with clear disclaimers (not financial advice)

### Suggested additions

4. **Watchlists and price alerts** — Notify when price approaches target/stop
5. **Tax helper** — STCG/LTCG classification for Indian holdings
6. **Corporate actions** — Splits, dividends from NSE corporate data
7. **Strategy backtesting** — MA crossover, RSI, etc.
8. **Portfolio correlation matrix** — Multi-stock risk view
9. **Export reports** — PDF/CSV of analysis runs
10. **Paid data vendor adapter** — TrueData / Global Datafeeds behind config flag for production-grade EOD

---

## Out of scope (MVP)

- User accounts / authentication
- Real-time intraday data
- Paid exchange vendor integrations
- AI features (documented only above)
