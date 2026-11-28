package notkirill.workshopmanager.content.orphan;

import notkirill.workshopmanager.scheduler.SchedulerProperties;
import org.quartz.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.TimeZone;

@Configuration
public class ContentOrphanJobConfig {
    private final SchedulerProperties schedulerProperties;
    private final ContentOrphanProperties orphanProperties;

    @Autowired
    public ContentOrphanJobConfig(SchedulerProperties schedulerProperties, ContentOrphanProperties orphanProperties) {
        this.schedulerProperties = schedulerProperties;
        this.orphanProperties = orphanProperties;
    }

    @Bean
    @Conditional(ContentOrphanJobCondition.class)
    public JobDetail contentOrphanJobDetail() {
        return JobBuilder
                .newJob(ContentOrphanJob.class)
                .withIdentity("contentOrphanJob", schedulerProperties.jobGroupName())
                .storeDurably()
                .requestRecovery(true)
                .build();
    }

    @Bean
    @Conditional(ContentOrphanJobCondition.class)
    public Trigger contentOrphanJobTrigger(@Qualifier("contentOrphanJobDetail") JobDetail jobDetail, Clock clock) {
        return TriggerBuilder.newTrigger()
                .forJob(jobDetail)
                .withIdentity("contentOrphanJobTrigger", schedulerProperties.jobGroupName())
                .withSchedule(CronScheduleBuilder
                        .cronSchedule(orphanProperties.cron())
                        .withMisfireHandlingInstructionFireAndProceed()
                        .inTimeZone(TimeZone.getTimeZone(clock.getZone())))
                .build();
    }
}
