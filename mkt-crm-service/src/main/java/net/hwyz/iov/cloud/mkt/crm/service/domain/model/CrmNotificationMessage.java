package net.hwyz.iov.cloud.mkt.crm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.CrmNotificationType;

import java.time.LocalDate;

/**
 * 预约试驾通知消息（与渠道无关的领域模型）。
 * <p>
 * UMR 网关按 type 选择消息模板，以 userId 作为 accountId、appointmentNo 等作为模板变量；
 * phone/content 供 mock 短信通道或后续短信通道使用。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmNotificationMessage {

    private CrmNotificationType type;

    /**
     * 接收用户标识（CIAM userId / UMR accountId）
     */
    private String userId;

    /**
     * 接收手机号（mock 短信/后续短信通道使用）
     */
    private String phone;

    private String appointmentNo;

    private String dealershipCode;

    private String seriesCode;

    private LocalDate testDriveDate;

    private String slotCode;

    /**
     * 展示文案（mock 通道/降级日志使用）
     */
    private String content;

    /**
     * 从预约单构建通知消息
     *
     * @param type          通知类型
     * @param appointment   预约单
     * @param content       展示文案
     * @return 通知消息
     */
    public static CrmNotificationMessage of(CrmNotificationType type,
                                             CrmTestDriveAppointment appointment,
                                             String content) {
        return CrmNotificationMessage.builder()
                .type(type)
                .userId(appointment.getUserId())
                .phone(appointment.getPhone())
                .appointmentNo(appointment.getAppointmentNo())
                .dealershipCode(appointment.getDealershipCode())
                .seriesCode(appointment.getSeriesCode())
                .testDriveDate(appointment.getTestDriveDate())
                .slotCode(appointment.getSlotCode())
                .content(content)
                .build();
    }
}
