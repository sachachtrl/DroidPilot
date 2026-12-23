DroidPilot

«Open-source AI-powered Android diagnostics and device administration framework.»

1. Project Vision

DroidPilot is an open-source project designed to give AI agents the ability to inspect, diagnose, understand and eventually manage Android devices.

The project's philosophy is inspired by tools such as Claude Code: instead of simply answering questions, an AI agent should be able to interact with a device through structured tools, collect real information, investigate issues, correlate findings and produce actionable diagnostics.

DroidPilot aims to become an AI-powered technical assistant for Android devices.

The project must support Android generally, with particular attention to GrapheneOS and privacy-conscious users.

Core objectives

- Inspect Android devices programmatically.
- Collect reliable system information.
- Analyze installed applications and their permissions.
- Monitor battery and network information.
- Investigate system errors and application crashes.
- Perform security and configuration audits.
- Expose device capabilities to AI agents through MCP.
- Eventually support controlled device administration.

2. Core Principles

These principles must guide every technical decision.

Open source first

- Prefer open-source dependencies.
- Avoid proprietary services when alternatives exist.
- Do not require Google Play Services.
- Do not require a Google account.
- Do not require cloud infrastructure.
- Keep the project usable without a paid AI subscription.

Privacy first

- Device information must remain local by default.
- Never transmit device information to an AI provider without explicit user consent.
- Never collect telemetry by default.
- Do not store sensitive information unnecessarily.
- Clearly explain which information is collected and why.
- Allow users to inspect collected information before sharing it.

Security first

- Read-only operations are the default.
- Never execute destructive operations without explicit confirmation.
- Never silently modify Android settings.
- Never disable Android or GrapheneOS security mechanisms automatically.
- Never attempt to bypass Android sandboxing.
- Never request root access as a requirement.
- Clearly distinguish between accessible, restricted and unavailable information.

Reliability

- Never invent system information.
- Never report a successful diagnostic without collecting the required data.
- Distinguish observed facts from hypotheses.
- Explain technical limitations.
- Handle unsupported Android APIs gracefully.

3. Technology Stack

Use the following technologies unless a strong technical reason justifies a change.

Android application

- Language: Kotlin.
- UI: Jetpack Compose.
- Architecture: MVVM with clear separation of concerns.
- Build system: Gradle with Kotlin DSL.
- Minimum Android version: Android 12 initially, subject to API compatibility testing.
- Target Android version: latest stable SDK supported by the development environment.

Android integration

- Android SDK native APIs.
- Shizuku as an optional privileged integration.
- ADB-compatible shell capabilities where authorized.
- Termux integration where useful.

AI integration

- Model-provider agnostic architecture.
- Support external AI providers through configurable interfaces.
- MCP compatibility.
- Do not hardcode a specific AI provider.

MCP server

- TypeScript.
- Official MCP SDK.
- Structured tool definitions.
- Strict input validation.
- Explicit error handling.

Development tools

- Git.
- GitHub.
- Gradle.
- Android Studio compatibility.
- Automated tests where practical.

4. Architecture

The project should be modular.

Android application

Responsible for:

- User interface.
- Device information collection.
- Permission management.
- Diagnostic execution.
- Communication with optional integrations.
- Local storage of diagnostic snapshots.

Device collectors

Independent modules responsible for collecting specific information.

Initial collectors:

- Device information.
- Installed applications.
- Application permissions.
- Battery statistics.
- Network configuration.
- Available system logs.
- Security configuration.

Each collector must:

1. Declare its required permissions.
2. Check whether the required API is available.
3. Collect information.
4. Return structured data.
5. Report unavailable information explicitly.
6. Never silently fail.

Shizuku integration

Shizuku must be optional.

Its purpose is to expose additional Android capabilities that are not available through ordinary application permissions.

Requirements:

- Detect whether Shizuku is installed.
- Detect whether its service is running.
- Check authorization before every privileged operation.
- Handle service disconnections.
- Explain which additional capabilities Shizuku provides.
- Keep ordinary functionality available without Shizuku.

