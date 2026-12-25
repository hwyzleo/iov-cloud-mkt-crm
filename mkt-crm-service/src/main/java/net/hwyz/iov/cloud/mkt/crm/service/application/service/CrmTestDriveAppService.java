package net.hwyz.iov.cloud.mkt.crm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.crm.service.application.assembler.CrmViewAssembler;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveCreateCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveRescheduleCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmPageView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveAppointmentView;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.CrmNotificationType;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveAppointmentStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmException;
import net.hwyz.iov.cloud.mkt.crm.service.common.util.CrmGuard;
import net.hwyz.iov.cloud.mkt.crm.service.common.util.CrmIdGenerator;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmDealershipGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmNotificationGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmVehicleSeriesGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmPage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmNotificationMessage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveAppointment;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveAppointmentQuery;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlot;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveAppointmentRepository;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveSlotRepository;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveVehicleRepository;
import net.hwyz.iov.cloud.mkt.crm.service.domain.service.CrmTestDrivePolicy;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.config.CrmProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;

/**
 * 手机端预约试驾应用服务（US-001 / US-002 / US-003）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CrmTestDriveAppService {

    private final CrmTestDriveAppointmentRepository appointmentRepository;
    private final CrmTestDriveVehicleRepository vehicleRepository;
    private final CrmTestDriveSlotRepository slotRepository;
    private final CrmVehicleSeriesGateway vehicleSeriesGateway;
    private final CrmDealershipGateway dealershipGateway;
    private final CrmNotificationGateway notificationGateway;
    private final CrmTestDriveViewResolver viewResolver;
    private final CrmTestDrivePolicy policy;
    private final CrmProperties properties;
    private final Clock crmClock;

    /**
     * 提交试驾预约（US-001）
     *
     * @param cmd 创建预约命令
     * @return 预约单视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CrmTestDriveAppointmentView create(CrmTestDriveCreateCmd cmd) {
        String userId = CrmGuard.requireUserId(cmd.getUserId());
        String userName = CrmGuard.requireText(cmd.getUserName(), "姓名", 64);
        String phone = CrmGuard.requirePhone(cmd.getPhone());
        String seriesCode = CrmGuard.requireText(cmd.getSeriesCode(), "意向车系", 64);
        String dealershipCode = CrmGuard.requireText(cmd.getDealershipCode(), "门店", 64);
        java.time.LocalDate testDriveDate = CrmGuard.requireDate(cmd.getTestDriveDate(), "试驾日期");
        String slotCode = CrmGuard.requireText(cmd.getSlotCode(), "试驾时段", 32);
        String remark = CrmGuard.optionalText(cmd.getRemark(), "备注", 500);
        if (cmd.getHasLicense() == null) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, "是否有驾照不能为空");
        }
        requireMasterData(seriesCode, dealershipCode);
        requireEnabledVehicle(dealershipCode, seriesCode);
        CrmTestDriveSlot slot = slotRepository.findBySlot(dealershipCode, testDriveDate, slotCode)
                .orElseThrow(() -> new CrmException(CrmErrorCode.CRM_SLOT_NOT_FOUND,
                        "试驾时段配额不存在: " + dealershipCode + "/" + testDriveDate + "/" + slotCode));
        requireSlotEnabledAndNotStarted(slot);
        appointmentRepository.findActiveDuplicate(userId, dealershipCode, seriesCode, testDriveDate, slotCode, null)
                .ifPresent(existing -> {
                    throw new CrmException(CrmErrorCode.CRM_DUPLICATE_APPOINTMENT,
                            "该时段已有预约，预约单号: " + existing.getAppointmentNo());
                });
        Instant now = Instant.now(crmClock);
        if (slotRepository.tryBook(dealershipCode, testDriveDate, slotCode, now) == 0) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_FULL, "时段已约满");
        }
        CrmTestDriveAppointment appointment = CrmTestDriveAppointment.builder()
                .appointmentNo(CrmIdGenerator.appointmentNo())
                .userId(userId)
                .userName(userName)
                .phone(phone)
                .seriesCode(seriesCode)
                .dealershipCode(dealershipCode)
                .testDriveDate(testDriveDate)
                .slotCode(slotCode)
                .status(TestDriveAppointmentStatus.PENDING_CONFIRM)
                .remark(remark)
                .hasLicense(cmd.getHasLicense())
                .originAppointmentNo(null)
                .cancelReason(null)
                .reminderSent(false)
                .version(0)
                .createdAt(now)
                .updatedAt(now)
                .build();
        appointmentRepository.insert(appointment);
        notifySafely(viewResolver.toNotification(CrmNotificationType.APPOINTMENT_SUBMITTED, appointment,
                "您的试驾预约已提交，预约单号：" + appointment.getAppointmentNo() + "，请等待门店确认。"));
        return viewResolver.toView(appointment);
    }

    /**
     * 我的预约分页（US-002，仅本人，按创建时间倒序）
     *
     * @param userId 当前登录用户
     * @param page   页码（从 0 开始）
     * @param size   页大小
     * @return 分页预约视图
     */
    public CrmPageView<CrmTestDriveAppointmentView> listMine(String userId, Integer page, Integer size) {
        String owner = CrmGuard.requireUserId(userId);
        int[] paging = CrmGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CrmTestDriveAppointmentQuery query = CrmTestDriveAppointmentQuery.builder()
                .userId(owner)
                .page(paging[0])
                .size(paging[1])
                .build();
        CrmPage<CrmTestDriveAppointment> result = appointmentRepository.search(query);
        return viewResolver.toPage(result);
    }

    /**
     * 预约详情（US-002，仅本人）
     *
     * @param userId        当前登录用户
     * @param appointmentNo 预约单号
     * @return 预约单视图
     */
    public CrmTestDriveAppointmentView detail(String userId, String appointmentNo) {
        String owner = CrmGuard.requireUserId(userId);
        CrmTestDriveAppointment appointment = requireOwnedAppointment(owner, appointmentNo);
        return viewResolver.toView(appointment);
    }

    /**
     * 取消预约（US-003：≥2 小时可取消，释放配额）
     *
     * @param userId        当前登录用户
     * @param appointmentNo 预约单号
     * @param cancelReason  取消原因（可空）
     * @return 预约单视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CrmTestDriveAppointmentView cancel(String userId, String appointmentNo, String cancelReason) {
        String owner = CrmGuard.requireUserId(userId);
        CrmTestDriveAppointment appointment = requireOwnedAppointment(owner, appointmentNo);
        CrmTestDriveSlot slot = slotRepository.findBySlot(appointment.getDealershipCode(),
                appointment.getTestDriveDate(), appointment.getSlotCode()).orElse(null);
        LocalDateTime now = LocalDateTime.now(crmClock);
        policy.requireSelfServiceAllowed(appointment.getStatus(),
                slot == null ? null : slot.startDateTime(), now);
        policy.requireTransition(appointment.getStatus(), TestDriveAppointmentStatus.CANCELLED);
        String reason = CrmGuard.optionalText(cancelReason, "取消原因", 255);
        Instant nowInstant = Instant.now(crmClock);
        CrmTestDriveAppointment updated = appointment.toBuilder()
                .status(TestDriveAppointmentStatus.CANCELLED)
                .cancelReason(reason == null ? "用户取消" : reason)
                .updatedAt(nowInstant)
                .build();
        if (appointmentRepository.updateWithVersion(updated, safeVersion(appointment)) == 0) {
            throw new CrmException(CrmErrorCode.CRM_STATE_CONFLICT, "预约状态已变更，请刷新后重试");
        }
        releaseSlotSafely(appointment, nowInstant);
        return viewResolver.toView(updated);
    }

    /**
     * 改期（US-003：≥2 小时可改期；取消原单释放配额 + 创建新单关联原单号）
     *
     * @param cmd 改期命令
     * @return 新预约单视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CrmTestDriveAppointmentView reschedule(CrmTestDriveRescheduleCmd cmd) {
        String owner = CrmGuard.requireUserId(cmd.getUserId());
        String appointmentNo = CrmGuard.requireText(cmd.getAppointmentNo(), "预约单号", 64);
        CrmTestDriveAppointment original = requireOwnedAppointment(owner, appointmentNo);
        CrmTestDriveSlot originalSlot = slotRepository.findBySlot(original.getDealershipCode(),
                original.getTestDriveDate(), original.getSlotCode()).orElse(null);
        LocalDateTime now = LocalDateTime.now(crmClock);
        policy.requireSelfServiceAllowed(original.getStatus(),
                originalSlot == null ? null : originalSlot.startDateTime(), now);
        java.time.LocalDate newDate = CrmGuard.requireDate(cmd.getTestDriveDate(), "试驾日期");
        String newSlotCode = CrmGuard.requireText(cmd.getSlotCode(), "试驾时段", 32);
        String newRemark = CrmGuard.optionalText(cmd.getRemark(), "备注", 500);
        String optionalDealership = CrmGuard.optionalText(cmd.getDealershipCode(), "门店", 64);
        String optionalSeries = CrmGuard.optionalText(cmd.getSeriesCode(), "车系", 64);
        final String targetDealershipCode = optionalDealership != null
                ? optionalDealership : original.getDealershipCode();
        final String targetSeriesCode = optionalSeries != null
                ? optionalSeries : original.getSeriesCode();
        requireMasterData(targetSeriesCode, targetDealershipCode);
        requireEnabledVehicle(targetDealershipCode, targetSeriesCode);
        CrmTestDriveSlot targetSlot = slotRepository.findBySlot(targetDealershipCode, newDate, newSlotCode)
                .orElseThrow(() -> new CrmException(CrmErrorCode.CRM_SLOT_NOT_FOUND,
                        "试驾时段配额不存在: " + targetDealershipCode + "/" + newDate + "/" + newSlotCode));
        requireSlotEnabledAndNotStarted(targetSlot);
        appointmentRepository.findActiveDuplicate(owner, targetDealershipCode,
                        targetSeriesCode, newDate, newSlotCode, original.getAppointmentNo())
                .ifPresent(existing -> {
                    throw new CrmException(CrmErrorCode.CRM_DUPLICATE_APPOINTMENT,
                            "该时段已有预约，预约单号: " + existing.getAppointmentNo());
                });
        policy.requireTransition(original.getStatus(), TestDriveAppointmentStatus.CANCELLED);
        Instant nowInstant = Instant.now(crmClock);
        CrmTestDriveAppointment cancelled = original.toBuilder()
                .status(TestDriveAppointmentStatus.CANCELLED)
                .cancelReason("用户改期")
                .updatedAt(nowInstant)
                .build();
        if (appointmentRepository.updateWithVersion(cancelled, safeVersion(original)) == 0) {
            throw new CrmException(CrmErrorCode.CRM_STATE_CONFLICT, "预约状态已变更，请刷新后重试");
        }
        releaseSlotSafely(original, nowInstant);
        if (slotRepository.tryBook(targetDealershipCode, newDate, newSlotCode, nowInstant) == 0) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_FULL, "时段已约满");
        }
        CrmTestDriveAppointment created = CrmTestDriveAppointment.builder()
                .appointmentNo(CrmIdGenerator.appointmentNo())
                .userId(original.getUserId())
                .userName(original.getUserName())
                .phone(original.getPhone())
                .seriesCode(targetSeriesCode)
                .dealershipCode(targetDealershipCode)
                .testDriveDate(newDate)
                .slotCode(newSlotCode)
                .status(TestDriveAppointmentStatus.PENDING_CONFIRM)
                .remark(newRemark != null ? newRemark : original.getRemark())
                .hasLicense(original.getHasLicense())
                .originAppointmentNo(original.getAppointmentNo())
                .cancelReason(null)
                .reminderSent(false)
                .version(0)
                .createdAt(nowInstant)
                .updatedAt(nowInstant)
                .build();
        appointmentRepository.insert(created);
        notifySafely(viewResolver.toNotification(CrmNotificationType.APPOINTMENT_SUBMITTED, created,
                "您的试驾预约已改期，新预约单号：" + created.getAppointmentNo() + "，请等待门店确认。"));
        return viewResolver.toView(created);
    }

    private CrmTestDriveAppointment requireOwnedAppointment(String owner, String appointmentNo) {
        String no = CrmGuard.requireText(appointmentNo, "预约单号", 64);
        CrmTestDriveAppointment appointment = appointmentRepository.findByAppointmentNo(no)
                .orElseThrow(() -> new CrmException(CrmErrorCode.CRM_APPOINTMENT_NOT_FOUND, "预约单不存在: " + no));
        if (!owner.equals(appointment.getUserId())) {
            throw new CrmException(CrmErrorCode.CRM_NO_PERMISSION, "无权访问他人预约单");
        }
        return appointment;
    }

    private void requireMasterData(String seriesCode, String dealershipCode) {
        vehicleSeriesGateway.findSeries(seriesCode)
                .orElseThrow(() -> new CrmException(CrmErrorCode.CRM_SERIES_NOT_FOUND,
                        "车系不存在: " + seriesCode));
        dealershipGateway.findDealership(dealershipCode)
                .orElseThrow(() -> new CrmException(CrmErrorCode.CRM_DEALERSHIP_NOT_FOUND,
                        "门店不存在或不可用: " + dealershipCode));
    }

    private void requireSlotEnabledAndNotStarted(CrmTestDriveSlot slot) {
        if (slot.getStatus() != null && slot.getStatus() != TestDriveSlotStatus.ENABLED) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_NOT_FOUND,
                    "试驾时段配额不存在或已关闭: " + slot.getSlotCode());
        }
        if (slot.getStartTime() == null
                || !slot.startDateTime().isAfter(LocalDateTime.now(crmClock))) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT,
                    "所选时段已开始或时间非法，请选择晚于当前时间的时段");
        }
    }

    private void requireEnabledVehicle(String dealershipCode, String seriesCode) {
        if (!vehicleRepository.existsEnabled(dealershipCode, seriesCode)) {
            throw new CrmException(CrmErrorCode.CRM_TEST_DRIVE_VEHICLE_UNAVAILABLE,
                    "该门店车型试驾车资源未启用");
        }
    }

    private void releaseSlotSafely(CrmTestDriveAppointment appointment, Instant now) {
        int rows = slotRepository.release(appointment.getDealershipCode(),
                appointment.getTestDriveDate(), appointment.getSlotCode(), now);
        if (rows == 0) {
            log.warn("释放时段配额未生效: appointmentNo={}, dealership={}, date={}, slot={}",
                    appointment.getAppointmentNo(), appointment.getDealershipCode(),
                    appointment.getTestDriveDate(), appointment.getSlotCode());
        }
    }

    private int safeVersion(CrmTestDriveAppointment appointment) {
        return appointment.getVersion() == null ? 0 : appointment.getVersion();
    }

    private void notifySafely(CrmNotificationMessage message) {
        try {
            notificationGateway.send(message);
        } catch (RuntimeException exception) {
            log.warn("预约试驾通知发送失败（不阻塞主流程）: type={}, appointmentNo={}, cause={}",
                    message.getType(), message.getAppointmentNo(), exception.getMessage());
        }
    }
}
