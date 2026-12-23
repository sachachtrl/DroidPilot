import { readdir, readFile, stat } from 'node:fs/promises';
import { join } from 'node:path';
import * as z from 'zod/v4';

/** Mirrors ReportExporter.kt. Bump formatVersion on both sides for any incompatible change. */
const FORMAT_VERSION = 1;
const MAX_BYTES = 20 * 1024 * 1024;
const MAX_HISTORY = 60;
const FILE_NAME = /^droidpilot-report-.*\.json$/;

const unavailable = z.object({ unavailable: z.string(), detail: z.string().optional() });
const reading = <T extends z.ZodType>(value: T) => z.union([value, unavailable]);
const section = <T extends z.ZodType>(data: T) =>
  z.union([z.object({ collectedAt: z.iso.datetime(), data }), unavailable]);

const text = reading(z.string());
const number = reading(z.number());
const flag = reading(z.boolean());
const texts = reading(z.array(z.string()));

const app = z.object({
  packageName: z.string(),
  label: z.string(),
  versionName: text,
  versionCode: z.number(),
  targetSdk: z.number(),
  isSystem: z.boolean(),
  isEnabled: z.boolean(),
  installedBy: text,
  firstInstalledAt: z.string(),
  lastUpdatedAt: z.string(),
  permissions: z.object({
    sensitiveGranted: z.array(z.string()),
    sensitiveNotGranted: z.array(z.string()),
    otherGranted: z.array(z.string()),
    otherNotGranted: z.array(z.string()),
  }),
});

const reportSchema = z.object({
  format: z.literal('droidpilot-report'),
  formatVersion: z.literal(FORMAT_VERSION),
  appVersion: z.string(),
  exportedAt: z.iso.datetime(),
  sections: z.object({
    device: section(
      z.object({
        manufacturer: text,
        brand: text,
        model: text,
        codename: text,
        androidVersion: text,
        apiLevel: number,
        securityPatch: text,
        buildNumber: text,
        buildFingerprint: text,
        kernelVersion: text,
        socManufacturer: text,
        socModel: text,
        supportedAbis: texts,
        processorCount: number,
        storageTotalBytes: number,
        storageFreeBytes: number,
        memoryTotalBytes: number,
        memoryAvailableBytes: number,
      }),
    ),
    // Absent from reports made before 0.5.0.
    security: section(
      z.object({
        developerOptions: flag,
        usbDebugging: flag,
        screenLock: flag,
        storageEncrypted: flag,
      }),
    ).default({ unavailable: 'not_in_report' }),
    apps: section(z.array(app)),
    battery: section(
      z.object({
        levelPercent: number,
        status: text,
        powerSource: text,
        health: text,
        temperatureCelsius: number,
        voltageMillivolts: number,
        currentMicroamps: number,
        remainingChargeMicroampHours: number,
        cycleCount: number,
        technology: text,
      }),
    ),
    network: section(
      z.union([
        z.object({ connected: z.literal(false) }),
        z.object({
          connected: z.literal(true),
          transports: texts,
          internetValidated: flag,
          captivePortal: flag,
          metered: flag,
          signalStrengthDbm: number,
          mtu: number,
          privateDnsActive: flag,
          interfaceName: text,
          addresses: texts,
          gateways: texts,
          dnsServers: texts,
          privateDnsServerName: text,
        }),
      ]),
    ),
    batteryUsage: section(
      z.array(z.object({ name: z.string(), uid: z.number(), milliampHours: z.number() })),
    ),
    crashes: section(
      z.array(
        z.object({
          time: z.string(),
          process: text,
          kind: z.enum(['java', 'native']),
          summary: z.string(),
        }),
      ),
    ),
  }),
});

export type Report = z.infer<typeof reportSchema>;
export type SectionName = keyof Report['sections'];

/** A problem the user can fix. Its message is safe to show to the agent. */
export class ReportError extends Error {}

/** Loads the newest report of a directory, or the given file. Read on every call, never cached. */
export async function loadReport(path: string): Promise<{ file: string; report: Report }> {
  return readReport(await locate(path));
}

/** Loads one report by its file name, as given by listReports. */
export async function loadNamedReport(directory: string, name: string): Promise<Report> {
  return (await readReport(join(directory, name))).report;
}

/** Names of the reports of a directory, oldest first: the app puts the export time in the name. */
export async function listReports(path: string): Promise<string[]> {
  const info = await stat(path).catch(() => {
    throw new ReportError(`Path not found: ${path}`);
  });
  if (info.isFile()) {
    throw new ReportError('The server was started with a single report. Start it with a directory to use several.');
  }
  return (await readdir(path)).filter((name) => FILE_NAME.test(name)).sort();
}

/** Loads the most recent reports, oldest first. Unreadable files are counted instead of failing. */
export async function loadHistory(path: string): Promise<{ reports: Report[]; unreadable: number }> {
  if (await isFile(path)) return { reports: [], unreadable: 0 };
  const reports: Report[] = [];
  let unreadable = 0;
  for (const name of (await listReports(path)).slice(-MAX_HISTORY)) {
    try {
      reports.push(await loadNamedReport(path, name));
    } catch (error) {
      if (!(error instanceof ReportError)) throw error;
      unreadable++;
    }
  }
  return { reports, unreadable };
}

const isFile = (path: string) => stat(path).then((info) => info.isFile(), () => false);

async function readReport(file: string): Promise<{ file: string; report: Report }> {
  const { size } = await stat(file);
  if (size > MAX_BYTES) throw new ReportError(`The report is larger than ${MAX_BYTES} bytes: ${file}`);

  let json: unknown;
  try {
    json = JSON.parse(await readFile(file, 'utf8'));
  } catch (error) {
    if (error instanceof SyntaxError) {
      throw new ReportError(`Not valid JSON, the copy may be incomplete: ${file}`);
    }
    throw error;
  }

  const version = z.object({ formatVersion: z.number() }).safeParse(json);
  if (version.success && version.data.formatVersion !== FORMAT_VERSION) {
    throw new ReportError(
      `Report format ${version.data.formatVersion} is not supported, expected ${FORMAT_VERSION}. ` +
        'Use matching versions of the DroidPilot app and server.',
    );
  }
  const result = reportSchema.safeParse(json);
  if (!result.success) {
    throw new ReportError(`Not a valid DroidPilot report: ${file}\n${z.prettifyError(result.error)}`);
  }
  return { file, report: result.data };
}

async function locate(path: string): Promise<string> {
  if (await isFile(path)) return path;
  const newest = (await listReports(path)).at(-1);
  if (newest === undefined) {
    throw new ReportError(
      `No droidpilot-report-*.json file in ${path}. ` +
        'Ask the user to create a report in the DroidPilot app and copy it there.',
    );
  }
  return join(path, newest);
}
