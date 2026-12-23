import { ReportError, type Report } from './report.ts';

type Sections = Report['sections'];
type Apps = Extract<Sections['apps'], { data: unknown }>['data'];
type App = Apps[number];
type Crashes = Extract<Sections['crashes'], { data: unknown }>['data'];

interface Difference {
  field: string;
  before: unknown;
  after: unknown;
}

/** Long lists are cut, but the total is always given. */
const MAX_ITEMS = 100;

/** These vary all the time, so a difference is a measurement and not a change of the device. */
const MEASUREMENTS = new Set([
  'device/storageFreeBytes',
  'device/memoryAvailableBytes',
  'battery/levelPercent',
  'battery/status',
  'battery/powerSource',
  'battery/temperatureCelsius',
  'battery/voltageMillivolts',
  'battery/currentMicroamps',
  'battery/remainingChargeMicroampHours',
  'battery/cycleCount',
  'network/signalStrengthDbm',
]);

const DROIDPILOT = 'io.github.sachachtrl.droidpilot';

/** Lists the differences between two reports, whatever the order they are given in. */
export function compareReports(first: Report, second: Report) {
  const [older, newer] =
    Date.parse(first.exportedAt) <= Date.parse(second.exportedAt) ? [first, second] : [second, first];
  const changes: Difference[] = [];
  const measurements: Difference[] = [];
  const notComparable: Difference[] = [];

  for (const name of ['device', 'security', 'battery', 'network'] as const) {
    const before = older.sections[name];
    const after = newer.sections[name];
    if (!('data' in before) || !('data' in after)) {
      notComparable.push({ field: name, before: state(before), after: state(after) });
      continue;
    }
    const old: Record<string, unknown> = before.data;
    const current: Record<string, unknown> = after.data;
    for (const key of new Set([...Object.keys(old), ...Object.keys(current)])) {
      const difference = { field: `${name}/${key}`, before: old[key], after: current[key] };
      // Unknown on one side is not a change: the value may have been the same all along.
      if (isUnknown(difference.before) || isUnknown(difference.after)) {
        // The known value is left out: the user may have excluded it from the other report.
        notComparable.push({ ...difference, before: state(old[key]), after: state(current[key]) });
      } else if (!same(difference.before, difference.after)) {
        (MEASUREMENTS.has(difference.field) ? measurements : changes).push(difference);
      }
    }
  }

  return {
    older: { exportedAt: older.exportedAt, appVersion: older.appVersion },
    newer: { exportedAt: newer.exportedAt, appVersion: newer.appVersion },
    hoursBetween: Math.round((Date.parse(newer.exportedAt) - Date.parse(older.exportedAt)) / 360_000) / 10,
    warnings: warnings(older, newer),
    changes,
    apps: compareSection(older.sections.apps, newer.sections.apps, compareApps),
    newCrashes: compareSection(older.sections.crashes, newer.sections.crashes, newCrashes),
    measurements,
    notComparable,
    note:
      'Changes between two moments: what happened in between is not known. ' +
      'Battery consumption per app is not compared, because Android resets it. ' +
      'A change is not proof of a problem.',
  };
}

function warnings(older: Report, newer: Report): string[] {
  const result: string[] = [];
  const model = (report: Report) =>
    'data' in report.sections.device ? report.sections.device.data.codename : undefined;
  if (typeof model(older) === 'string' && typeof model(newer) === 'string' && model(older) !== model(newer)) {
    result.push('The reports come from different device models.');
  }
  // Reports do not name the Android user, but each user has its own installation of DroidPilot.
  const installed = (report: Report) =>
    'data' in report.sections.apps
      ? report.sections.apps.data.find((app) => app.packageName === DROIDPILOT)?.firstInstalledAt
      : undefined;
  if (installed(older) !== undefined && installed(newer) !== undefined && installed(older) !== installed(newer)) {
    result.push(
      'DroidPilot was reinstalled between the reports, or they come from different devices or user profiles. ' +
        'In that case the list of apps is not comparable.',
    );
  }
  return result;
}

function compareSection<T, R>(
  older: { data: T } | { unavailable: string },
  newer: { data: T } | { unavailable: string },
  compare: (older: T, newer: T) => R,
) {
  if ('data' in older && 'data' in newer) return compare(older.data, newer.data);
  return { notComparable: { before: state(older), after: state(newer) } };
}

