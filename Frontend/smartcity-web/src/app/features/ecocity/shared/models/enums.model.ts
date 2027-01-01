export enum Indicator {
  PM2_5 = 'PM2_5',
  PM10 = 'PM10',
  NO2 = 'NO2',
  CO2 = 'CO2',
  NOISE_DB = 'NOISE_DB'
}

export enum StationStatus {
  ACTIVE = 'ACTIVE',
  INACTIVE = 'INACTIVE',
  OFFLINE = 'OFFLINE'
}

export enum MeasurementQuality {
  VALID = 'VALID',
  SUSPECT = 'SUSPECT',
  INVALID = 'INVALID'
}

export enum AlertSeverity {
  LOW = 'LOW',
  MEDIUM = 'MEDIUM',
  HIGH = 'HIGH'
}

export enum ThresholdDirection {
  ABOVE = 'ABOVE',
  BELOW = 'BELOW'
}

export enum AlertStatus {
  OPEN = 'OPEN',
  ACKNOWLEDGED = 'ACKNOWLEDGED',
  RESOLVED = 'RESOLVED'
}
