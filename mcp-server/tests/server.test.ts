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
      return result.isError ? { error: content.text } : JSON.parse(content.text);
    }, client);
  } finally {
    await client.close();
  }
}

test('every tool is declared read-only', () =>
  withServer(FIXTURES, async (_, client) => {
    const { tools } = await client.listTools();
    assert.deepEqual(tools.map((tool) => tool.name).sort(), [
      'get_app_permissions',
      'get_battery_stats',
      'get_battery_usage',
      'get_device_info',
      'get_network_info',
      'get_recent_crashes',
      'get_report_info',
      'list_installed_apps',
    ]);
    assert.ok(tools.every((tool) => tool.annotations?.readOnlyHint));
  }));

test('sections are returned with their unavailable values', () =>
  withServer(FIXTURES, async (call) => {
    const { sections } = JSON.parse(readFileSync(REPORT, 'utf8'));
    assert.deepEqual(await call('get_device_info'), sections.device);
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
    assert.ok((await call('get_battery_stats')).data.levelPercent > 0);
    assert.equal((await call('get_network_info')).data.addresses.unavailable, 'excluded_by_user');
    assert.ok((await call('list_installed_apps', { includeSystem: true })).installed > 50);
    assert.ok((await call('get_recent_crashes')).unavailable);
  }));
