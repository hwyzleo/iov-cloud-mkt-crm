package net.hwyz.iov.cloud.mkt.crm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.crm.service.application.assembler.CrmViewAssembler;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveActionCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveSlotCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.cmd.CrmTestDriveVehicleCmd;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmPageView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveAppointmentView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveSlotView;
import net.hwyz.iov.cloud.mkt.crm.service.application.dto.result.CrmTestDriveVehicleView;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.CrmNotificationType;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveAppointmentStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotSource;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveSlotStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.enums.TestDriveVehicleStatus;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmErrorCode;
import net.hwyz.iov.cloud.mkt.crm.service.common.exception.CrmException;
import net.hwyz.iov.cloud.mkt.crm.service.common.util.CrmGuard;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmNotificationGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.gateway.CrmVehicleGateway;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmNotificationMessage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmPage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveAppointment;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveAppointmentQuery;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlot;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveSlotQuery;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveVehicle;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveVehicleQuery;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveAppointmentRepository;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveSlotRepository;
import net.hwyz.iov.cloud.mkt.crm.service.domain.repository.CrmTestDriveVehicleRepository;
import net.hwyz.iov.cloud.mkt.crm.service.domain.service.CrmTestDrivePolicy;
import net.hwyz.iov.cloud.mkt.crm.service.infrastructure.config.CrmProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 管理后台预约试驾应用服务（US-004 / US-005）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CrmTestDriveAdminAppService {

    private final CrmTestDriveAppointmentRepository appointmentRepository;
    private final CrmTestDriveVehicleRepository vehicleRepository;
    private final CrmTestDriveSlotRepository slotRepository;
    private final CrmVehicleGateway vehicleGateway;
    private final CrmNotificationGateway notificationGateway;
    private final CrmTestDriveViewResolver viewResolver;
    private final CrmTestDrivePolicy policy;
    private final CrmProperties properties;
    private final Clock crmClock;

    // ------------------------------------------------------------------
    // 预约单管理
    // ------------------------------------------------------------------

    /**
     * 预约单分页列表（US-004，状态/门店/日期筛选，物理分页）
     *
     * @param status         状态（可空）
     * @param dealershipCode 门店（可空）
     * @param testDriveDate  试驾日期（可空）
     * @param page           页码（从 0 开始）
     * @param size           页大小
     * @return 分页视图
     */
    public CrmPageView<CrmTestDriveAppointmentView> searchAppointments(
            String status, String dealershipCode, LocalDate testDriveDate, Integer page, Integer size) {
        int[] paging = CrmGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CrmTestDriveAppointmentQuery query = CrmTestDriveAppointmentQuery.builder()
                .status(CrmGuard.parseEnum(status, TestDriveAppointmentStatus.class, null, "status"))
                .dealershipCode(CrmGuard.optionalText(dealershipCode, "门店", 64))
                .testDriveDate(testDriveDate)
                .page(paging[0])
                .size(paging[1])
                .build();
        CrmPage<CrmTestDriveAppointment> result = appointmentRepository.search(query);
        return viewResolver.toPage(result);
    }

    /**
     * 确认预约并分配销售顾问（US-004：待确认 → 已确认）
     *
     * @param cmd 动作命令
     * @return 预约单视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CrmTestDriveAppointmentView confirm(CrmTestDriveActionCmd cmd) {
        CrmGuard.requireOperator(cmd.getOperator());
        CrmTestDriveAppointment appointment = requireAppointment(cmd.getAppointmentNo());
        policy.requireTransition(appointment.getStatus(), TestDriveAppointmentStatus.CONFIRMED);
        String salesStaffId = CrmGuard.optionalText(cmd.getSalesStaffId(), "销售顾问", 64);
        Instant now = Instant.now(crmClock);
        CrmTestDriveAppointment updated = appointment.toBuilder()
                .status(TestDriveAppointmentStatus.CONFIRMED)
                .salesStaffId(salesStaffId != null ? salesStaffId : appointment.getSalesStaffId())
                .updatedAt(now)
                .build();
        updateAppointmentOrConflict(updated, appointment);
        notifySafely(viewResolver.toNotification(CrmNotificationType.APPOINTMENT_CONFIRMED, updated,
                "您的试驾预约（单号：" + updated.getAppointmentNo() + "）已确认，请按预约时段到店。"));
        return viewResolver.toView(updated);
    }

    /**
     * 标记完成（US-004：已确认 → 已完成）
     *
     * @param cmd 动作命令
     * @return 预约单视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CrmTestDriveAppointmentView complete(CrmTestDriveActionCmd cmd) {
        CrmGuard.requireOperator(cmd.getOperator());
        CrmTestDriveAppointment appointment = requireAppointment(cmd.getAppointmentNo());
        return transit(appointment, TestDriveAppointmentStatus.COMPLETED, null, null);
    }

    /**
     * 标记爽约（US-004：已确认 → 爽约）
     *
     * @param cmd 动作命令
     * @return 预约单视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CrmTestDriveAppointmentView noShow(CrmTestDriveActionCmd cmd) {
        CrmGuard.requireOperator(cmd.getOperator());
        CrmTestDriveAppointment appointment = requireAppointment(cmd.getAppointmentNo());
        return transit(appointment, TestDriveAppointmentStatus.NO_SHOW, null, null);
    }

    /**
     * 后台取消（US-004：待确认/已确认 → 已取消，释放配额）
     *
     * @param cmd 动作命令
     * @return 预约单视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CrmTestDriveAppointmentView cancel(CrmTestDriveActionCmd cmd) {
        CrmGuard.requireOperator(cmd.getOperator());
        CrmTestDriveAppointment appointment = requireAppointment(cmd.getAppointmentNo());
        String reason = CrmGuard.optionalText(cmd.getCancelReason(), "取消原因", 255);
        Instant now = Instant.now(crmClock);
        CrmTestDriveAppointmentView view = transit(appointment, TestDriveAppointmentStatus.CANCELLED,
                reason == null ? "后台取消" : reason, now);
        int rows = slotRepository.release(appointment.getDealershipCode(),
                appointment.getTestDriveDate(), appointment.getSlotCode(), now);
        if (rows == 0) {
            log.warn("后台取消释放时段配额未生效: appointmentNo={}", appointment.getAppointmentNo());
        }
        return view;
    }

    // ------------------------------------------------------------------
    // 试驾车资源 CRUD
    // ------------------------------------------------------------------

    /**
     * 试驾车资源分页列表
     *
     * @param dealershipCode 门店（可空）
     * @param seriesCode     车系（可空）
     * @param status         状态（可空）
     * @param page           页码（从 0 开始）
     * @param size           页大小
     * @return 分页视图
     */
    public CrmPageView<CrmTestDriveVehicleView> listVehicles(String dealershipCode, String seriesCode,
                                                             String status, Integer page, Integer size) {
        int[] paging = CrmGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CrmTestDriveVehicleQuery query = CrmTestDriveVehicleQuery.builder()
                .dealershipCode(CrmGuard.optionalText(dealershipCode, "门店", 64))
                .seriesCode(CrmGuard.optionalText(seriesCode, "车系", 64))
                .status(CrmGuard.parseEnum(status, TestDriveVehicleStatus.class, null, "status"))
                .page(paging[0])
                .size(paging[1])
                .build();
        CrmPage<CrmTestDriveVehicle> result = vehicleRepository.search(query);
        return CrmPageView.of(result.getItems(), result.getTotal(), result.getPage(), result.getSize(),
                CrmViewAssembler::toView);
    }

    /**
     * 试驾车资源详情
     *
     * @param id 主键
     * @return 视图
     */
    public CrmTestDriveVehicleView getVehicle(Long id) {
        return CrmViewAssembler.toView(requireVehicle(id));
    }

    /**
     * 新增试驾车资源（US-005；绑定 VIN 时经 EDD-VMD 校验）
     *
     * @param cmd 配置命令
     * @return 视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CrmTestDriveVehicleView createVehicle(CrmTestDriveVehicleCmd cmd) {
        CrmGuard.requireOperator(cmd.getOperator());
        String dealershipCode = CrmGuard.requireText(cmd.getDealershipCode(), "门店", 64);
        String seriesCode = CrmGuard.requireText(cmd.getSeriesCode(), "车系", 64);
        String vin = normalizeVin(cmd.getVin());
        validateVinIfPresent(vin);
        TestDriveVehicleStatus status = CrmGuard.parseEnum(cmd.getStatus(), TestDriveVehicleStatus.class,
                TestDriveVehicleStatus.ENABLED, "status");
        Instant now = Instant.now(crmClock);
        CrmTestDriveVehicle vehicle = CrmTestDriveVehicle.builder()
                .dealershipCode(dealershipCode)
                .seriesCode(seriesCode)
                .vin(vin)
                .status(status)
                .createdAt(now)
                .updatedAt(now)
                .build();
        vehicleRepository.insert(vehicle);
        return CrmViewAssembler.toView(vehicle);
    }

    /**
     * 更新试驾车资源（US-005；下线后拒绝该门店车型新增预约）
     *
     * @param cmd 配置命令
     * @return 视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CrmTestDriveVehicleView updateVehicle(CrmTestDriveVehicleCmd cmd) {
        CrmGuard.requireOperator(cmd.getOperator());
        CrmTestDriveVehicle existing = requireVehicle(cmd.getId());
        String dealershipCode = CrmGuard.requireText(cmd.getDealershipCode(), "门店", 64);
        String seriesCode = CrmGuard.requireText(cmd.getSeriesCode(), "车系", 64);
        String vin = normalizeVin(cmd.getVin());
        validateVinIfPresent(vin);
        TestDriveVehicleStatus status = CrmGuard.parseEnum(cmd.getStatus(), TestDriveVehicleStatus.class,
                existing.getStatus(), "status");
        Instant now = Instant.now(crmClock);
        CrmTestDriveVehicle updated = existing.toBuilder()
                .dealershipCode(dealershipCode)
                .seriesCode(seriesCode)
                .vin(vin)
                .status(status)
                .updatedAt(now)
                .build();
        vehicleRepository.update(updated);
        return CrmViewAssembler.toView(updated);
    }

    /**
     * 删除试驾车资源
     *
     * @param id 主键
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteVehicle(Long id) {
        requireVehicle(id);
        vehicleRepository.deleteById(id);
    }

    // ------------------------------------------------------------------
    // 试驾时段配额 CRUD
    // ------------------------------------------------------------------

    /**
     * 时段配额分页列表
     *
     * @param dealershipCode 门店（可空）
     * @param testDriveDate  试驾日期（可空）
     * @param page           页码（从 0 开始）
     * @param size           页大小
     * @return 分页视图
     */
    public CrmPageView<CrmTestDriveSlotView> listSlots(String dealershipCode, LocalDate testDriveDate,
                                                       Integer page, Integer size) {
        int[] paging = CrmGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CrmTestDriveSlotQuery query = CrmTestDriveSlotQuery.builder()
                .dealershipCode(CrmGuard.optionalText(dealershipCode, "门店", 64))
                .testDriveDate(testDriveDate)
                .page(paging[0])
                .size(paging[1])
                .build();
        CrmPage<CrmTestDriveSlot> result = slotRepository.search(query);
        return CrmPageView.of(result.getItems(), result.getTotal(), result.getPage(), result.getSize(),
                CrmViewAssembler::toView);
    }

    /**
     * 时段配额详情
     *
     * @param id 主键
     * @return 视图
     */
    public CrmTestDriveSlotView getSlot(Long id) {
        return CrmViewAssembler.toView(requireSlot(id));
    }

    /**
     * 新增时段配额（US-005）
     *
     * @param cmd 配置命令
     * @return 视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CrmTestDriveSlotView createSlot(CrmTestDriveSlotCmd cmd) {
        CrmGuard.requireOperator(cmd.getOperator());
        String dealershipCode = CrmGuard.requireText(cmd.getDealershipCode(), "门店", 64);
        LocalDate date = CrmGuard.requireDate(cmd.getTestDriveDate(), "试驾日期");
        String slotCode = CrmGuard.requireText(cmd.getSlotCode(), "时段编码", 32);
        validateSlotTimeAndQuota(cmd.getStartTime(), cmd.getEndTime(), cmd.getQuota());
        slotRepository.findBySlot(dealershipCode, date, slotCode).ifPresent(existing -> {
            throw new CrmException(CrmErrorCode.CRM_SLOT_CONFLICT,
                    "该门店日期时段配额已存在: " + dealershipCode + "/" + date + "/" + slotCode);
        });
        Instant now = Instant.now(crmClock);
        CrmTestDriveSlot slot = CrmTestDriveSlot.builder()
                .dealershipCode(dealershipCode)
                .testDriveDate(date)
                .slotCode(slotCode)
                .startTime(cmd.getStartTime())
                .endTime(cmd.getEndTime())
                .quota(cmd.getQuota())
                .bookedCount(0)
                .version(0)
                .source(TestDriveSlotSource.MANUAL)
                .status(TestDriveSlotStatus.ENABLED)
                .templateId(null)
                .ruleId(null)
                .createdAt(now)
                .updatedAt(now)
                .build();
        slotRepository.insert(slot);
        return CrmViewAssembler.toView(slot);
    }

    /**
     * 更新时段配额（US-005）
     *
     * @param cmd 配置命令
     * @return 视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CrmTestDriveSlotView updateSlot(CrmTestDriveSlotCmd cmd) {
        CrmGuard.requireOperator(cmd.getOperator());
        CrmTestDriveSlot existing = requireSlot(cmd.getId());
        String dealershipCode = CrmGuard.requireText(cmd.getDealershipCode(), "门店", 64);
        LocalDate date = CrmGuard.requireDate(cmd.getTestDriveDate(), "试驾日期");
        String slotCode = CrmGuard.requireText(cmd.getSlotCode(), "时段编码", 32);
        validateSlotTimeAndQuota(cmd.getStartTime(), cmd.getEndTime(), cmd.getQuota());
        int booked = existing.getBookedCount() == null ? 0 : existing.getBookedCount();
        boolean keyChanged = !dealershipCode.equals(existing.getDealershipCode())
                || !date.equals(existing.getTestDriveDate())
                || !slotCode.equals(existing.getSlotCode());
        if (keyChanged && booked > 0) {
            throw new CrmException(CrmErrorCode.CRM_STATE_CONFLICT,
                    "时段已有预约，不允许修改门店/日期/时段编码");
        }
        if (cmd.getQuota() < booked) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT,
                    "配额不能低于已预约数量: " + booked);
        }
        CrmTestDriveSlot sameKey = slotRepository.findBySlot(dealershipCode, date, slotCode).orElse(null);
        if (sameKey != null && !sameKey.getId().equals(existing.getId())) {
            throw new CrmException(CrmErrorCode.CRM_SLOT_CONFLICT,
                    "该门店日期时段配额已存在: " + dealershipCode + "/" + date + "/" + slotCode);
        }
        boolean slotChanged = !java.util.Objects.equals(existing.getQuota(), cmd.getQuota())
                || !java.util.Objects.equals(existing.getStartTime(), cmd.getStartTime())
                || !java.util.Objects.equals(existing.getEndTime(), cmd.getEndTime());
        TestDriveSlotSource updatedSource = slotChanged
                ? TestDriveSlotSource.MANUAL : existing.getSource();
        Instant now = Instant.now(crmClock);
        int expectedVersion = existing.getVersion() == null ? 0 : existing.getVersion();
        CrmTestDriveSlot updated = existing.toBuilder()
                .dealershipCode(dealershipCode)
                .testDriveDate(date)
                .slotCode(slotCode)
                .startTime(cmd.getStartTime())
                .endTime(cmd.getEndTime())
                .quota(cmd.getQuota())
                .source(updatedSource)
                .version(expectedVersion + 1)
                .updatedAt(now)
                .build();
        if (slotRepository.updateWithVersion(updated, expectedVersion) == 0) {
            throw new CrmException(CrmErrorCode.CRM_STATE_CONFLICT, "时段配额已被修改，请刷新后重试");
        }
        return CrmViewAssembler.toView(updated);
    }

    /**
     * 删除时段配额（已产生预约的时段不允许删除）
     *
     * @param id 主键
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteSlot(Long id) {
        CrmTestDriveSlot existing = requireSlot(id);
        if (existing.getBookedCount() != null && existing.getBookedCount() > 0) {
            throw new CrmException(CrmErrorCode.CRM_STATE_CONFLICT, "时段已有预约，无法删除");
        }
        slotRepository.deleteById(id);
    }

    // ------------------------------------------------------------------
    // 内部辅助
    // ------------------------------------------------------------------

    private CrmTestDriveAppointmentView transit(CrmTestDriveAppointment appointment,
                                                TestDriveAppointmentStatus target,
                                                String cancelReason, Instant now) {
        policy.requireTransition(appointment.getStatus(), target);
        Instant time = now == null ? Instant.now(crmClock) : now;
        CrmTestDriveAppointment updated = appointment.toBuilder()
                .status(target)
                .cancelReason(cancelReason != null ? cancelReason : appointment.getCancelReason())
                .updatedAt(time)
                .build();
        updateAppointmentOrConflict(updated, appointment);
        return viewResolver.toView(updated);
    }

    private void updateAppointmentOrConflict(CrmTestDriveAppointment updated,
                                             CrmTestDriveAppointment original) {
        int expectedVersion = original.getVersion() == null ? 0 : original.getVersion();
        if (appointmentRepository.updateWithVersion(updated, expectedVersion) == 0) {
            throw new CrmException(CrmErrorCode.CRM_STATE_CONFLICT, "预约状态已变更，请刷新后重试");
        }
    }

    private CrmTestDriveAppointment requireAppointment(String appointmentNo) {
        String no = CrmGuard.requireText(appointmentNo, "预约单号", 64);
        return appointmentRepository.findByAppointmentNo(no)
                .orElseThrow(() -> new CrmException(CrmErrorCode.CRM_APPOINTMENT_NOT_FOUND, "预约单不存在: " + no));
    }

    private CrmTestDriveVehicle requireVehicle(Long id) {
        if (id == null) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, "试驾车资源ID不能为空");
        }
        return vehicleRepository.findById(id)
                .orElseThrow(() -> new CrmException(CrmErrorCode.CRM_TEST_DRIVE_VEHICLE_NOT_FOUND,
                        "试驾车资源不存在: " + id));
    }

    private CrmTestDriveSlot requireSlot(Long id) {
        if (id == null) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, "时段配额ID不能为空");
        }
        return slotRepository.findById(id)
                .orElseThrow(() -> new CrmException(CrmErrorCode.CRM_SLOT_NOT_FOUND,
                        "试驾时段配额不存在: " + id));
    }

    private String normalizeVin(String vin) {
        String normalized = CrmGuard.optionalText(vin, "VIN", 32);
        return normalized == null ? "" : normalized;
    }

    private void validateVinIfPresent(String vin) {
        if (StringUtils.hasText(vin) && !vehicleGateway.existsVin(vin)) {
            throw new CrmException(CrmErrorCode.CRM_VIN_NOT_FOUND, "车辆 VIN 主数据不存在: " + vin);
        }
    }

    private void validateSlotTimeAndQuota(LocalTime startTime, LocalTime endTime, Integer quota) {
        if (startTime == null || endTime == null) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, "时段开始/结束时间不能为空");
        }
        if (!startTime.isBefore(endTime)) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, "时段开始时间必须早于结束时间");
        }
        if (quota == null || quota <= 0) {
            throw new CrmException(CrmErrorCode.CRM_INVALID_ARGUMENT, "配额必须大于 0");
        }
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
