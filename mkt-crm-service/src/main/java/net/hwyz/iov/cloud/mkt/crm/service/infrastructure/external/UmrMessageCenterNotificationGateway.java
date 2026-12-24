package net.hwyz.iov.cloud.mkt.crm.service.infrastructure.external;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.api.service.MessageService;
import net.hwyz.iov.cloud.edd.umr.api.vo.request.MessageSendRequest;
import net.hwyz.iov.cloud.edd.umr.api.vo.result.MessageSendResponse;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.CrmNotificationType;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmNotificationGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmNotificationMessage;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.config.CrmProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * EDD-UMR 消息中心通知网关（站内信 + 可选 APP 推送，US-006）。
 * <p>
 * 调用 UMR 内部契约 {@code POST /api/service/message/v1/send}：
 * <ul>
 *   <li>accountIds 取预约单 userId（UMR 按 CIAM userId 投递）；</li>
 *   <li>templateCode 按通知类型映射 3 个 type=MC 模板，params 键与模板 msg_config 声明一致；</li>
 *   <li>bizKey = CRM:{type}:{appointmentNo}（UMR 幂等键，≤64）；</li>
 *   <li>push.enabled/push.templateCode 由配置控制（默认开启，复用 MESSAGE_CENTER_NOTIFY MP 模板）。</li>
 * </ul>
 * 2xx 仅表示受理；异常向上抛出，由调用方捕获记录，不阻塞预约主流程。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "crm.notification", name = "mode", havingValue = "umr", matchIfMissing = true)
public class UmrMessageCenterNotificationGateway implements CrmNotificationGateway {

    public static final String TEMPLATE_SUBMITTED = "CRM_TEST_DRIVE_SUBMITTED";
    public static final String TEMPLATE_CONFIRMED = "CRM_TEST_DRIVE_CONFIRMED";
    public static final String TEMPLATE_REMINDER = "CRM_TEST_DRIVE_REMINDER";

    private static final int MAX_BIZ_KEY_LENGTH = 64;

    private final MessageService messageService;
    private final CrmProperties properties;

    @Override
    public void send(CrmNotificationMessage message) {
        if (message == null || message.getType() == null
                || !StringUtils.hasText(message.getUserId())
                || !StringUtils.hasText(message.getAppointmentNo())) {
            log.warn("预约试驾通知跳过：消息缺少必要字段 type={}",
                    message == null ? null : message.getType());
            return;
        }
        String templateCode = resolveTemplateCode(message.getType());
        String bizKey = "CRM:" + message.getType().name() + ":" + message.getAppointmentNo();
        if (bizKey.length() > MAX_BIZ_KEY_LENGTH) {
            log.warn("预约试驾通知跳过：bizKey 超过 64 字符 appointmentNo={}", message.getAppointmentNo());
            return;
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("appointmentNo", message.getAppointmentNo());
        params.put("dealershipName", safe(message.getDealershipName(), message.getDealershipCode()));
        params.put("seriesName", safe(message.getSeriesName(), message.getSeriesCode()));
        params.put("testDriveDate", message.getTestDriveDate() == null ? "" : message.getTestDriveDate().toString());
        params.put("slotTime", safe(message.getSlotTime(), message.getSlotCode()));

        CrmProperties.Notification config = properties.getNotification();
        MessageSendRequest.MessageSendRequestBuilder builder = MessageSendRequest.builder()
                .categoryCode(config.getCategoryCode())
                .templateCode(templateCode)
                .accountIds(List.of(message.getUserId()))
                .params(params)
                .bizKey(bizKey);
        if (config.isPushEnabled()) {
            builder.push(MessageSendRequest.Push.builder()
                    .enabled(true)
                    .templateCode(config.getPushTemplateCode())
                    .build());
        }
        MessageSendResponse response = messageService.send(builder.build());
        if (response == null) {
            log.warn("EDD-UMR 消息中心返回空响应: type={}, appointmentNo={}",
                    message.getType(), message.getAppointmentNo());
            return;
        }
        log.info("EDD-UMR 消息中心受理通知: type={}, appointmentNo={}, accepted={}, skipped={}, pushEnabled={}",
                message.getType(), message.getAppointmentNo(),
                response.getAcceptedCount(), response.getSkippedCount(), config.isPushEnabled());
    }

    private String resolveTemplateCode(CrmNotificationType type) {
        switch (type) {
            case APPOINTMENT_SUBMITTED:
                return TEMPLATE_SUBMITTED;
            case APPOINTMENT_CONFIRMED:
                return TEMPLATE_CONFIRMED;
            case APPOINTMENT_REMINDER:
                return TEMPLATE_REMINDER;
            default:
                throw new IllegalArgumentException("不支持的通知类型: " + type);
        }
    }

    private String safe(String value, String fallback) {
        if (StringUtils.hasText(value)) {
            return value;
        }
        return StringUtils.hasText(fallback) ? fallback : "";
    }
}
