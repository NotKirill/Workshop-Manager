package notkirill.workshopmanager.content.worker;

import notkirill.workshopmanager.ratelimit.CallPriority;
import org.jspecify.annotations.NonNull;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.InterruptableJob;
import org.quartz.JobExecutionContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.quartz.QuartzJobBean;

@DisallowConcurrentExecution
public class ContentWorkerJob extends QuartzJobBean implements InterruptableJob {
    private static final Logger log = LoggerFactory.getLogger(ContentWorkerJob.class);

    private final ContentJobProcessor processor;
    private volatile Thread thread;

    @Autowired
    public ContentWorkerJob(ContentJobProcessor processor) {
        this.processor = processor;
    }

    @Override
    protected void executeInternal(@NonNull JobExecutionContext context) {
        thread = Thread.currentThread();
        try {
            int processed = CallPriority.BACKGROUND.call(processor::processDueJobs);
            if (processed > 0) {
                log.info("Content worker processed {} job(s)", processed);
            }
        } finally {
            thread = null;
        }
    }

    @Override
    public void interrupt() {
        Thread running = thread;
        if (running != null) {
            running.interrupt();
        }
    }
}
