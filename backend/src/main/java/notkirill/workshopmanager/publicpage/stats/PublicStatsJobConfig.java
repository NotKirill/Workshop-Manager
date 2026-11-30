package notkirill.workshopmanager.publicpage.stats;

import notkirill.workshopmanager.publicpage.PublicPageProperties;
import notkirill.workshopmanager.scheduler.SchedulerProperties;
import org.quartz.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PublicStatsJobConfig {
    private final SchedulerProperties schedulerProperties;
    private final PublicPageProperties pageProperties;

    @Autowired
    public PublicStatsJobConfig(SchedulerProperties schedulerProperties, PublicPageProperties pageProperties) {
        this.schedulerProperties = schedulerProperties;
        this.pageProperties = pageProperties;
    }

    @Bean
    @Conditional(PublicStatsJobCondition.class)
    public JobDetail publicStatsJobDetail() {
        return JobBuilder
                .newJob(PublicStatsJob.class)
                .withIdentity("publicStatsJob", schedulerProperties.jobGroupName())
                .storeDurably()
                .build();
    }

    @Bean
    @Conditional(PublicStatsJobCondition.class)
    public Trigger publicStatsJobTrigger(@Qualifier("publicStatsJobDetail") JobDetail jobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(jobDetail)
                .withIdentity("publicStatsJobTrigger", schedulerProperties.jobGroupName())
                .withSchedule(SimpleScheduleBuilder.simpleSchedule()
                                      .withIntervalInMilliseconds(pageProperties.stats().interval().toMillis())
                                      .repeatForever()
                                      .withMisfireHandlingInstructionNextWithRemainingCount())
                .build();
    }
}
