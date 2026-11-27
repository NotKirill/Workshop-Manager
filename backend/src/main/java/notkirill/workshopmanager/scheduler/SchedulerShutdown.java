package notkirill.workshopmanager.scheduler;

import org.quartz.InterruptableJob;
import org.quartz.JobExecutionContext;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.quartz.autoconfigure.QuartzProperties;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

@Component
public class SchedulerShutdown implements SmartLifecycle {
    private static final Logger log = LoggerFactory.getLogger(SchedulerShutdown.class);

    // After the web server stops (DEFAULT_PHASE - 2048), before Redis (0)
    private static final int PHASE = SmartLifecycle.DEFAULT_PHASE - 4096;

    // Dependency would make Spring stop this bean together with the scheduler bean
    private final ObjectProvider<Scheduler> scheduler;
    private final boolean waitForJobs;
    private volatile boolean running;

    @Autowired
    public SchedulerShutdown(ObjectProvider<Scheduler> scheduler, QuartzProperties quartzProperties) {
        this.scheduler = scheduler;
        this.waitForJobs = quartzProperties.isWaitForJobsToCompleteOnShutdown();
    }

    @Override
    public void start() {
        running = true;
    }

    @Override
    public void stop() {
        Scheduler quartz = scheduler.getObject();
        interruptJobs(quartz);
        try {
            quartz.shutdown(waitForJobs);
        } catch (SchedulerException e) {
            log.warn("Quartz did not shut down cleanly: {}", e.getMessage());
        }
        running = false;
    }

    @Override
    public void stop(Runnable callback) {
        Thread.ofPlatform().name("scheduler-shutdown").daemon().start(() -> {
            try {
                stop();
            } finally {
                callback.run();
            }
        });
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public int getPhase() {
        return PHASE;
    }

    private void interruptJobs(Scheduler quartz) {
        try {
            for (JobExecutionContext context : quartz.getCurrentlyExecutingJobs()) {
                if (context.getJobInstance() instanceof InterruptableJob) {
                    log.info("Interrupting {} for shutdown", context.getJobDetail().getKey());
                    quartz.interrupt(context.getFireInstanceId());
                }
            }
        } catch (SchedulerException e) {
            log.warn("Could not interrupt running jobs: {}", e.getMessage());
        }
    }
}
