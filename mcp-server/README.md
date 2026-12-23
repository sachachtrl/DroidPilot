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

Given a directory, the server reads the newest `droidpilot-report-*.json` by name on every call. Copy a new report there to update the data; no restart is needed.

**The agent may send what it reads to its AI provider.** Leave out of the report whatever you do not want to share.

## Tools

All tools are read-only.

| Tool | Returns |
|---|---|
| `get_report_info` | Export time, age, and sections present |
| `get_device_info` | Identity, Android version, processor, storage, memory |
| `list_installed_apps` | Apps, with search, sorting and paging |
| `get_app_permissions` | One app with its requested and granted permissions |
| `get_battery_stats` | Level, temperature, health, charge cycles |
| `get_battery_usage` | Consumption per app (needs Shizuku on the phone) |
| `get_network_info` | Active network, and addresses and DNS if shared |
| `get_recent_crashes` | Recent crashes (needs Shizuku on the phone) |

A value that is not known is returned as `{"unavailable": "<reason>"}`. The reason is `not_reported`, `unsupported`, `restricted`, `error`, or `excluded_by_user`.

## Test

```sh
npm test
```
