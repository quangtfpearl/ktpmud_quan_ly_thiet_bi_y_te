package vn.edu.qltbyt.config;

import javax.sql.DataSource;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** One-time additive import requested for the group's existing Render demo. */
@Component
@Order(20)
@Profile("cloud")
@ConditionalOnProperty(name="render.external.hostname", havingValue="ktpmud-demo.onrender.com")
public class OnlineHospitalDemo implements ApplicationRunner {
    private final DataSource dataSource;
    private final JdbcTemplate jdbc;
    private final DemoData demo;
    public OnlineHospitalDemo(DataSource dataSource, JdbcTemplate jdbc, DemoData demo) {
        this.demo=demo;
        this.dataSource=dataSource;
        this.jdbc=jdbc;
    }

    @Override @Transactional
    public void run(ApplicationArguments args) {
        jdbc.execute("SELECT pg_advisory_xact_lock(20261204,69)");
        addWards();
        if(jdbc.queryForObject("""
            SELECT EXISTS(SELECT 1 FROM operation_events
                WHERE entity_type='demo_import' AND entity_id=20261215 AND action='PERFORMANCE_SAMPLE_ADDED')
            """,Boolean.class))return;
        demo.seedOnlineReviewers();
        var metrics=new ResourceDatabasePopulator(new ClassPathResource("demo/metrics-online.sql"));
        metrics.setSqlScriptEncoding("UTF-8");
        metrics.execute(dataSource);
        jdbc.update("""
            INSERT INTO operation_events(entity_type,entity_id,action,actor_id,detail)
            SELECT 'demo_import',20261215,'PERFORMANCE_SAMPLE_ADDED',id,'Lịch sử minh họa chi phí và giờ máy BV26'
            FROM users WHERE username='admin'
            """);
    }

    private void addWards() {
        if (jdbc.queryForObject("""
            SELECT EXISTS(SELECT 1 FROM operation_events
                WHERE entity_type='demo_import' AND entity_id=20261204 AND action='HOSPITAL_SAMPLE_ADDED')
            """,Boolean.class)) return;
        if (jdbc.queryForObject("SELECT count(*) FROM users WHERE username IN ('admin','manager','staff','technician')",Integer.class)!=4)
            throw new IllegalStateException("The hospital sample requires the four existing demo accounts");
        var sample=new ResourceDatabasePopulator(new ClassPathResource("demo/hospital-online.sql"));
        sample.setSqlScriptEncoding("UTF-8");
        sample.execute(dataSource);
        jdbc.update("""
            INSERT INTO operation_events(entity_type,entity_id,action,actor_id,detail)
            SELECT 'demo_import',20261204,'HOSPITAL_SAMPLE_ADDED',id,'Triển khai tự động bộ minh họa 6 khoa BV26'
            FROM users WHERE username='admin'
            """);
    }
}
