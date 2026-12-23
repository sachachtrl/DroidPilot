import type { Report } from './report.ts';

interface Anomaly {
  check: string;
  detail: string;
  /** Paths in the newest report, usable in create_diagnostic_report. */
  sources: string[];
}

const HOT_BATTERY_CELSIUS = 45;
const LOW_STORAGE_PERCENT = 10;
const REPEATED_CRASHES = 3;
const DOMINANT_APP_PERCENT = 40;
const DOMINANT_APP_MILLIAMP_HOURS = 100;

const STORAGE_WINDOW_DAYS = 30;
const STORAGE_MIN_DAYS = 1;
const STORAGE_DROP_PERCENT = 20;

/** Below this level, the capacity estimated from the charge is too imprecise. */
const CAPACITY_MIN_LEVEL = 40;
const CAPACITY_SAMPLES = 3;
const CAPACITY_MIN_DAYS = 30;
const CAPACITY_DROP_PERCENT = 10;

const DAY = 86_400_000;

/** Applies fixed rules to the newest report, and to the trend of [history], which includes it. */
export function detectAnomalies(newest: Report, history: Report[]) {
  const anomalies: Anomaly[] = [];
  const normal: string[] = [];
  const notChecked: { check: string; reason: string }[] = [];

  const verdict = (check: string, found: boolean, detail: string, sources: string[]) => {
    if (found) anomalies.push({ check, detail, sources });
    else normal.push(`${check}: ${detail}`);
  };
  const skip = (check: string, ...values: unknown[]) =>
    notChecked.push({ check, reason: values.map(unknownReason).find((reason) => reason !== undefined) ?? 'unknown' });

  const { device, battery, network, batteryUsage, crashes } = newest.sections;

  const temperature = field(battery, 'temperatureCelsius');
  if (typeof temperature === 'number') {
    verdict(
      'Battery temperature',
      temperature >= HOT_BATTERY_CELSIUS,
      `${temperature} °C at export, limit ${HOT_BATTERY_CELSIUS} °C.`,
      ['battery/temperatureCelsius'],
    );
  } else skip('Battery temperature', temperature);

  const health = field(battery, 'health');
  if (typeof health === 'string') {
    verdict('Battery health', health !== 'good', `Android reports "${health}".`, ['battery/health']);
  } else skip('Battery health', health);

  const free = field(device, 'storageFreeBytes');
  const total = field(device, 'storageTotalBytes');
  if (typeof free === 'number' && typeof total === 'number' && total > 0) {
    const percent = (100 * free) / total;
    verdict(
      'Free storage',
      percent < LOW_STORAGE_PERCENT,
      `${percent.toFixed(1)}% free, limit ${LOW_STORAGE_PERCENT}%.`,
      ['device/storageFreeBytes', 'device/storageTotalBytes'],
    );
  } else skip('Free storage', free, total);

  const validated = field(network, 'internetValidated');
  if ('data' in network && !network.data.connected) {
    notChecked.push({ check: 'Internet access', reason: 'no active network at export' });
  } else if (typeof validated === 'boolean') {
    const portal = field(network, 'captivePortal') === true;
    verdict(
      'Internet access',
      !validated,
      validated
        ? 'Verified by Android on the active network.'
        : `Not verified by Android on the active network.${portal ? ' A sign-in page is required.' : ''}`,
      ['network/internetValidated'],
    );
  } else skip('Internet access', validated);

  if ('data' in crashes) {
    const byProcess = new Map<string, number>();
    for (const { process } of crashes.data) {
      if (typeof process === 'string') byProcess.set(process, (byProcess.get(process) ?? 0) + 1);
    }
    const repeated = [...byProcess].filter(([, count]) => count >= REPEATED_CRASHES);
    verdict(
      'Repeated crashes',
      repeated.length > 0,
      repeated.length > 0
        ? `${repeated.map(([process, count]) => `${process} (${count})`).join(', ')} in the current log.`
        : `No process crashed ${REPEATED_CRASHES} times or more in the current log.`,
      repeated.map(([process]) => `crashes/${crashes.data.findIndex((crash) => crash.process === process)}`),
    );
  } else skip('Repeated crashes', crashes);

  if ('data' in batteryUsage) {
    const sum = batteryUsage.data.reduce((result, app) => result + app.milliampHours, 0);
    const dominant = batteryUsage.data.filter(
      (app) =>
        app.milliampHours >= DOMINANT_APP_MILLIAMP_HOURS && (100 * app.milliampHours) / sum >= DOMINANT_APP_PERCENT,
    );
    verdict(
      'Battery use by one app',
      dominant.length > 0,
      dominant.length > 0
        ? dominant
            .map((app) => `${app.name}: ${Math.round((100 * app.milliampHours) / sum)}% of the consumption listed per app.`)
            .join(' ')
        : `No app uses both ${DOMINANT_APP_MILLIAMP_HOURS} mAh and ${DOMINANT_APP_PERCENT}% of the consumption listed per app.`,
      dominant.map((app) => `batteryUsage/${app.name}/milliampHours`),
    );
  } else skip('Battery use by one app', batteryUsage);

  storageTrend(newest, history, verdict, (reason) => notChecked.push({ check: 'Storage trend', reason }));
  capacityTrend(history, verdict, (reason) => notChecked.push({ check: 'Battery capacity trend', reason }));

  return {
    exportedAt: newest.exportedAt,
    reportsUsedForTrends: history.length,
    note:
      'Fixed rules. An anomaly is a value worth investigating, not proof of a fault, and a single reading may be temporary. ' +
      '"Normal" only means that the rule did not match.',
    anomalies,
    normal,
    notChecked,
  };
}

