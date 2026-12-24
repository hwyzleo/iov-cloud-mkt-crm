package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.external;

import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.CrmNotificationType;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmNotificationGateway;
import org.springframework.stereotype.Component;

/**
 * Mock 短信通知网关（US-006：本期不接真实短信通道）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
public class MockSmsNotificationGateway implements CrmNotificationGateway {

    @Override
    public void send(CrmNotificationType type, String phone, String content) {
        log.info("[Mock短信] type={}, phone={}, content={}", type, phone, content);
    }
}
