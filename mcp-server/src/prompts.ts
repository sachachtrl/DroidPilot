/** The method every agent receives, whatever its model or client. */
export const METHOD = `How to investigate:
1. Restate the problem and decide which facts would explain it.
2. Call get_report_info: check the age of the report and which sections exist. Call detect_anomalies for a first overview.
3. Read only the sections you need. Follow up on what you find, for example from battery usage to the permissions of one app.
4. Verify before concluding: look for facts that contradict each hypothesis, and correlate times.
5. Call create_diagnostic_report. Every observation needs the path of its source, and the server adds the real value.
6. Show the result in the user's language. If the facts are not enough, say so, and tell the user what to export or check.
Never present a hypothesis as a fact. Never claim to have changed anything on the device.`;

const investigation = (request: string) => `${request}\n\nUse the DroidPilot tools.\n\n${METHOD}`;

export const investigate = (problem: string) =>
  investigation(`Investigate this problem on my Android device:\n\n${problem}`);

export const SECURITY_REVIEW = investigation(
  'Review the security of my Android device. Start with run_security_audit, then look at the apps it mentions. ' +
    'Separate recommendations from simple information, and list what was not checked. ' +
    'Do not call an app malicious because of its permissions.',
);

export const BATTERY_REVIEW = investigation(
  'Review the battery of my Android device: its condition, and what uses it. ' +
    'One reading of the current or temperature says little about a trend. ' +
    'If consumption per app is unavailable, do not guess which app is responsible.',
);

export const CHANGE_REVIEW = investigation(
  'Tell me what changed on my Android device between my last two reports. Use compare_reports, and read its warnings first. ' +
    'Start with new apps, newly granted sensitive permissions and security settings, then the rest. ' +
    'Do not present an unknown value as a change. create_diagnostic_report can only cite the newest report.',
);