type Verdict = (check: string, found: boolean, detail: string, sources: string[]) => void;

function storageTrend(newest: Report, history: Report[], verdict: Verdict, skip: (reason: string) => void) {
  const free = (report: Report) => field(report.sections.device, 'storageFreeBytes');
  const now = free(newest);
  const total = field(newest.sections.device, 'storageTotalBytes');
  if (typeof now !== 'number' || typeof total !== 'number' || total <= 0) return skip('storage unknown');

  const reference = history.find((report) => {
    const days = daysBetween(report, newest);
    return days >= STORAGE_MIN_DAYS && days <= STORAGE_WINDOW_DAYS && typeof free(report) === 'number';
  });
  if (reference === undefined) {
    return skip(`needs an earlier report, ${STORAGE_MIN_DAYS} to ${STORAGE_WINDOW_DAYS} days old`);
  }
  const lost = (100 * ((free(reference) as number) - now)) / total;
  verdict(
    'Storage trend',
    lost >= STORAGE_DROP_PERCENT,
    `Free space changed by ${(-lost).toFixed(1)} points of the total in ${daysBetween(reference, newest).toFixed(1)} days, ` +
      `limit -${STORAGE_DROP_PERCENT}.`,
    ['device/storageFreeBytes'],
  );
}

/** Android does not give the capacity, so it is estimated from the charge and the level. */
function capacityTrend(history: Report[], verdict: Verdict, skip: (reason: string) => void) {
  const samples = history.flatMap((report) => {
    const level = field(report.sections.battery, 'levelPercent');
    const charge = field(report.sections.battery, 'remainingChargeMicroampHours');
    return typeof level === 'number' && typeof charge === 'number' && level >= CAPACITY_MIN_LEVEL
      ? [{ report, milliampHours: charge / level / 10 }]
      : [];
  });
  const first = samples.slice(0, CAPACITY_SAMPLES);
  const last = samples.slice(-CAPACITY_SAMPLES);
  if (samples.length < 2 * CAPACITY_SAMPLES || daysBetween(first[0]!.report, last.at(-1)!.report) < CAPACITY_MIN_DAYS) {
    return skip(
      `needs ${2 * CAPACITY_SAMPLES} reports with a battery level of ${CAPACITY_MIN_LEVEL}% or more, over ${CAPACITY_MIN_DAYS} days`,
    );
  }
  const before = median(first.map((sample) => sample.milliampHours));
  const after = median(last.map((sample) => sample.milliampHours));
  verdict(
    'Battery capacity trend',
    after < before * (1 - CAPACITY_DROP_PERCENT / 100),
    `Estimated from ${Math.round(before)} to ${Math.round(after)} mAh, limit -${CAPACITY_DROP_PERCENT}%.`,
    ['battery/remainingChargeMicroampHours', 'battery/levelPercent'],
  );
}

/** A value of a section, or the reason why it is unknown. */
function field(section: { data: object } | { unavailable: string }, name: string): unknown {
  return 'data' in section ? (section.data as Record<string, unknown>)[name] : section;
}

const unknownReason = (value: unknown): string | undefined =>
  typeof value === 'object' && value !== null && 'unavailable' in value ? String(value.unavailable) : undefined;

const daysBetween = (older: Report, newer: Report) =>
  (Date.parse(newer.exportedAt) - Date.parse(older.exportedAt)) / DAY;

const median = (values: number[]) => [...values].sort((a, b) => a - b)[Math.floor(values.length / 2)]!;

/** Earlier reports of the same model as [newest], and [newest] itself, oldest first. */
export function sameDevice(newest: Report, reports: Report[]): Report[] {
  const codename = (report: Report) => field(report.sections.device, 'codename');
  const known = codename(newest);
  if (typeof known !== 'string') return [newest];
  return reports
    .filter((report) => codename(report) === known && Date.parse(report.exportedAt) < Date.parse(newest.exportedAt))
    .sort((a, b) => Date.parse(a.exportedAt) - Date.parse(b.exportedAt))
    .concat(newest);
}
