package com.example.core.shizuku;

interface IArielUserService {
    void destroy() = 16777114;

    String getDisplaySize() = 1;
    String setDisplaySize(int width, int height) = 2;
    String resetDisplaySize() = 3;

    String getDisplayDensity() = 4;
    String setDisplayDensity(int density) = 5;
    String resetDisplayDensity() = 6;

    String getScreenTimeoutMs() = 7;
    String setScreenTimeoutMs(long timeoutMs) = 8;

    String getPeakRefreshRate() = 9;
    String setPeakRefreshRate(float hz) = 10;
    String resetPeakRefreshRate() = 11;

    String forceStopBackgroundApp(String packageName) = 12;
    String setGameMode(String packageName, String mode) = 13;
    String readMemInfoSummary() = 14;
    String readTopCpuStat() = 15;

    String setGameIntervention(String packageName, int mode, float downscale, int targetFps) = 16;
    String resetGameIntervention(String packageName) = 17;
    String readGfxFrameStats(String packageName) = 18;

    String setDndEnabled(boolean enabled) = 19;
    String getScreenBrightnessMode() = 20;
    String setScreenBrightnessMode(int mode) = 21;
    String getScreenBrightness() = 22;
    String setScreenBrightness(int value) = 23;

    String getGameDriverOptIn() = 24;
    String setGameDriverOptIn(String csvPackages) = 25;

    String compilePackage(String packageName, String mode, boolean force) = 26;
    String runBgDexoptJob() = 27;
    String resetDexopt(String packageName) = 28;
    String setPackageSuspended(String packageName, boolean suspended) = 29;
    String setPackageDisabled(String packageName, boolean disabled) = 30;
    String trimAppCaches() = 31;
    String killAllBackground() = 32;

    String setGameDownscale(String packageName, float downscale) = 33;
    String resetGameDownscale(String packageName) = 34;
    String clearAppData(String packageName) = 35;
    String uninstallApp(String packageName, boolean keepData) = 36;
    String readGameConfigFile(String absolutePath) = 37;
    String writeGameConfigFile(String absolutePath, String content) = 38;
    String deleteGameConfigFile(String absolutePath) = 39;
    String readGameLogTail(String absolutePath, int lineCount) = 40;
    String runQuickShell(String command) = 41;
    String tryRenicePackage(String packageName, int priority) = 42;
    String readThermalZones() = 43;
    String listGameDataDir(String packageName) = 44;
    String extractZipToGameData(String zipSourcePath, String targetDir) = 45;
    String scanGameConfigDirs(String packageName) = 46;
    String readSurfaceFlingerLatency(String packageName) = 47;
    String readGpuProbe() = 48;
    String listRunningProcessPackages() = 49;
    String getForegroundPackage() = 50;
    String getGlobalSetting(String key) = 51;
    String putGlobalSetting(String key, String value) = 52;
}
