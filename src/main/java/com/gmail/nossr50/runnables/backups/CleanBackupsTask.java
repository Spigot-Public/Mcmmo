package com.gmail.nossr50.runnables.backups;

import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.plugin.MCMMO;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.bukkit.scheduler.BukkitRunnable;

/** Restrict rotation to timestamped files created by ZipLibrary in a local backup directory. */
public class CleanBackupsTask extends BukkitRunnable {
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("uuuu-MM-dd HH-mm-ss'.zip'", Locale.ROOT)
            .withResolverStyle(ResolverStyle.STRICT);

    @Override public void run() {
        Config config = Config.getInstance();
        int[] counts = rotate(new File(MCMMO.getMainDirectory(), "backup"), LocalDateTime.now(),
                config.getKeepLast24Hours(), config.getKeepDailyLastWeek(), config.getKeepWeeklyPastMonth());
        if (counts[0] > 0) MCMMO.p.getLogger().info(LocaleLoader.getString("Console.Backup.Cleaned",
                Integer.toString(counts[0]), Integer.toString(counts[1])));
    }

    static int[] rotate(File folder, LocalDateTime now, boolean hourly, boolean daily, boolean weekly) {
        if (!Files.isDirectory(folder.toPath(), LinkOption.NOFOLLOW_LINKS)) return new int[2];
        File[] files = folder.listFiles();
        if (files == null) return new int[2];
        Arrays.sort(files, Comparator.comparing(File::getName).reversed());
        Set<LocalDate> days = new HashSet<>();
        Set<LocalDate> weeks = new HashSet<>();
        int found = 0, removed = 0;
        for (File file : files) {
            if (!Files.isRegularFile(file.toPath(), LinkOption.NOFOLLOW_LINKS)) continue;
            LocalDateTime stamp;
            try {
                stamp = LocalDateTime.parse(file.getName(), STAMP);
            } catch (DateTimeParseException unrelated) {
                continue;
            }
            found++;
            // Keep one recovery point even if all retention options are disabled.
            if (stamp.isAfter(now) || hourly && stamp.isAfter(now.minusDays(1))) continue;
            if (daily && stamp.isAfter(now.minusWeeks(1)) && days.add(stamp.toLocalDate())) continue;
            if (weekly && weeks.add(stamp.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)))) continue;
            if (found > 1 && file.delete()) removed++;
        }
        return new int[] { removed, found };
    }
}
