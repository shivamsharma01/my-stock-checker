export interface SymbolSuggestion {
  symbol: string;
  companyName: string;
  exchange: string;
  yahooTicker: string;
}

export interface CapabilityResponse {
  symbol: string;
  yahooTicker: string;
  exchange: string;
  dataSource: 'YAHOO' | 'CSV';
  autoFetchAvailable: boolean;
  availableFrom: string | null;
  availableTo: string | null;
  barCount: number;
  message: string;
}

export interface StockBar {
  date: string;
  open: number;
  high: number;
  low: number;
  close: number;
  volume: number;
}

export interface BarsResponse {
  symbol: string;
  yahooTicker: string;
  bars: StockBar[];
}

export interface RangeStatsResponse {
  symbol: string;
  fromDate: string;
  toDate: string;
  highestHigh: number;
  highestHighDate: string;
  lowestLow: number;
  lowestLowDate: string;
  periodOpen: number;
  periodClose: number;
  totalReturnPercent: number;
}

export interface TradeSimulationRequest {
  symbol: string;
  buyDate: string;
  buyPrice: number;
  targetPrice: number;
  stopLossPrice: number;
}

export interface TradeSimulationResponse {
  symbol: string;
  buyDate: string;
  buyPrice: number;
  targetPrice: number;
  stopLossPrice: number;
  outcome: 'TARGET_HIT' | 'STOP_LOSS_HIT' | 'NEITHER';
  outcomeDate: string | null;
  daysHeld: number;
  maxFavorableExcursion: number;
  maxAdverseExcursion: number;
  unrealizedPnlPercent: number | null;
}

export interface PriceBin {
  rangeStart: number;
  rangeEnd: number;
  tradingDays: number;
}

export interface PriceBinsResponse {
  symbol: string;
  fromDate: string;
  toDate: string;
  binSize: number;
  basePrice: number;
  bins: PriceBin[];
}

export interface VolumeSpikeDay {
  date: string;
  volume: number;
  close: number;
}

export interface MetricsResponse {
  symbol: string;
  fromDate: string;
  toDate: string;
  periodReturnPercent: number;
  cagrPercent: number;
  maxDrawdownPercent: number;
  drawdownPeakDate: string;
  drawdownTroughDate: string;
  volatilityPercent: number;
  averageVolume: number;
  topVolumeDays: VolumeSpikeDay[];
}

export interface CsvUploadResponse {
  symbol: string;
  barCount: number;
  errors: string[];
}
