# DroidPilot MCP server

Lets an AI agent read the reports exported by the DroidPilot Android app, through the [Model Context Protocol](https://modelcontextprotocol.io). It runs on your computer over stdio, opens no network connection, and only reads the file or directory you give it.

## Use

You need Node.js 22.18 or later.

1. Build the server:

   ```sh
   cd mcp-server
   npm ci
   npm run build
   ```

2. In the app, open **Report for an AI agent** from the dashboard. Choose what to include, check the preview, and save the file.
3. Copy the file to a directory on your computer, for example over USB.
4. Register the server in your MCP client, with absolute paths. For Claude Code:

   ```sh
   claude mcp add droidpilot -- node /path/to/DroidPilot/mcp-server/dist/index.js /path/to/reports
   ```

Given a directory, the server reads the newest `droidpilot-report-*.json` by name on every call. Copy a new report there to update the data; no restart is needed. Keep the older reports to compare them.

**The agent may send what it reads to its AI provider.** Leave out of the report whatever you do not want to share.

## Tools

All tools are read-only. An older app version may not provide every section: the server then answers `not_in_report`.

| Tool | Returns |
|---|---|
| `get_report_info` | Export time, age, and sections present |
| `get_device_info` | Identity, Android version, processor, storage, memory |
| `get_security_status` | Screen lock, encryption, developer options, USB debugging |
| `list_installed_apps` | Apps, with search, sorting and paging |
| `get_app_permissions` | One app with its requested and granted permissions |
| `get_battery_stats` | Level, temperature, health, charge cycles |
| `get_battery_usage` | Consumption per app (needs Shizuku on the phone) |
| `get_network_info` | Active network, and addresses and DNS if shared |
| `get_recent_crashes` | Recent crashes (needs Shizuku on the phone) |
| `run_security_audit` | Result of fixed security rules, and what was not checked |
| `detect_anomalies` | Unusual values by fixed rules, and storage and battery trends |
| `list_reports` | Exported reports, newest first |
| `compare_reports` | What changed between two reports: settings, apps, permissions, new crashes |
| `create_diagnostic_report` | Structured diagnosis as Markdown. Rejects sources that are not in the report |

## Investigations

Ask your question normally: the server tells the agent how to investigate. Clients that support MCP prompts also offer:

| Prompt | Purpose |
|---|---|
| `investigate` | Investigate a problem that you describe |
| `security_review` | Settings, updates and app access |
| `battery_review` | Battery condition and consumption |
| `change_review` | What changed since the previous report |

In Claude Code, type `/` and search for `droidpilot`.

The final report shows the real value of every source next to the agent's statement. The server cannot check the interpretation, so read both.

A value that is not known is returned as `{"unavailable": "<reason>"}`. The reason is `not_reported`, `unsupported`, `restricted`, `error`, `excluded_by_user`, or `not_in_report`.

## Anomaly rules

| Check | Reported when |
|---|---|
| Battery temperature | 45 °C or more |
| Battery health | Android reports anything but "good" |
| Free storage | Less than 10% |
| Internet access | Connected, but not verified by Android |
| Repeated crashes | 3 or more for one process in the current log |
| Battery use by one app | At least 100 mAh and 40% of the consumption listed per app |
| Storage trend | Free space lost 20 points of the total since the oldest report of the last 30 days |
| Battery capacity trend | Estimated capacity down by more than 10%, with 6 reports at 40% charge or more over 30 days |

These limits are choices of this project, not Android limits. Trends use the last 60 reports of the same device model. An anomaly is worth investigating; it does not prove a fault.

## Test

```sh
npm test
```
