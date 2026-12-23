package io.github.sachachtrl.droidpilot.integrations.shizuku;

/**
 * Everything DroidPilot can do with elevated privileges. Keep it read-only and specific:
 * never add a method that accepts a command.
 */
interface IDiagnosticsService {
    /** Transaction code reserved by Shizuku to stop the service. */
    void destroy() = 16777114;

    String readBatteryUsage() = 1;

    String readCrashLog() = 2;
}