function compareApps(older: Apps, newer: Apps) {
  const before = new Map(older.map((app) => [app.packageName, app]));
  const after = new Map(newer.map((app) => [app.packageName, app]));
  const kept = newer.flatMap((app) => {
    const old = before.get(app.packageName);
    return old === undefined ? [] : [{ old, app }];
  });
  const updated = kept.filter(({ old, app }) => old.versionCode !== app.versionCode);

  return {
    added: cut(newer.filter((app) => !before.has(app.packageName)).map(identity)),
    removed: cut(older.filter((app) => !after.has(app.packageName)).map(identity)),
    permissionChanges: cut(
      kept
        .map(({ old, app }) => ({ app, change: permissionChanges(old, app) }))
        .filter(({ change }) => Object.keys(change).length > 0)
        .map(({ app, change }) => ({ ...identity(app), ...change })),
    ),
    stateChanges: cut(
      kept.flatMap(({ old, app }) =>
        (['isEnabled', 'installedBy', 'targetSdk'] as const)
          .filter((field) => !isUnknown(old[field]) && !isUnknown(app[field]) && old[field] !== app[field])
          .map((field) => ({ packageName: app.packageName, field, before: old[field], after: app[field] })),
      ),
    ),
    updated: cut(
      updated
        .filter(({ app }) => !app.isSystem)
        .map(({ old, app }) => ({ ...identity(app), before: old.versionName, after: app.versionName })),
    ),
    systemAppsUpdated: updated.filter(({ app }) => app.isSystem).length,
  };
}

const identity = (app: App) => ({ packageName: app.packageName, label: app.label, isSystem: app.isSystem });

/** Only the kinds of change that happened are present. */
function permissionChanges(older: App, newer: App) {
  const old = older.permissions;
  const now = newer.permissions;
  const requested = ({ permissions: p }: App) => [
    ...p.sensitiveGranted,
    ...p.sensitiveNotGranted,
    ...p.otherGranted,
    ...p.otherNotGranted,
  ];
  const minus = (a: string[], b: string[]) => a.filter((name) => !b.includes(name));
  return Object.fromEntries(
    Object.entries({
      sensitiveNowGranted: minus(now.sensitiveGranted, old.sensitiveGranted),
      sensitiveNoLongerGranted: minus(old.sensitiveGranted, now.sensitiveGranted),
      newlyRequested: minus(requested(newer), requested(older)),
      noLongerRequested: minus(requested(older), requested(newer)),
    }).filter(([, names]) => names.length > 0),
  );
}

function newCrashes(older: Crashes, newer: Crashes) {
  return cut(newer.filter((crash) => !older.some((known) => same(known, crash))));
}

function cut<T>(items: T[]) {
  return { total: items.length, items: items.slice(0, MAX_ITEMS) };
}

const state = (value: unknown) => (isUnknown(value) ? (value ?? { unavailable: 'not_in_report' }) : 'available');

const isUnknown = (value: unknown) =>
  value === undefined || (typeof value === 'object' && value !== null && 'unavailable' in value);

/** The order of lists such as addresses has no meaning. */
function same(a: unknown, b: unknown): boolean {
  const text = (value: unknown) => JSON.stringify(Array.isArray(value) ? [...value].sort() : value);
  return text(a) === text(b);
}

/** Picks the two reports to compare: those named, or else the newest ones. */
export function choosePair(names: string[], older?: string, newer?: string): [string, string] {
  for (const name of [older, newer]) {
    if (name !== undefined && !names.includes(name)) {
      throw new ReportError(`No report named ${name}. Use list_reports to see the available ones.`);
    }
  }
  const second = newer ?? names.filter((name) => name !== older).at(-1);
  // Without a choice, the report just before the other one.
  const first = older ?? names.filter((name) => second !== undefined && name < second).at(-1);
  if (first === undefined || second === undefined) {
    throw new ReportError('Two reports are needed. Ask the user to export another one and keep both in the directory.');
  }
  if (first === second) throw new ReportError('Choose two different reports.');
  return [first, second];
}
