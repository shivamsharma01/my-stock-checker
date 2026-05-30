import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import {
  BarsResponse,
  CapabilityResponse,
  CsvUploadResponse,
  MetricsResponse,
  PriceBinsResponse,
  RangeStatsResponse,
  SymbolSuggestion,
  TradeSimulationRequest,
  TradeSimulationResponse,
} from '../models/stock.models';

@Injectable({ providedIn: 'root' })
export class StockApiService {
  private readonly base = '/api';

  constructor(private readonly http: HttpClient) {}

  resolve(q: string): Observable<SymbolSuggestion[]> {
    return this.http.get<SymbolSuggestion[]>(`${this.base}/stocks/resolve`, {
      params: { q },
    });
  }

  capability(symbol: string): Observable<CapabilityResponse> {
    return this.http.get<CapabilityResponse>(`${this.base}/stocks/${encodeURIComponent(symbol)}/capability`);
  }

  bars(symbol: string, from: string, to: string): Observable<BarsResponse> {
    const params = new HttpParams().set('from', from).set('to', to);
    return this.http.get<BarsResponse>(`${this.base}/stocks/${encodeURIComponent(symbol)}/bars`, { params });
  }

  benchmarkBars(ticker: string, from: string, to: string): Observable<BarsResponse> {
    const params = new HttpParams().set('from', from).set('to', to);
    return this.http.get<BarsResponse>(`${this.base}/benchmark/${encodeURIComponent(ticker)}/bars`, { params });
  }

  uploadCsv(symbol: string, file: File): Observable<CsvUploadResponse> {
    const form = new FormData();
    form.append('file', file);
    return this.http.post<CsvUploadResponse>(
      `${this.base}/stocks/${encodeURIComponent(symbol)}/csv`,
      form
    );
  }

  rangeStats(symbol: string, from: string, to: string): Observable<RangeStatsResponse> {
    const params = new HttpParams().set('from', from).set('to', to);
    return this.http.get<RangeStatsResponse>(
      `${this.base}/stocks/${encodeURIComponent(symbol)}/range-stats`,
      { params }
    );
  }

  tradeSimulation(request: TradeSimulationRequest): Observable<TradeSimulationResponse> {
    return this.http.post<TradeSimulationResponse>(`${this.base}/stocks/trade-simulation`, request);
  }

  priceBins(symbol: string, from: string, to: string, binSize: number, basePrice?: number): Observable<PriceBinsResponse> {
    let params = new HttpParams().set('from', from).set('to', to).set('binSize', binSize);
    if (basePrice != null) {
      params = params.set('basePrice', basePrice);
    }
    return this.http.get<PriceBinsResponse>(
      `${this.base}/stocks/${encodeURIComponent(symbol)}/price-bins`,
      { params }
    );
  }

  metrics(symbol: string, from: string, to: string): Observable<MetricsResponse> {
    const params = new HttpParams().set('from', from).set('to', to);
    return this.http.get<MetricsResponse>(
      `${this.base}/stocks/${encodeURIComponent(symbol)}/metrics`,
      { params }
    );
  }
}
