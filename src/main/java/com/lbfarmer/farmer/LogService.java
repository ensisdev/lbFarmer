package com.lbfarmer.farmer;

import com.lbfarmer.config.MainConfig;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Log retention service ported from uxmFarmer's LogCleaner. */
public final class LogService {
    private final MainConfig config;

    public LogService(MainConfig config) { this.config = config; }

    public void log(Farmer farmer, FarmerLog log) {
        if (farmer == null || log == null) return;
        farmer.addLog(log);
        if (config.logCleanerEnabled() && farmer.getLogs().size() > config.logCleanAfter())
            farmer.pruneLogs(config.logCleanAfter() - config.logsToClean());
    }

    public List<FarmerLog> recent(Farmer farmer, int limit) {
        if (farmer == null) return List.of();
        List<FarmerLog> logs = new ArrayList<>(farmer.getLogs());
        logs.sort(Comparator.comparing(FarmerLog::createdAt).reversed());
        return logs.stream().limit(Math.max(1, limit)).toList();
    }
}
