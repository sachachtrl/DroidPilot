import type { Report } from './report.ts';

type App = Extract<Report['sections']['apps'], { data: unknown }>['data'][number];

interface Finding {
  /** "recommendation": a setting worth changing. "information": a fact to know. "ok": nothing to do. */
  level: 'recommendation' | 'information' | 'ok';
  check: string;
  detail: string;
  sources: string[];
  apps?: string[];
}

const PATCH_MAX_AGE_DAYS = 90;

/** Android asks for sensitive permissions at run time only from this target API level. */
const RUNTIME_PERMISSIONS_SDK = 23;

const SENSITIVE_ACCESS = {
  camera: ['CAMERA'],
  microphone: ['RECORD_AUDIO'],
  'precise location': ['ACCESS_FINE_LOCATION'],
  'location in the background': ['ACCESS_BACKGROUND_LOCATION'],
  contacts: ['READ_CONTACTS'],
  SMS: ['READ_SMS', 'RECEIVE_SMS'],
};

const NEVER_CHECKED = [
  'Verified boot and bootloader state',
  'GrapheneOS-specific settings',
  'Accessibility services, notification access and device administrators',
  'Known vulnerabilities of installed app versions',
  'Other user profiles',
];

/** Applies fixed rules to the report. It never concludes that an app is malicious. */
export function auditSecurity(report: Report) {
  const { device, security, apps } = report.sections;
  const findings: Finding[] = [];
  const notChecked: { check: string; reason: string }[] = [];

  const setting = (
    check: string,
    field: 'usbDebugging' | 'developerOptions' | 'screenLock' | 'storageEncrypted',
    describe: (value: boolean) => Pick<Finding, 'level' | 'detail'>,
  ) => {
    const value = 'data' in security ? security.data[field] : security;
    if (typeof value === 'boolean') {
      findings.push({ check, ...describe(value), sources: [`security/${field}`] });
    } else {
      notChecked.push({ check, reason: value.unavailable });
    }
  };

  const patch = 'data' in device ? device.data.securityPatch : device;
  const patchTime = typeof patch === 'string' ? Date.parse(patch) : Number.NaN;
  if (Number.isNaN(patchTime)) {
    notChecked.push({
      check: 'Security patch age',
      reason: typeof patch === 'string' ? `unreadable date: ${patch}` : patch.unavailable,
    });
  } else {
    const days = Math.floor((Date.parse(report.exportedAt) - patchTime) / 86_400_000);
    const old = days > PATCH_MAX_AGE_DAYS;
    findings.push({
      level: old ? 'recommendation' : 'ok',
      check: 'Security patch age',
      detail:
        `Patch level ${patch}, ${days} days old at export.` +
        (old ? ` Older than ${PATCH_MAX_AGE_DAYS} days: check for a system update.` : ''),
      sources: ['device/securityPatch'],
    });
  }

  setting('USB debugging', 'usbDebugging', (on) =>
    on
      ? { level: 'recommendation', detail: 'On. An authorized computer gets broad access. Turn it off when unused.' }
      : { level: 'ok', detail: 'Off.' },
  );
  setting('Developer options', 'developerOptions', (on) =>
    on ? { level: 'information', detail: 'On. Not a risk by itself.' } : { level: 'ok', detail: 'Off.' },
  );
  setting('Screen lock', 'screenLock', (on) =>
    on
      ? { level: 'ok', detail: 'A PIN, pattern or password protects this user.' }
      : { level: 'recommendation', detail: 'No PIN, pattern or password for this user. Set one.' },
  );
  setting('Storage encryption', 'storageEncrypted', (on) =>
    on ? { level: 'ok', detail: 'Active.' } : { level: 'recommendation', detail: 'Android reports no active encryption.' },
  );

  if ('data' in apps) {
    auditApps(apps.data.filter((app) => !app.isSystem), findings);
  } else {
    notChecked.push({ check: 'Apps installed by the user', reason: apps.unavailable });
  }

  return {
    exportedAt: report.exportedAt,
    note:
      'Rule-based checks on a snapshot. They cannot confirm a vulnerability or detect malware. ' +
      'Findings about apps cover user-installed apps only.',
    findings,
    notChecked: [...notChecked, ...NEVER_CHECKED.map((check) => ({ check, reason: 'not supported by DroidPilot' }))],
  };
}

function auditApps(apps: App[], findings: Finding[]) {
  const add = (level: Finding['level'], check: string, detail: string, matching: App[], field: string) => {
    if (matching.length === 0) return;
    const names = matching.map((app) => app.packageName);
    findings.push({ level, check, detail, sources: names.map((name) => `apps/${name}/${field}`), apps: names });
  };
  const requests = (app: App, permission: string) =>
    [...app.permissions.otherGranted, ...app.permissions.otherNotGranted].includes(permission);

  add(
    'recommendation',
    'Apps built for very old Android versions',
    `They target an API level below ${RUNTIME_PERMISSIONS_SDK}, so they do not ask for sensitive permissions when they need them.`,
    apps.filter((app) => app.targetSdk < RUNTIME_PERMISSIONS_SDK),
    'targetSdk',
  );
  add(
    'information',
    'Apps with an unknown installer',
    'Android does not say what installed them. This is common for apps installed manually.',
    apps.filter((app) => typeof app.installedBy !== 'string'),
    'packageName',
  );
  add(
    'information',
    'Apps that can ask to install other apps',
    'They declare this ability. Whether the user allowed it is not known.',
    apps.filter((app) => requests(app, 'android.permission.REQUEST_INSTALL_PACKAGES')),
    'permissions',
  );
  add(
    'information',
    'Apps that can ask to draw over other apps',
    'They declare this ability. Whether the user allowed it is not known.',
    apps.filter((app) => requests(app, 'android.permission.SYSTEM_ALERT_WINDOW')),
    'permissions',
  );
  for (const [access, permissions] of Object.entries(SENSITIVE_ACCESS)) {
    add(
      'information',
      `Apps with access to: ${access}`,
      'Permission granted. Many apps need it to work: check that each one is expected.',
      apps.filter((app) => permissions.some((name) => app.permissions.sensitiveGranted.includes(`android.permission.${name}`))),
      'permissions/sensitiveGranted',
    );
  }
}
