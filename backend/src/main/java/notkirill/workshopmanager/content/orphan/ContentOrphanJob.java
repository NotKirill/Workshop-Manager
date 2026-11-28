package notkirill.workshopmanager.content.orphan;

import org.jspecify.annotations.NonNull;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobExecutionContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.quartz.QuartzJobBean;

@DisallowConcurrentExecution
public class ContentOrphanJob extends QuartzJobBean {
    private static final Logger log = LoggerFactory.getLogger(ContentOrphanJob.class);

    private final ContentOrphanService orphanService;

    @Autowired
    public ContentOrphanJob(ContentOrphanService orphanService) {
        this.orphanService = orphanService;
    }

    @Override
    protected void executeInternal(@NonNull JobExecutionContext context) {
        ContentOrphanService.OrphanReport report = orphanService.run();
        if (report.marked() + report.revived() + report.deletedItems() > 0) {
            log.info(
                    "Unkept backups: {} items marked, {} kept again, {} items with {} revisions queued for deletion",
                    report.marked(), report.revived(), report.deletedItems(), report.deletedRevisions()
            );
        }
    }
}
