package notkirill.workshopmanager.publicpage.stats;

import org.jspecify.annotations.NonNull;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.quartz.QuartzJobBean;

@DisallowConcurrentExecution
public class PublicStatsJob extends QuartzJobBean {
    private final PublicStatsService statsService;

    @Autowired
    public PublicStatsJob(PublicStatsService statsService) {
        this.statsService = statsService;
    }

    @Override
    protected void executeInternal(@NonNull JobExecutionContext context) {
        statsService.refresh();
    }
}
