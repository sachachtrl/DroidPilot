import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { copyFileSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { after, test } from 'node:test';
import { fileURLToPath } from 'node:url';
import { Client } from '@modelcontextprotocol/client';
import { StdioClientTransport } from '@modelcontextprotocol/client/stdio';

const SERVER = fileURLToPath(new URL('../dist/index.js', import.meta.url));
const FIXTURES = fileURLToPath(new URL('../../tests/fixtures', import.meta.url));
const REPORT = join(FIXTURES, 'droidpilot-report-20261223-080000.json');

const directory = mkdtempSync(join(tmpdir(), 'droidpilot-'));
after(() => rmSync(directory, { recursive: true }));

/** Starts the built server as an agent would, and calls tools over stdio. */
async function withServer(
  path: string,
  use: (call: (name: string, args?: Record<string, unknown>) => Promise<any>, client: Client) => Promise<void>,
) {
  const client = new Client({ name: 'test', version: '1' });
  await client.connect(new StdioClientTransport({ command: process.execPath, args: [SERVER, path] }));
  try {
    await use(async (name, args = {}) => {
      const result = await client.callTool({ name, arguments: args });
      const content = result.content[0];
      assert.ok(content?.type === 'text');
      if (result.isError) return { error: content.text };
      return content.text.startsWith('{') ? JSON.parse(content.text) : content.text;
    }, client);
  } finally {
    await client.close();
  }
}

test('every tool is declared read-only', () =>
  withServer(FIXTURES, async (_, client) => {
    const { tools } = await client.listTools();
    assert.deepEqual(tools.map((tool) => tool.name).sort(), [
      'compare_reports',
      'create_diagnostic_report',
      'detect_anomalies',
      'get_app_permissions',
      'get_battery_stats',
      'get_battery_usage',
      'get_device_info',
      'get_network_info',
      'get_recent_crashes',
      'get_report_info',
      'get_security_status',
      'list_installed_apps',
      'list_reports',
      'run_security_audit',
    ]);
    assert.ok(tools.every((tool) => tool.annotations?.readOnlyHint));
  }));

test('sections are returned with their unavailable values', () =>
  withServer(FIXTURES, async (call) => {
    const { sections } = JSON.parse(readFileSync(REPORT, 'utf8'));
    assert.deepEqual(await call('get_device_info'), sections.device);
    assert.deepEqual(await call('get_security_status'), sections.security);
    assert.deepEqual(await call('get_battery_stats'), sections.battery);
    assert.deepEqual(await call('get_battery_usage'), sections.batteryUsage);
    assert.deepEqual(await call('get_network_info'), sections.network);
    assert.deepEqual(await call('get_recent_crashes'), { unavailable: 'excluded_by_user' });
    const info = await call('get_report_info');
    assert.equal(info.file, REPORT);
    assert.deepEqual(info.sections.crashes, { unavailable: 'excluded_by_user' });
  }));

test('apps can be filtered, sorted and paged', () =>
  withServer(FIXTURES, async (call) => {
    const names = async (args: Record<string, unknown>) =>
      (await call('list_installed_apps', args)).apps.map((app: { label: string }) => app.label);

    assert.deepEqual(await names({}), ['Maps']);
    assert.deepEqual(await names({ includeSystem: true, sortBy: 'sensitivePermissions' }), ['Maps', 'Settings']);
    assert.deepEqual(await names({ includeSystem: true, query: 'ANDROID.SETT' }), ['Settings']);
    assert.deepEqual(await names({ includeSystem: true, limit: 1, offset: 1 }), ['Settings']);
  }));

test('one app shows its permissions, an unknown app is an error', () =>
  withServer(FIXTURES, async (call) => {
    const { app } = await call('get_app_permissions', { packageName: 'org.example.maps' });
    assert.deepEqual(app.permissions.sensitiveNotGranted, ['android.permission.CAMERA']);
    assert.match((await call('get_app_permissions', { packageName: 'missing' })).error, /No app named missing/);
  }));

test('the security audit separates findings from what it could not check', () =>
  withServer(FIXTURES, async (call) => {
    const { findings, notChecked } = await call('run_security_audit');
    const level = (check: string) => findings.find((finding: { check: string }) => finding.check === check)?.level;

    assert.equal(level('Security patch age'), 'ok');
    assert.equal(level('USB debugging'), 'recommendation');
    assert.equal(level('Developer options'), 'information');
    assert.equal(level('Screen lock'), 'recommendation');
    assert.equal(level('Storage encryption'), undefined);
    assert.ok(notChecked.some((item: { check: string }) => item.check === 'Storage encryption'));
    assert.equal(level('Apps with access to: precise location'), 'information');
    // Requested but not granted, so it must not be reported as access.
    assert.equal(level('Apps with access to: camera'), undefined);
    assert.ok(!JSON.stringify(findings).includes('com.android.settings'));
  }));

test('a report made before 0.5.0 is still read', () => {
  const old = mkdtempSync(join(directory, 'old-'));
  const report = JSON.parse(readFileSync(REPORT, 'utf8'));
  delete report.sections.security;
  report.exportedAt = '2027-06-01T00:00:00Z';
  writeFileSync(join(old, 'droidpilot-report-1.json'), JSON.stringify(report));
  return withServer(old, async (call) => {
    assert.deepEqual(await call('get_security_status'), { unavailable: 'not_in_report' });
    const { findings, notChecked } = await call('run_security_audit');
    assert.deepEqual([findings[0].check, findings[0].level], ['Security patch age', 'recommendation']);
    assert.ok(notChecked.some((item: { reason: string }) => item.reason === 'not_in_report'));
  });
});

const DIAGNOSIS = {
  problem: 'The phone is slow',
  summary: 'Little memory is available.',
  observations: [
    { statement: 'Memory available', source: 'device/memoryAvailableBytes' },
    { statement: 'Target of Maps', source: 'apps/org.example.maps/targetSdk' },
  ],
  anomalies: [{ statement: 'Usage of Maps', sources: ['batteryUsage/Maps/milliampHours'] }],
  explanation: 'A hypothesis.',
  confidence: { level: 'low', reason: 'One snapshot.' },
  nextSteps: ['Export again later.'],
  missingInformation: ['Memory per app'],
};

test('a diagnosis shows the real values and what is missing', () =>
  withServer(FIXTURES, async (call) => {
    const text = await call('create_diagnostic_report', DIAGNOSIS);
    assert.match(text, /Memory available \(`device\/memoryAvailableBytes` = `25`\)/);
    assert.match(text, /`apps\/org\.example\.maps\/targetSdk` = `37`/);
    assert.match(text, /`batteryUsage\/Maps\/milliampHours` = `1\.5`/);
    assert.match(text, /Section `crashes`: excluded_by_user/);
    assert.match(text, /- Memory per app/);
  }));

test('a diagnosis cannot rely on invented or unknown values', () =>
  withServer(FIXTURES, async (call) => {
    for (const [source, message] of [
      ['memory/free', /no section "memory"/],
      ['battery/wear', /no field "wear"/],
      ['battery/constructor', /no field "constructor"/],
      ['apps/com.invented', /no item "com\.invented"/],
      ['battery/cycleCount', /unknown \(unsupported\)/],
      ['crashes/0', /section is unavailable \(excluded_by_user\)/],
    ] as const) {
      const observations = [{ statement: 'Fact', source }];
      assert.match((await call('create_diagnostic_report', { ...DIAGNOSIS, observations })).error, message);
    }
  }));

/** Three reports: the fixture, one with many changes, and an identical copy of that one. */
function history() {
  const path = mkdtempSync(join(directory, 'history-'));
  const report = JSON.parse(readFileSync(REPORT, 'utf8'));
  const write = (time: string) =>
    writeFileSync(join(path, `droidpilot-report-20261224-${time}.json`), JSON.stringify(report));
  write('080000');

  const { device, security, battery, network, apps } = report.sections;
  report.exportedAt = '2026-12-24T09:30:00Z';
  device.data.securityPatch = '2027-01-05';
  device.data.memoryAvailableBytes = 30;
  security.data.usbDebugging = { unavailable: 'restricted' };
  security.data.screenLock = true;
  battery.data.levelPercent = 90;
  network.data.transports.reverse();
  const [maps, settings] = apps.data;
  maps.permissions = {
    ...maps.permissions,
    sensitiveGranted: ['android.permission.CAMERA'],
    sensitiveNotGranted: ['android.permission.ACCESS_FINE_LOCATION', 'android.permission.READ_SMS'],
  };
  maps.versionCode = 13;
  maps.versionName = '1.3';
  settings.versionCode = 38;
  apps.data.push({ ...maps, packageName: 'org.example.new', label: 'New' });
  write('093000');
  write('100000');
  return path;
}

test('two reports are compared', () =>
  withServer(history(), async (call) => {
    const [newest, changed, first] = (await call('list_reports')).reports;
    assert.match(newest, /100000/);

    const same = await call('compare_reports');
    assert.deepEqual(same.compared, [changed, newest]);
    assert.deepEqual([same.changes, same.measurements, same.apps.added.total], [[], [], 0]);

    // The order of the arguments does not matter.
    for (const args of [{ older: first, newer: changed }, { older: changed, newer: first }]) {
      const result = await call('compare_reports', args);
      assert.deepEqual(result.changes, [
        { field: 'device/securityPatch', before: '2026-12-05', after: '2027-01-05' },
        { field: 'security/screenLock', before: false, after: true },
      ]);
      assert.deepEqual(
        result.measurements.map((item: { field: string }) => item.field),
        ['device/memoryAvailableBytes', 'battery/levelPercent'],
      );
      assert.deepEqual(
        result.notComparable.find((item: { field: string }) => item.field === 'security/usbDebugging'),
        { field: 'security/usbDebugging', before: 'available', after: { unavailable: 'restricted' } },
      );
      assert.deepEqual(result.apps.added.items, [
        { packageName: 'org.example.new', label: 'New', isSystem: false },
      ]);
      assert.deepEqual(result.apps.permissionChanges.items, [
        {
          packageName: 'org.example.maps',
          label: 'Maps',
          isSystem: false,
          sensitiveNowGranted: ['android.permission.CAMERA'],
          sensitiveNoLongerGranted: ['android.permission.ACCESS_FINE_LOCATION'],
          newlyRequested: ['android.permission.READ_SMS'],
        },
      ]);
      assert.deepEqual([result.apps.updated.total, result.apps.systemAppsUpdated], [1, 1]);
      assert.equal(result.newCrashes.notComparable.before.unavailable, 'excluded_by_user');
      assert.deepEqual([result.hoursBetween, result.warnings], [25.5, []]);
    }
  }));

test('new crashes and reports of another profile are recognized', () => {
  const path = mkdtempSync(join(directory, 'profiles-'));
  const report = JSON.parse(readFileSync(REPORT, 'utf8'));
  const crash = { time: '2026-12-23T07:00:00Z', process: 'a', kind: 'java', summary: 'Error' };
  const own = { ...report.sections.apps.data[0], packageName: 'io.github.sachachtrl.droidpilot' };
  report.sections.apps.data.push(own);
  report.sections.crashes = { collectedAt: '2026-12-23T07:59:58Z', data: [crash] };
  writeFileSync(join(path, 'droidpilot-report-1.json'), JSON.stringify(report));
  own.firstInstalledAt = '2026-12-05T00:00:00Z';
  report.sections.crashes.data.unshift({ ...crash, time: '2026-12-23T07:30:00Z' });
  writeFileSync(join(path, 'droidpilot-report-2.json'), JSON.stringify(report));
  return withServer(path, async (call) => {
    const result = await call('compare_reports');
    assert.match(result.warnings.join(), /different devices or user profiles/);
    assert.deepEqual(result.newCrashes.items.map((item: { time: string }) => item.time), ['2026-12-23T07:30:00Z']);
  });
});

test('a comparison needs two known reports', async () => {
  await withServer(FIXTURES, async (call) => {
    assert.match((await call('compare_reports')).error, /Two reports are needed/);
    assert.match((await call('compare_reports', { older: '../package.json' })).error, /No report named/);
  });
  await withServer(REPORT, async (call) => {
    assert.match((await call('compare_reports')).error, /single report/);
    assert.equal((await call('get_device_info')).data.model, 'Pixel Test');
  });
});

type Edit = (sections: any) => void;

/** Writes one report per entry, exported the given number of days after the fixture. */
function reports(entries: [day: number, edit: Edit][]) {
  const path = mkdtempSync(join(directory, 'anomalies-'));
  for (const [day, edit] of entries) {
    const report = JSON.parse(readFileSync(REPORT, 'utf8'));
    const time = new Date(Date.parse(report.exportedAt) + day * 86_400_000).toISOString();
    report.exportedAt = time;
    report.sections.device.data.storageTotalBytes = 100;
    edit(report.sections);
    writeFileSync(join(path, `droidpilot-report-${time.replace(/\D/g, '')}.json`), JSON.stringify(report));
  }
  return path;
}

const checks = (items: { check: string }[]) => items.map((item) => item.check);

test('a normal report has no anomaly, and unknown values are not called normal', () =>
  withServer(FIXTURES, async (call) => {
    const result = await call('detect_anomalies');
    assert.deepEqual(result.anomalies, []);
    assert.equal(result.normal.length, 4);
    assert.deepEqual(checks(result.notChecked), [
      'Free storage',
      'Repeated crashes',
      'Storage trend',
      'Battery capacity trend',
    ]);
    assert.equal(result.notChecked[1].reason, 'excluded_by_user');
  }));

test('anomalies cite sources that a diagnosis accepts', () => {
  const crash = { time: '2026-12-23T07:00:00Z', process: 'app.bad', kind: 'java', summary: 'Error' };
  const path = reports([
    [
      0,
      (sections) => {
        Object.assign(sections.battery.data, { temperatureCelsius: 45, health: 'overheat' });
        sections.device.data.storageFreeBytes = 9;
        sections.network.data.internetValidated = false;
        sections.batteryUsage.data = [
          { name: 'Maps', uid: 1, milliampHours: 400 },
          { name: 'Other', uid: 2, milliampHours: 600 / 11 },
        ];
        const data = [{ ...crash, process: 'app.good' }, crash, crash, crash];
        sections.crashes = { collectedAt: '2026-12-23T07:59:58Z', data };
      },
    ],
  ]);
  return withServer(path, async (call) => {
    const { anomalies } = await call('detect_anomalies');
    assert.deepEqual(checks(anomalies), [
      'Battery temperature',
      'Battery health',
      'Free storage',
      'Internet access',
      'Repeated crashes',
      'Battery use by one app',
    ]);
    const observations = anomalies.flatMap((item: { check: string; sources: string[] }) =>
      item.sources.map((source) => ({ statement: item.check, source })),
    );
    const text = await call('create_diagnostic_report', { ...DIAGNOSIS, anomalies: [], observations: observations });
    assert.match(text, /`crashes\/1` = `\{.*app\.bad/);
  });
});

test('trends need enough reports of the same model', async () => {
  const battery = (milliampHours: number): Edit => (sections) =>
    Object.assign(sections.battery.data, { levelPercent: 50, remainingChargeMicroampHours: milliampHours * 500 });
  const storage = (free: number): Edit => (sections) => void (sections.device.data.storageFreeBytes = free);

  // Day 0 is too old for the storage window, and the other model is ignored.
  await withServer(
    reports([
      [0, storage(95)],
      [40, storage(70)],
      [45, (sections) => Object.assign(sections.device.data, { codename: 'other', storageFreeBytes: 99 })],
      [50, storage(50)],
    ]),
    async (call) => {
      const result = await call('detect_anomalies');
      assert.equal(result.reportsUsedForTrends, 3);
      assert.deepEqual(checks(result.anomalies), ['Storage trend']);
      assert.match(result.anomalies[0].detail, /-20\.0 points of the total in 10\.0 days/);
    },
  );

  const worn: [number, Edit][] = [0, 1, 2, 38, 39, 40].map((day) => [day, battery(day < 10 ? 5000 : 4400)]);
  await withServer(reports(worn), async (call) => {
    const { anomalies } = await call('detect_anomalies');
    assert.deepEqual(checks(anomalies), ['Battery capacity trend']);
    assert.match(anomalies[0].detail, /from 5000 to 4400 mAh/);
  });
  await withServer(reports(worn.slice(1)), async (call) => {
    assert.ok(checks((await call('detect_anomalies')).notChecked).includes('Battery capacity trend'));
  });
});

test('prompts guide the investigation', () =>
  withServer(FIXTURES, async (_, client) => {
    const { prompts } = await client.listPrompts();
    assert.deepEqual(prompts.map((prompt) => prompt.name).sort(), [
      'battery_review',
      'change_review',
      'investigate',
      'security_review',
    ]);
    const { messages } = await client.getPrompt({ name: 'investigate', arguments: { problem: 'It overheats' } });
    assert.match(JSON.stringify(messages), /It overheats.*create_diagnostic_report/);
  }));

test('invalid tool input is rejected', () =>
  withServer(FIXTURES, async (_, client) => {
    for (const args of [{ limit: 100_000 }, { path: '/etc/passwd' }]) {
      const rejected = await client
        .callTool({ name: 'list_installed_apps', arguments: args })
        .then((result) => result.isError === true, () => true);
      assert.ok(rejected, JSON.stringify(args));
    }
  }));

test('bad reports are explained, and a newer report is picked up without restart', () =>
  withServer(directory, async (call) => {
    assert.match((await call('get_device_info')).error, /No droidpilot-report/);

    const report = JSON.parse(readFileSync(REPORT, 'utf8'));
    const write = (time: string, content: string) =>
      writeFileSync(join(directory, `droidpilot-report-20261223-${time}.json`), content);

    write('090000', '{"format": ');
    assert.match((await call('get_device_info')).error, /Not valid JSON/);
    write('100000', JSON.stringify({ ...report, formatVersion: 2 }));
    assert.match((await call('get_device_info')).error, /format 2 is not supported/);
    write('110000', JSON.stringify({ ...report, sections: { device: {} } }));
    assert.match((await call('get_device_info')).error, /Not a valid DroidPilot report/);

    copyFileSync(REPORT, join(directory, 'droidpilot-report-20261223-120000.json'));
    assert.equal((await call('get_device_info')).data.model, 'Pixel Test');
  }));

test('missing argument is explained on stderr', () => {
  const result = spawnSync(process.execPath, [SERVER], { encoding: 'utf8' });
  assert.equal(result.status, 2);
  assert.equal(result.stdout, '');
  assert.match(result.stderr, /Usage/);
});

test('a report exported by the app is readable', { skip: !process.env['DROIDPILOT_REPORT'] }, () =>
  withServer(process.env['DROIDPILOT_REPORT']!, async (call) => {
    assert.ok((await call('get_device_info')).data.apiLevel >= 31);
    const battery = (await call('get_battery_stats')).data;
    assert.ok(battery.levelPercent > 0);
    // The optimizer must not rename the values of the report.
    assert.match(battery.status, /^(charging|discharging|not_charging|full)$/);
    // The emulator is driven through USB debugging. Android 17 hides it, but it must never look off.
    const { usbDebugging } = (await call('get_security_status')).data;
    assert.ok(usbDebugging === true || usbDebugging.unavailable === 'restricted', JSON.stringify(usbDebugging));
    assert.ok((await call('run_security_audit')).findings.length > 0);
    assert.ok((await call('detect_anomalies')).normal.length > 0);
    assert.equal((await call('get_network_info')).data.addresses.unavailable, 'excluded_by_user');
    assert.ok((await call('list_installed_apps', { includeSystem: true })).installed > 50);
    assert.ok((await call('get_recent_crashes')).unavailable);
  }));
