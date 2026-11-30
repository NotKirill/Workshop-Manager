package notkirill.workshopmanager.scheduler;

import org.quartz.JobDetail;
import org.quartz.JobKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.quartz.autoconfigure.SchedulerFactoryBeanCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

@Configuration
public class StoredJobClassConfig {
    private static final Logger log = LoggerFactory.getLogger(StoredJobClassConfig.class);

    private static final String UPDATE_JOB_CLASS = """
            UPDATE qrtz_job_details SET job_class_name = ?
            WHERE job_group = ? AND job_name = ? AND job_class_name <> ?""";

    @Bean
    public SchedulerFactoryBeanCustomizer storedJobClassUpdater(JdbcTemplate jdbcTemplate, List<JobDetail> jobDetails) {
        return factory -> jobDetails.forEach(jobDetail -> updateStoredClass(jdbcTemplate, jobDetail));
    }

    private void updateStoredClass(JdbcTemplate jdbcTemplate, JobDetail jobDetail) {
        JobKey key = jobDetail.getKey();
        String jobClass = jobDetail.getJobClass().getName();
        if (jdbcTemplate.update(UPDATE_JOB_CLASS, jobClass, key.getGroup(), key.getName(), jobClass) > 0) {
            log.info("Quartz job {} now runs {}", key, jobClass);
        }
    }
}
