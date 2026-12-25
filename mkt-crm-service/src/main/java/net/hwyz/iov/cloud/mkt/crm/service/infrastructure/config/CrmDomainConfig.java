package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.config;

import net.hwyz.iov.cloud.mkt.crm.service.domain.service.CrmTestDrivePolicy;
import net.hwyz.iov.cloud.mkt.crm.service.domain.service.CrmTestDriveSlotGenerationPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * 客户关系管理域层对象装配。
 *
 * @author hwyz_leo
 */
@Configuration
public class CrmDomainConfig {

    /**
     * 预约试驾领域规则
     *
     * @return 领域规则
     */
    @Bean
    public CrmTestDrivePolicy crmTestDrivePolicy() {
        return new CrmTestDrivePolicy();
    }

    /**
     * 试驾时段自动生成领域规则
     *
     * @return 生成策略
     */
    @Bean
    public CrmTestDriveSlotGenerationPolicy crmTestDriveSlotGenerationPolicy() {
        return new CrmTestDriveSlotGenerationPolicy();
    }

    /**
     * 业务时钟（全 UTC；集成测试可替换为固定时钟）
     *
     * @return UTC 时钟
     */
    @Bean
    public Clock crmClock() {
        return Clock.systemUTC();
    }
}
