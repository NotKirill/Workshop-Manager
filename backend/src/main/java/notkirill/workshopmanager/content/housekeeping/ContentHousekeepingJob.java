package notkirill.workshopmanager.content.housekeeping;

import notkirill.workshopmanager.content.ContentProperties;
import notkirill.workshopmanager.content.job.ContentJobService;
import notkirill.workshopmanager.content.upload.ContentUploadService;
import notkirill.workshopmanager.content.worker.ContentJobProcessor;
import org.jspecify.annotations.NonNull;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobExecutionContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.quartz.QuartzJobBean;

@DisallowConcurrentExecution
public class ContentHousekeepingJob extends QuartzJobBean {
    private static final Logger log = LoggerFactory.getLogger(ContentHousekeepingJob.class);

    private final ContentJobService contentJobService;
    private final ContentUploadService contentUploadService;
    private final ContentProperties properties;
    private final ContentJobProcessor processor;

    @Autowired
    public ContentHousekeepingJob(ContentJobService contentJobService, ContentUploadService contentUploadService,
                                  ContentProperties properties, ContentJobProcessor processor) {
        this.contentJobService = contentJobService;
        this.contentUploadService = contentUploadService;
        this.properties = properties;
        this.processor = processor;
    }

    @Override
    protected void executeInternal(@NonNull JobExecutionContext context) {
        int pruned = contentJobService.pruneFinished(properties.jobs().historyRetention());
        int abandoned = contentUploadService.deleteAbandoned();
        int leftovers = processor.deleteLeftovers();
        log.info(
                "Content housekeeping: {} old job(s) pruned, {} abandoned upload(s) deleted, {} leftover folder(s) deleted",
                pruned, abandoned, leftovers
        );
    }
}
