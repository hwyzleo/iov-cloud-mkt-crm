package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.external;

import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmNotificationGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmNotificationMessage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Mock 短信通知网关（crm.notification.mode=mock 时启用）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "crm.notification", name = "mode", havingValue = "mock")
public class MockSmsNotificationGateway implements CrmNotificationGateway {

    @Override
    public void send(CrmNotificationMessage message) {
        log.info("[Mock短信] type={}, userId={}, phone={}, content={}",
                message == null ? null : message.getType(),
                message == null ? null : message.getUserId(),
                message == null ? null : message.getPhone(),
                message == null ? null : message.getContent());
    }
}
