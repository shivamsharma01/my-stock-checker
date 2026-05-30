import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { StockApiService } from '../../services/stock-api.service';
import { CapabilityResponse, SymbolSuggestion } from '../../models/stock.models';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './home.component.html',
  styleUrl: './home.component.css',
})
export class HomeComponent {
  query = '';
  suggestions: SymbolSuggestion[] = [];
  capability: CapabilityResponse | null = null;
  loading = false;
  error = '';
  csvFile: File | null = null;
  uploadMessage = '';

  constructor(
    private readonly api: StockApiService,
    private readonly router: Router
  ) {}

  onQueryChange(): void {
    this.error = '';
    this.capability = null;
    if (this.query.trim().length < 2) {
      this.suggestions = [];
      return;
    }
    this.api.resolve(this.query.trim()).subscribe({
      next: (items) => (this.suggestions = items),
      error: () => (this.suggestions = []),
    });
  }

  selectSuggestion(item: SymbolSuggestion): void {
    this.query = item.symbol;
    this.suggestions = [];
    this.checkStock();
  }

  checkStock(): void {
    const symbol = this.query.trim();
    if (!symbol) {
      this.error = 'Enter a stock symbol';
      return;
    }
    this.loading = true;
    this.error = '';
    this.capability = null;
    this.uploadMessage = '';

    this.api.capability(symbol).subscribe({
      next: (cap) => {
        this.capability = cap;
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.error = err.error?.error ?? 'Failed to check stock capability';
      },
    });
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.csvFile = input.files?.[0] ?? null;
  }

  uploadCsv(): void {
    if (!this.capability || !this.csvFile) {
      return;
    }
    this.loading = true;
    this.api.uploadCsv(this.capability.symbol, this.csvFile).subscribe({
      next: (res) => {
        this.loading = false;
        this.uploadMessage = `Uploaded ${res.barCount} rows` +
          (res.errors.length ? ` (${res.errors.length} row warnings)` : '');
        this.api.capability(this.capability!.symbol).subscribe({
          next: (cap) => (this.capability = cap),
        });
      },
      error: (err) => {
        this.loading = false;
        this.error = err.error?.error ?? 'CSV upload failed';
      },
    });
  }

  goToAnalysis(): void {
    if (!this.capability) {
      return;
    }
    this.router.navigate(['/analysis', this.capability.symbol]);
  }
}
