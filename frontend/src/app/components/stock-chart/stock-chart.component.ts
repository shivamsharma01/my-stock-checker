import {
  AfterViewInit,
  Component,
  ElementRef,
  Input,
  OnChanges,
  OnDestroy,
  SimpleChanges,
  ViewChild,
} from '@angular/core';
import { Chart, ChartConfiguration, registerables } from 'chart.js';
import { StockBar } from '../../models/stock.models';

Chart.register(...registerables);

@Component({
  selector: 'app-stock-chart',
  standalone: true,
  template: '<div class="chart-wrap"><canvas #canvas></canvas></div>',
  styles: [`
    .chart-wrap {
      position: relative;
      height: 360px;
      width: 100%;
    }
  `],
})
export class StockChartComponent implements AfterViewInit, OnChanges, OnDestroy {
  @ViewChild('canvas') canvasRef!: ElementRef<HTMLCanvasElement>;

  @Input() bars: StockBar[] = [];
  @Input() benchmarkBars: StockBar[] = [];
  @Input() showBenchmark = false;
  @Input() mode: 'price' | 'bins' = 'price';
  @Input() binLabels: string[] = [];
  @Input() binCounts: number[] = [];

  private chart: Chart | null = null;

  ngAfterViewInit(): void {
    this.render();
  }

  ngOnChanges(_changes: SimpleChanges): void {
    this.render();
  }

  ngOnDestroy(): void {
    this.chart?.destroy();
  }

  private render(): void {
    if (!this.canvasRef?.nativeElement) {
      return;
    }
    this.chart?.destroy();

    const config = this.mode === 'bins' ? this.binChartConfig() : this.priceChartConfig();
    this.chart = new Chart(this.canvasRef.nativeElement, config);
  }

  private priceChartConfig(): ChartConfiguration {
    const labels = this.bars.map((b) => b.date);
    const closes = this.bars.map((b) => b.close);
    const volumes = this.bars.map((b) => b.volume);

    const datasets: ChartConfiguration['data']['datasets'] = [
      {
        label: 'Close',
        data: closes,
        borderColor: '#3b82f6',
        backgroundColor: 'rgba(59, 130, 246, 0.1)',
        yAxisID: 'y',
        tension: 0.15,
        pointRadius: 0,
      },
      {
        label: 'Volume',
        data: volumes,
        type: 'bar',
        backgroundColor: 'rgba(139, 156, 179, 0.35)',
        yAxisID: 'y1',
      },
    ];

    if (this.showBenchmark && this.benchmarkBars.length > 0) {
      const benchMap = new Map(this.benchmarkBars.map((b) => [b.date, b.close]));
      const firstBench = this.benchmarkBars[0]?.close ?? 1;
      const firstStock = this.bars[0]?.close ?? 1;
      const normalized = this.bars.map((b) => {
        const benchClose = benchMap.get(b.date);
        if (!benchClose) {
          return null;
        }
        return (benchClose / firstBench) * firstStock;
      });
      datasets.push({
        label: 'NIFTY 50 (normalized)',
        data: normalized,
        borderColor: '#22c55e',
        borderDash: [6, 4],
        yAxisID: 'y',
        tension: 0.15,
        pointRadius: 0,
      });
    }

    return {
      type: 'line',
      data: { labels, datasets },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        interaction: { mode: 'index', intersect: false },
        scales: {
          y: {
            position: 'left',
            ticks: { color: '#8b9cb3' },
            grid: { color: '#334155' },
          },
          y1: {
            position: 'right',
            grid: { drawOnChartArea: false },
            ticks: { color: '#8b9cb3' },
          },
          x: {
            ticks: { color: '#8b9cb3', maxTicksLimit: 10 },
            grid: { color: '#334155' },
          },
        },
        plugins: {
          legend: { labels: { color: '#e8edf4' } },
        },
      },
    };
  }

  private binChartConfig(): ChartConfiguration {
    return {
      type: 'bar',
      data: {
        labels: this.binLabels,
        datasets: [{
          label: 'Trading days',
          data: this.binCounts,
          backgroundColor: '#6366f1',
        }],
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        scales: {
          y: {
            beginAtZero: true,
            ticks: { color: '#8b9cb3', stepSize: 1 },
            grid: { color: '#334155' },
          },
          x: {
            ticks: { color: '#8b9cb3', maxRotation: 45, minRotation: 45 },
            grid: { color: '#334155' },
          },
        },
        plugins: {
          legend: { labels: { color: '#e8edf4' } },
        },
      },
    };
  }
}