Do not assume Shizuku provides root access.

Do not require users to disable GrapheneOS security features.

MCP server

The MCP server exposes structured device operations to compatible AI agents.

Example tools:

- "get_device_info"
- "list_installed_apps"
- "get_app_permissions"
- "get_battery_stats"
- "get_network_info"
- "check_dns"
- "get_security_status"
- "get_recent_crashes"
- "run_security_audit"

The MCP implementation must be separated from Android-specific collection logic.

The transport architecture must be documented. Do not assume a local Android application can directly expose an MCP stdio server to arbitrary external clients.

Prefer a secure, explicitly configured bridge between the Android application and the MCP server.

5. Main Features

Module 1: Device Inspector

Collect:

- Device manufacturer.
- Device model.
- Android version.
- Build information.
- Security patch level.
- Available storage.
- Memory information.
- Processor information where accessible.

Module 2: App Inspector

Collect:

- Installed applications.
- Package names.
- Application versions.
- Installation sources where available.
- Requested permissions.
- Granted permissions where accessible.
- System application status.

Allow comparisons between applications and identification of potentially excessive permissions.

Do not automatically classify an application as malicious based solely on its permissions.

Module 3: Battery Analyzer

Collect available battery information:

- Battery level.
- Charging state.
- Battery temperature where accessible.
- Battery health information where available.
- Application battery consumption statistics.
- Relevant historical information where accessible.

Identify potential anomalies without presenting correlations as proven causes.

Module 4: Network Inspector

Collect:

- Wi-Fi connection information.
- Network interfaces where accessible.
- DNS configuration.
- IP configuration.
- Connectivity status.
- Available network diagnostics.

Support DNS resolution tests and basic connectivity checks.

Do not perform unauthorized network scanning.

Module 5: Security Auditor

Inspect available security-related configuration:

- Android security patch level.
- Debugging configuration.
- Installation permissions.
- Sensitive application permissions.
- Available security settings.
- GrapheneOS-specific configuration where documented and accessible.

Security reports must distinguish between confirmed vulnerabilities, configuration recommendations and informational observations.

Module 6: Log Analyzer

Collect and analyze logs that the application is authorized to access.

Potential capabilities:

- Application crash investigation.
- Error identification.
- Repeated event detection.
- Timestamp correlation.
- Structured diagnostic reports.

Do not assume unrestricted access to Android system logs.

6. AI Agent Behavior

The AI agent is an important part of DroidPilot.

It must behave like a technical investigator.

When receiving a diagnostic request:

1. Understand the user's problem.
2. Identify the required information.
3. Select appropriate tools.
4. Collect relevant information.
5. Verify the collected data.
6. Correlate findings.
7. Identify possible explanations.
8. Explain conclusions and uncertainty.
9. Recommend appropriate actions.

The agent must not invent results.

Diagnostic output format

Reports should contain:

- Summary.
- Observed information.
- Potential anomalies.
- Technical explanation.
- Confidence level.
- Recommended next steps.
- Information that could not be collected.

Action execution

Initially, the agent must operate in read-only mode.

Future write operations must:

- Be explicitly identified.
- Explain their consequences.
- Require user confirmation.
- Be logged.
- Provide an error or success result.

7. User Interface

The interface should be modern, minimal and technical.

Design principles:

- Native Android experience.
- Jetpack Compose.
- Dark mode support.
- Responsive layouts.
- Clear diagnostic status indicators.
- Readable technical reports.
- Accessible navigation.

Main sections:

1. Dashboard.
2. AI Assistant.
3. Device Inspector.
4. Applications.
5. Battery.
6. Network.
7. Security.
8. Diagnostic History.
9. Settings.

The AI Assistant should eventually become the primary interaction point.

Users should be able to ask natural-language questions rather than manually navigating through every diagnostic module.

8. Local Storage and Diagnostic History

The application should support local diagnostic snapshots.

Users should be able to:

- Create a snapshot of the device state.
- Compare two snapshots.
- Identify configuration changes.
- Detect newly installed applications.
- Identify permission changes.
- Compare available battery statistics.
- Review historical diagnostic reports.

Sensitive data must not be stored unnecessarily.

Provide a way to delete diagnostic history.

9. Development Roadmap

Development must happen incrementally.

Do not attempt to implement every feature simultaneously.

Phase 1 — Foundation

- Create Android project.
- Configure Kotlin and Jetpack Compose.
- Implement basic navigation.
- Create modular project architecture.
- Implement device information collection.
- Add basic error handling.

Phase 2 — Device Inspection

- Implement installed application collection.
- Implement permission inspection.
- Implement battery information.
- Implement network information.
- Add a basic diagnostic dashboard.

Phase 3 — Shizuku

- Implement optional Shizuku integration.
- Detect authorization state.
- Add additional collectors.
- Handle unavailable capabilities.
- Test on GrapheneOS.

Phase 4 — MCP Integration

- Create TypeScript MCP server.
- Define structured tools.
- Connect the MCP server to the Android application.
- Implement secure communication.
- Test with Claude Code and other MCP-compatible agents.

Phase 5 — AI Diagnostics

- Implement provider-independent AI integration.
- Create diagnostic prompts.
- Implement multi-step investigations.
- Generate structured diagnostic reports.

Phase 6 — Advanced Features

- Diagnostic history.
- Snapshot comparison.
- Anomaly detection.
- Advanced security audits.
- Controlled device administration.

10. Repository Structure

Suggested structure:

DroidPilot/
├── android/
│ ├── app/
│ ├── core/
│ ├── collectors/
│ │ ├── device/
│ │ ├── apps/
│ │ ├── battery/
│ │ ├── network/
│ │ ├── security/
│ │ └── logs/
│ ├── integrations/
│ │ └── shizuku/
│ ├── data/
│ └── ui/
│
├── mcp-server/
│ ├── src/
│ │ ├── tools/
│ │ ├── resources/
│ │ └── transports/
│ └── tests/
│
├── docs/
│ ├── architecture.md
│ ├── permissions.md
│ ├── security.md
│ └── roadmap.md
│
├── tests/
├── README.md
├── LICENSE
└── CLAUDE.md

Adapt this structure when necessary. Avoid unnecessary abstractions.

11. Rules for Claude Code

You are acting as the principal software engineer of DroidPilot.

Follow these rules throughout development:

1. Read this file before starting work.
2. Inspect the existing repository before modifying anything.
3. Never overwrite working functionality without understanding its purpose.
4. Implement one development milestone at a time.
5. Prefer small, testable changes.
6. Explain significant architectural decisions.
7. Verify Android API availability before implementing features.
8. Consult official Android and GrapheneOS documentation.
9. Do not assume Android permissions work like Linux permissions.
10. Do not introduce unnecessary dependencies.
11. Keep modules independent.
12. Write tests for important functionality.
13. Run relevant tests and builds after changes.
14. Report build failures honestly.
15. Update documentation when architecture changes.

When a requested feature is impossible due to Android restrictions, explain the limitation and propose the closest legitimate alternative.

Do not simulate functionality that does not exist.

12. First Development Task

Before writing significant application code:

1. Inspect the development environment.
2. Check whether an Android project already exists.
3. Review the current repository structure.
4. Identify missing development dependencies.
5. Research the Android APIs needed for the initial Device Inspector.
6. Identify GrapheneOS-specific compatibility considerations.
7. Propose the initial implementation plan.

Then implement Phase 1 only.

The first milestone is a working Android application that displays real device information collected through legitimate Android APIs.

Do not implement the AI agent or MCP server yet.

First establish a reliable foundation.

---

Project Philosophy

DroidPilot should not be another generic AI chatbot.

It should be an extensible, privacy-conscious technical assistant that gives AI agents structured access to real Android device information.

The device provides the facts. The tools provide the capabilities. The AI provides the reasoning.
