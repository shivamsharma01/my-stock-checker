import { CommonModule } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { StockChartComponent } from '../../components/stock-chart/stock-chart.component';
import {
  BarsResponse,
  MetricsResponse,
  PriceBinsResponse,
  RangeStatsResponse,
  TradeSimulationResponse,
} from '../../models/stock.models';
import { StockApiService } from '../../services/stock-api.service';

type Tab = 'range' | 'trade' | 'charts' | 'bins' | 'metrics';

@Component({
  selector: 'app-analysis',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, StockChartComponent],
  templateUrl: './analysis.component.html',
  styleUrl: './analysis.component.css',
})
export class AnalysisComponent implements OnInit {
  symbol = '';
  activeTab: Tab = 'range';
  fromDate = '';
  toDate = '';
  loading = false;
  error = '';

  bars: BarsResponse | null = null;
  benchmarkBars: BarsResponse | null = null;
  showBenchmark = true;

  rangeStats: RangeStatsResponse | null = null;
  tradeResult: TradeSimulationResponse | null = null;
  bins: PriceBinsResponse | null = null;
  metrics: MetricsResponse | null = null;

  binSize = 10;
  buyDate = '';
  buyPrice = 0;
  targetPrice = 0;
  stopLossPrice = 0;

  constructor(
    private readonly route: ActivatedRoute,
    private readonly api: StockApiService
  ) {}

  ngOnInit(): void {
    this.symbol = this.route.snapshot.paramMap.get('symbol') ?? '';
    const today = new Date();
    const yearAgo = new Date(today);
    yearAgo.setFullYear(today.getFullYear() - 1);
    this.toDate = this.formatDate(today);
    this.fromDate = this.formatDate(yearAgo);
    this.buyDate = this.fromDate;
    this.loadAll();
  }

  setTab(tab: Tab): void {
    this.activeTab = tab;
  }

  loadAll(): void {
    if (!this.symbol) {
      return;
    }
    this.loading = true;
    this.error = '';

    forkJoin({
      bars: this.api.bars(this.symbol, this.fromDate, this.toDate),
      benchmark: this.api.benchmarkBars('^NSEI', this.fromDate, this.toDate),
      rangeStats: this.api.rangeStats(this.symbol, this.fromDate, this.toDate),
      bins: this.api.priceBins(this.symbol, this.fromDate, this.toDate, this.binSize),
      metrics: this.api.metrics(this.symbol, this.fromDate, this.toDate),
    }).subscribe({
      next: (res) => {
        this.bars = res.bars;
        this.benchmarkBars = res.benchmark;
        this.rangeStats = res.rangeStats;
        this.bins = res.bins;
        this.metrics = res.metrics;
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.error = err.error?.error ?? 'Failed to load analysis data';
      },
    });
  }

  runTradeSimulation(): void {
    this.loading = true;
    this.error = '';
    this.api.tradeSimulation({
      symbol: this.symbol,
      buyDate: this.buyDate,
      buyPrice: this.buyPrice,
      targetPrice: this.targetPrice,
      stopLossPrice: this.stopLossPrice,
    }).subscribe({
      next: (res) => {
        this.tradeResult = res;
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.error = err.error?.error ?? 'Trade simulation failed';
      },
    });
  }

  reloadBins(): void {
    this.api.priceBins(this.symbol, this.fromDate, this.toDate, this.binSize).subscribe({
      next: (res) => (this.bins = res),
      error: (err) => (this.error = err.error?.error ?? 'Failed to load bins'),
    });
  }

  binLabels(): string[] {
    return (this.bins?.bins ?? []).map((b) => `${b.rangeStart}-${b.rangeEnd}`);
  }

  binCounts(): number[] {
    return (this.bins?.bins ?? []).map((b) => b.tradingDays);
  }

  outcomeClass(outcome: string): string {
    if (outcome === 'TARGET_HIT') return 'ok-text';
    if (outcome === 'STOP_LOSS_HIT') return 'danger-text';
    return 'warn-text';
  }

  private formatDate(d: Date): string {
    return d.toISOString().slice(0, 10);
  }
}
